package com.example.crm.service;

import java.time.Duration;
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
import com.example.crm.entity.ChatRecord;
import com.example.crm.entity.Customer;
import com.example.crm.entity.CustomerTrack;
import com.example.crm.entity.Tag;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * AI 商机雷达分析服务
 */
@Service
public class AiAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(AiAnalysisService.class);

    private final AIService aiService;
    private final CustomerMapper customerMapper;
    private final CustomerTagMapper customerTagMapper;
    private final TagMapper tagMapper;
    private final CustomerTrackService trackService;
    private final ChatRecordService chatRecordService;
    private final ObjectMapper objectMapper;

    public AiAnalysisService(AIService aiService, CustomerMapper customerMapper,
                             CustomerTagMapper customerTagMapper, TagMapper tagMapper,
                             CustomerTrackService trackService, ChatRecordService chatRecordService) {
        this.aiService = aiService;
        this.customerMapper = customerMapper;
        this.customerTagMapper = customerTagMapper;
        this.tagMapper = tagMapper;
        this.trackService = trackService;
        this.chatRecordService = chatRecordService;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * 分层分析单个客户
     *
     * @param customerId  客户ID
     * @param forceManual 是否手动触发（绕过冷却）
     * @return 雷达分析结果
     */
    public Map<String, Object> analyzeCustomer(Long customerId, boolean forceManual) {
        Customer customer = customerMapper.selectById(customerId);
        if (customer == null) {
            throw new RuntimeException("客户不存在: " + customerId);
        }

        // 冷却检查：非手动触发且距上次分析不足6小时则跳过
        if (!forceManual && customer.getLastAiAnalysisTime() != null) {
            long hoursSinceLast = Duration.between(customer.getLastAiAnalysisTime(), LocalDateTime.now()).toHours();
            if (hoursSinceLast < 6) {
                Map<String, Object> skipped = new HashMap<>();
                skipped.put("skipped", true);
                skipped.put("message", "距上次分析不足6小时，已跳过。剩余冷却时间: " + (6 - hoursSinceLast) + " 小时");
                skipped.put("customerId", customerId);
                return skipped;
            }
        }

        // 分层判定
        int tier = determineTier(customer);
        int maxChars = tier == 1 ? 2000 : (tier == 2 ? 1000 : 500);
        String tierDescription = tier == 1 ? "深度分析 - 最近2000字完整沟通记录"
                : (tier == 2 ? "标准分析 - 最近1000字沟通记录摘要" : "轻量分析 - 最近500字沟通记录");

        // 加载标签
        List<Long> tagIds = customerTagMapper.selectTagIdsByCustomerId(customerId);
        List<Tag> tags = tagIds.isEmpty() ? List.of() : tagMapper.selectBatchIds(tagIds);
        String tagNames = tags.isEmpty() ? "无" : String.join("、", tags.stream().map(Tag::getName).toArray(String[]::new));

        // 加载最近轨迹
        List<CustomerTrack> recentTracks = trackService.getByCustomerId(customerId);
        StringBuilder trackSummary = new StringBuilder();
        int trackCount = 0;
        for (CustomerTrack track : recentTracks) {
            if (trackCount >= 5) break;
            trackSummary.append("- ").append(track.getActionDetail()).append("\n");
            trackCount++;
        }
        if (trackSummary.length() == 0) {
            trackSummary.append("暂无互动记录");
        }

        // 加载聊天记录并截断
        String chatHistory = loadChatHistory(customerId, maxChars);

        // 构建 Prompt A（成交概率）
        String promptA = buildClosingProbabilityPrompt(customer, tagNames, chatHistory, tierDescription, trackSummary.toString());
        log.info("商机雷达 - 成交概率分析: 客户={}, 层级={}", customer.getName(), tier);
        String responseA = aiService.generateContent(promptA);
        Map<String, String> resultA = parseJsonResponse(responseA);

        // 构建 Prompt B（产品推荐+关怀）
        String promptB = buildProductRecommendationPrompt(customer, tagNames, chatHistory, tierDescription);
        log.info("商机雷达 - 产品推荐分析: 客户={}, 层级={}", customer.getName(), tier);
        String responseB = aiService.generateContent(promptB);
        Map<String, String> resultB = parseJsonResponse(responseB);

        // 更新客户雷达字段
        customer.setClosingProbability(parseClosingProbability(resultA.get("closingProbability")));
        customer.setAiInsightSummary(resultA.get("insightSummary"));
        customer.setRecommendedProduct(resultB.get("recommendedProduct"));
        customer.setPersonalizedReminder(resultB.get("personalizedReminder"));
        customer.setLastAiAnalysisTime(LocalDateTime.now());
        customer.setAnalysisTier(tier);
        customerMapper.updateById(customer);

        // 返回结果
        Map<String, Object> result = new HashMap<>();
        result.put("customerId", customerId);
        result.put("customerName", customer.getName());
        result.put("closingProbability", customer.getClosingProbability());
        result.put("aiInsightSummary", customer.getAiInsightSummary());
        result.put("recommendedProduct", customer.getRecommendedProduct());
        result.put("personalizedReminder", customer.getPersonalizedReminder());
        result.put("analysisTier", tier);
        result.put("lastAiAnalysisTime", customer.getLastAiAnalysisTime());
        return result;
    }

    /**
     * 周度深度扫描：分析所有客户（绕过冷却）
     */
    public Map<String, Object> weeklyDeepScan() {
        log.info("开始周度深度商机扫描...");
        List<Customer> allCustomers = customerMapper.selectList(
                new QueryWrapper<Customer>().eq("deleted", 0)
        );

        int totalScanned = allCustomers.size();
        int successCount = 0;
        int errorCount = 0;

        for (Customer customer : allCustomers) {
            try {
                analyzeCustomer(customer.getId(), true);
                successCount++;
            } catch (Exception e) {
                errorCount++;
                log.error("周度扫描客户失败: customerId={}, error={}", customer.getId(), e.getMessage());
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("totalScanned", totalScanned);
        result.put("successCount", successCount);
        result.put("errorCount", errorCount);
        log.info("周度深度扫描完成: 总计={}, 成功={}, 失败={}", totalScanned, successCount, errorCount);
        return result;
    }

    /**
     * 首页仪表盘摘要：高意向客户聚合（closing_probability >= 80，降序，前10条）
     * 返回字段包含客户姓名、签单概率、AI核心建议、推荐产品、个性化提醒
     *
     * @param filterUserId 非空 = 仅看该用户 (按 create_by 过滤)；null = 看全量
     */
    public List<Map<String, Object>> getDashboardSummary(Long filterUserId) {
        QueryWrapper<Customer> qw = new QueryWrapper<Customer>()
                .eq("deleted", 0)
                .ge("closing_probability", 80)
                .orderByDesc("closing_probability")
                .last("LIMIT 10");
        if (filterUserId != null) {
            qw.eq("create_by", filterUserId);
        }
        List<Customer> customers = customerMapper.selectList(qw);

        List<Map<String, Object>> result = new java.util.ArrayList<>();
        for (Customer c : customers) {
            Map<String, Object> item = new HashMap<>();
            item.put("customerId", c.getId());
            item.put("customerName", c.getName());
            item.put("closingProbability", c.getClosingProbability());
            item.put("aiInsightSummary", c.getAiInsightSummary());
            item.put("recommendedProduct", c.getRecommendedProduct());
            item.put("personalizedReminder", c.getPersonalizedReminder());
            result.add(item);
        }
        return result;
    }

    /**
     * 获取高意向客户列表（closing_probability >= 80，降序，前10条）
     *
     * @param filterUserId 非空 = 仅看该用户 (按 create_by 过滤)；null = 看全量
     */
    public List<Map<String, Object>> getTopOpportunities(Long filterUserId) {
        QueryWrapper<Customer> qw = new QueryWrapper<Customer>()
                .eq("deleted", 0)
                .ge("closing_probability", 80)
                .orderByDesc("closing_probability")
                .last("LIMIT 10");
        if (filterUserId != null) {
            qw.eq("create_by", filterUserId);
        }
        List<Customer> customers = customerMapper.selectList(qw);

        List<Map<String, Object>> result = new java.util.ArrayList<>();
        for (Customer c : customers) {
            Map<String, Object> item = new HashMap<>();
            item.put("customerId", c.getId());
            item.put("customerName", c.getName());
            item.put("closingProbability", c.getClosingProbability());
            item.put("aiInsightSummary", c.getAiInsightSummary());
            result.add(item);
        }
        return result;
    }

    /**
     * 获取已存储的雷达结果（只读，不调用AI）
     */
    public Map<String, Object> getRadarResult(Long customerId) {
        Customer customer = customerMapper.selectById(customerId);
        if (customer == null) {
            throw new RuntimeException("客户不存在: " + customerId);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("customerId", customerId);
        result.put("customerName", customer.getName());
        result.put("closingProbability", customer.getClosingProbability());
        result.put("aiInsightSummary", customer.getAiInsightSummary());
        result.put("recommendedProduct", customer.getRecommendedProduct());
        result.put("personalizedReminder", customer.getPersonalizedReminder());
        result.put("analysisTier", customer.getAnalysisTier());
        result.put("lastAiAnalysisTime", customer.getLastAiAnalysisTime());
        return result;
    }

    private int determineTier(Customer customer) {
        if (customer.getLastContactTime() == null) {
            return 3;
        }
        long daysSinceContact = Duration.between(customer.getLastContactTime(), LocalDateTime.now()).toDays();
        if (daysSinceContact < 1) {
            return 1;
        } else if (daysSinceContact < 3) {
            return 2;
        } else {
            return 3;
        }
    }

    private String loadChatHistory(Long customerId, int maxChars) {
        try {
            List<ChatRecord> records = chatRecordService.getRecordsByCustomerId(customerId);
            if (records == null || records.isEmpty()) {
                return "暂无沟通记录";
            }
            StringBuilder sb = new StringBuilder();
            for (ChatRecord record : records) {
                if (record.getContent() != null) {
                    sb.append(record.getContent()).append("\n");
                }
            }
            String fullText = sb.toString().trim();
            if (fullText.length() > maxChars) {
                return "..." + fullText.substring(fullText.length() - maxChars);
            }
            return fullText.isEmpty() ? "暂无沟通记录" : fullText;
        } catch (Exception e) {
            log.warn("加载聊天记录失败: customerId={}", customerId, e);
            return "暂无沟通记录";
        }
    }

    private String buildClosingProbabilityPrompt(Customer customer, String tagNames,
                                                  String chatHistory, String tierDescription,
                                                  String trackSummary) {
        return String.format(
                "你是一名资深销售数据分析师。请基于以下客户信息和沟通记录，分析该客户的成交概率。\n\n" +
                "【客户基本信息】\n" +
                "- 姓名：%s\n" +
                "- 标签：%s\n" +
                "- 亲密度评分：%s\n" +
                "- 累计成交金额：%s\n" +
                "- 复购次数：%s\n" +
                "- 最近成交时间：%s\n" +
                "- 最近联系时间：%s\n\n" +
                "【近期互动轨迹】\n%s\n" +
                "【沟通记录】（%s）\n%s\n\n" +
                "【输出要求】\n" +
                "请严格按以下JSON格式返回，不要有多余的话：\n" +
                "{\"closingProbability\": 0到100的整数, \"insightSummary\": \"一段话说明判断依据，包括客户意向度、沟通频率、购买历史等关键因素\"}",
                customer.getName(),
                tagNames,
                customer.getIntimacyScore() != null ? customer.getIntimacyScore() + "分" : "未评分",
                customer.getDealAmount() != null ? customer.getDealAmount().toString() : "0",
                customer.getRebuyCount() != null ? customer.getRebuyCount().toString() : "0",
                customer.getLastDealTime() != null ? customer.getLastDealTime().toString() : "暂无",
                customer.getLastContactTime() != null ? customer.getLastContactTime().toString() : "暂无",
                trackSummary,
                tierDescription,
                chatHistory
        );
    }

    private String buildProductRecommendationPrompt(Customer customer, String tagNames,
                                                     String chatHistory, String tierDescription) {
        return String.format(
                "你是一名资深客户关系顾问。请基于以下客户信息，推荐最合适的产品并生成个性化关怀提醒。\n\n" +
                "【客户基本信息】\n" +
                "- 姓名：%s\n" +
                "- 标签：%s\n" +
                "- 亲密度评分：%s\n" +
                "- 客户画像：%s\n" +
                "- 累计成交金额：%s\n" +
                "- 最近成交时间：%s\n\n" +
                "【沟通记录】（%s）\n%s\n\n" +
                "【输出要求】\n" +
                "请严格按以下JSON格式返回，不要有多余的话：\n" +
                "{\"recommendedProduct\": \"推荐的产品名称及简要理由\", \"personalizedReminder\": \"个性化的关怀提醒内容，包括跟进时机和话术建议\"}",
                customer.getName(),
                tagNames,
                customer.getIntimacyScore() != null ? customer.getIntimacyScore() + "分" : "未评分",
                customer.getCustomerProfile() != null ? customer.getCustomerProfile() : "暂无",
                customer.getDealAmount() != null ? customer.getDealAmount().toString() : "0",
                customer.getLastDealTime() != null ? customer.getLastDealTime().toString() : "暂无",
                tierDescription,
                chatHistory
        );
    }

    private Map<String, String> parseJsonResponse(String aiResponse) {
        Map<String, String> result = new HashMap<>();
        try {
            // 去除 markdown 代码围栏
            String cleaned = aiResponse.trim();
            if (cleaned.startsWith("```")) {
                cleaned = cleaned.replaceAll("```json\\s*", "").replaceAll("```\\s*", "");
            }
            // 提取 JSON 对象
            int start = cleaned.indexOf('{');
            int end = cleaned.lastIndexOf('}');
            if (start >= 0 && end > start) {
                cleaned = cleaned.substring(start, end + 1);
            }
            JsonNode node = objectMapper.readTree(cleaned);
            node.fields().forEachRemaining(entry -> result.put(entry.getKey(), entry.getValue().asText()));
        } catch (Exception e) {
            log.warn("解析AI响应JSON失败: {}", aiResponse, e);
            result.put("parseError", aiResponse);
        }
        return result;
    }

    private Integer parseClosingProbability(String value) {
        if (value == null || value.isEmpty()) {
            return 0;
        }
        try {
            int prob = Integer.parseInt(value.replaceAll("[^0-9]", ""));
            return Math.max(0, Math.min(100, prob));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
