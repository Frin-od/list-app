package com.example.crm.service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.crm.dao.CustomerMapper;
import com.example.crm.dao.CustomerTagMapper;
import com.example.crm.dao.TagMapper;
import com.example.crm.entity.Customer;
import com.example.crm.entity.CustomerTrack;
import com.example.crm.entity.FollowTask;
import com.example.crm.entity.Tag;

/**
 * AI 智能洞察服务
 */
@Service
public class AiInsightService {

    private static final Logger log = LoggerFactory.getLogger(AiInsightService.class);

    private final AIService aiService;
    private final CustomerMapper customerMapper;
    private final CustomerTagMapper customerTagMapper;
    private final TagMapper tagMapper;
    private final CustomerTrackService trackService;
    private final FollowTaskService followTaskService;

    public AiInsightService(AIService aiService, CustomerMapper customerMapper,
                            CustomerTagMapper customerTagMapper, TagMapper tagMapper,
                            CustomerTrackService trackService, FollowTaskService followTaskService) {
        this.aiService = aiService;
        this.customerMapper = customerMapper;
        this.customerTagMapper = customerTagMapper;
        this.tagMapper = tagMapper;
        this.trackService = trackService;
        this.followTaskService = followTaskService;
    }

    /**
     * 获取下一步最佳行动建议（NBA）
     */
    public Map<String, Object> getNextBestAction(Long customerId) {
        Customer customer = customerMapper.selectById(customerId);
        if (customer == null) {
            throw new RuntimeException("客户不存在");
        }

        // 查询客户标签
        List<Long> tagIds = customerTagMapper.selectTagIdsByCustomerId(customerId);
        List<Tag> tags = tagIds.isEmpty() ? List.of() : tagMapper.selectBatchIds(tagIds);
        String tagNames = tags.isEmpty() ? "无" : String.join("、", tags.stream().map(Tag::getName).toArray(String[]::new));

        // 查询最近互动轨迹
        List<CustomerTrack> recentTracks = trackService.getByCustomerId(customerId);
        StringBuilder trackSummary = new StringBuilder();
        int count = 0;
        for (CustomerTrack track : recentTracks) {
            if (count >= 5) break;
            trackSummary.append("- ").append(track.getActionDetail()).append("\n");
            count++;
        }
        if (trackSummary.length() == 0) {
            trackSummary.append("暂无互动记录");
        }

        // 构建 Prompt
        String prompt = String.format(
                "你是一名资深销售顾问，请基于以下客户信息分析其当前心理阶段，并给出具体的【下一步最佳行动建议】。\n\n" +
                "【客户信息】\n" +
                "- 姓名：%s\n" +
                "- 标签：%s\n" +
                "- 亲密度评分：%s\n" +
                "- 最近联系时间：%s\n" +
                "- 最近互动：\n%s\n" +
                "【输出格式】\n" +
                "1. 客户当前阶段分析\n" +
                "2. 具体的下一步行动建议\n" +
                "3. 参考话术（可选）",
                customer.getName(),
                tagNames,
                customer.getIntimacyScore() != null ? customer.getIntimacyScore() + "分" : "未评分",
                customer.getLastContactTime() != null ? customer.getLastContactTime().toString() : "暂无",
                trackSummary.toString()
        );

        log.info("获取下一步行动建议: 客户ID={}", customerId);

        String content = aiService.generateContent(prompt);

        Map<String, Object> result = new HashMap<>();
        result.put("customerId", customerId);
        result.put("customerName", customer.getName());
        result.put("suggestion", content);
        return result;
    }

    /**
     * 扫描流失风险客户
     */
    public Map<String, Object> scanChurnRisk() {
        log.info("开始扫描流失风险客户...");

        // 查询高价值但低亲密度或长期未联系的客户
        // 条件：亲密度 < 30 或 最近 30 天无联系
        LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);
        List<Customer> riskCustomers = customerMapper.selectList(
                new QueryWrapper<Customer>()
                        .eq("deleted", 0)
                        .and(w -> w.lt("intimacy_score", 30)
                                .or()
                                .lt("last_contact_time", thirtyDaysAgo))
        );

        int totalScanned = riskCustomers.size();
        int highRiskCount = 0;
        int tasksCreated = 0;

        for (Customer customer : riskCustomers) {
            try {
                // 查询客户标签
                List<Long> tagIds = customerTagMapper.selectTagIdsByCustomerId(customer.getId());
                List<Tag> tags = tagIds.isEmpty() ? List.of() : tagMapper.selectBatchIds(tagIds);
                String tagNames = tags.isEmpty() ? "无" : String.join("、", tags.stream().map(Tag::getName).toArray(String[]::new));

                // 构建 Prompt
                String prompt = String.format(
                        "请判断以下客户是否存在流失风险，如果存在，请生成一条简短的预警摘要。\n\n" +
                        "【客户信息】\n" +
                        "- 姓名：%s\n" +
                        "- 标签：%s\n" +
                        "- 亲密度评分：%s\n" +
                        "- 最近联系时间：%s\n\n" +
                        "【输出格式】\n" +
                        "风险等级：高/中/低\n" +
                        "预警摘要：（一句话说明风险原因和建议）",
                        customer.getName(),
                        tagNames,
                        customer.getIntimacyScore() != null ? customer.getIntimacyScore() + "分" : "未评分",
                        customer.getLastContactTime() != null ? customer.getLastContactTime().toString() : "暂无"
                );

                String content = aiService.generateContent(prompt);

                // 判断是否高风险（AI 回复中包含"高风险"或"风险等级：高"）
                if (content.contains("风险等级：高") || content.contains("高风险")) {
                    highRiskCount++;

                    // 检查是否已有 CHURN_RISK 任务
                    QueryWrapper<FollowTask> taskQuery = new QueryWrapper<>();
                    taskQuery.eq("customer_id", customer.getId())
                            .eq("task_type", "CHURN_RISK")
                            .in("status", "PENDING", "OVERDUE");
                    long existingTasks = followTaskService.count(taskQuery);

                    if (existingTasks == 0) {
                        // 创建流失预警任务
                        FollowTask task = new FollowTask();
                        task.setCustomerId(customer.getId());
                        task.setTaskType("CHURN_RISK");
                        task.setTriggerTime(LocalDateTime.now());
                        task.setStatus("PENDING");
                        followTaskService.save(task);
                        tasksCreated++;
                    }

                    log.warn("客户流失风险预警: 客户={}, 评分={}, 预警={}",
                            customer.getName(), customer.getIntimacyScore(), content);
                }
            } catch (Exception e) {
                log.error("分析客户流失风险失败: customerId={}", customer.getId(), e);
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("totalScanned", totalScanned);
        result.put("highRiskCount", highRiskCount);
        result.put("tasksCreated", tasksCreated);
        log.info("流失风险扫描完成: 扫描={}, 高风险={}, 新建任务={}", totalScanned, highRiskCount, tasksCreated);
        return result;
    }
}
