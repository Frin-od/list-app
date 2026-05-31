package com.example.crm.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import com.example.crm.dto.MarketingTaskDTO;

/**
 * 批量营销服务 - 包含推演预测和异步群发
 */
@Service
public class MarketingService {

    private static final Logger log = LoggerFactory.getLogger(MarketingService.class);

    /** 内存存储任务进度（生产环境建议使用 Redis） */
    private static final ConcurrentHashMap<String, Map<String, Object>> taskProgress = new ConcurrentHashMap<>();

    /**
     * 推演预测 - 基于规则模拟预测打开率和转化率
     */
    public Map<String, Object> predictConversion(List<Long> customerIds, String message) {
        if (customerIds == null || customerIds.isEmpty()) {
            throw new IllegalArgumentException("客户列表不能为空");
        }
        int total = customerIds.size();

        // 基于客户数量和话术长度的简单规则推演
        int messageLength = message != null ? message.length() : 0;
        double baseOpenRate = 0.35; // 基础打开率 35%
        double baseConvertRate = 0.08; // 基础转化率 8%

        // 话术越长，打开率越高（有上限）
        double lengthBonus = Math.min(messageLength / 500.0, 0.15);
        double openRate = Math.min(baseOpenRate + lengthBonus, 0.65);

        // 客户数量越多，转化率略有下降（规模效应）
        double scalePenalty = Math.max(0, (total - 50) * 0.001);
        double convertRate = Math.max(baseConvertRate - scalePenalty, 0.03);

        // 模拟 AI 接口延迟
        try {
            Thread.sleep(300);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        Map<String, Object> result = new HashMap<>();
        result.put("totalCustomers", total);
        result.put("predictedOpenRate", Math.round(openRate * 1000) / 10.0); // 保留一位小数
        result.put("predictedConvertRate", Math.round(convertRate * 1000) / 10.0);
        result.put("predictedOpenCount", (int) Math.round(total * openRate));
        result.put("predictedConvertCount", (int) Math.round(total * convertRate));
        result.put("messagePreview", message != null && message.length() > 50
                ? message.substring(0, 50) + "..." : message);

        log.info("推演预测完成: 客户数={}, 预测打开率={}%, 预测转化率={}%",
                total, result.get("predictedOpenRate"), result.get("predictedConvertRate"));

        return result;
    }

    /**
     * 触发异步群发任务，立即返回 taskId
     */
    public String executeBatchMarketing(MarketingTaskDTO dto) {
        if (dto == null || dto.getTargetCustomerIds() == null || dto.getTargetCustomerIds().isEmpty()) {
            throw new IllegalArgumentException("营销任务参数不完整");
        }
        if (dto.getMessageContent() == null || dto.getMessageContent().trim().isEmpty()) {
            throw new IllegalArgumentException("营销话术不能为空");
        }

        String taskId = UUID.randomUUID().toString().substring(0, 8);

        // 初始化任务进度
        Map<String, Object> progress = new ConcurrentHashMap<>();
        progress.put("taskId", taskId);
        progress.put("totalCount", dto.getTargetCustomerIds().size());
        progress.put("successCount", 0);
        progress.put("failCount", 0);
        progress.put("status", "RUNNING");
        progress.put("message", "任务已提交，正在准备发送...");
        taskProgress.put(taskId, progress);

        // 异步执行群发
        doBatchSend(taskId, dto.getTargetCustomerIds(), dto.getMessageContent());

        log.info("批量营销任务已提交: taskId={}, 目标客户数={}", taskId, dto.getTargetCustomerIds().size());

        return taskId;
    }

    /**
     * 异步执行批量发送
     */
    @Async
    public void doBatchSend(String taskId, List<Long> customerIds, String message) {
        Map<String, Object> progress = taskProgress.get(taskId);
        if (progress == null) {
            return;
        }

        int total = customerIds.size();
        int success = 0;
        int fail = 0;

        for (int i = 0; i < total; i++) {
            try {
                Long customerId = customerIds.get(i);

                // 模拟发送延迟
                Thread.sleep(100);

                // 模拟 95% 成功率
                if (Math.random() < 0.95) {
                    success++;
                } else {
                    fail++;
                }

                // 更新进度
                progress.put("successCount", success);
                progress.put("failCount", fail);
                progress.put("message", String.format("正在发送 %d/%d", i + 1, total));
                progress.put("progress", (int) ((i + 1) * 100.0 / total));

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                progress.put("status", "INTERRUPTED");
                progress.put("message", "任务被中断");
                log.error("批量营销任务被中断: taskId={}", taskId);
                return;
            } catch (Exception e) {
                fail++;
                log.error("发送失败: customerId={}", customerIds.get(i), e);
            }
        }

        // 任务完成
        progress.put("status", "FINISHED");
        progress.put("message", String.format("发送完成: 成功 %d, 失败 %d", success, fail));
        progress.put("progress", 100);

        log.info("批量营销任务完成: taskId={}, 成功={}, 失败={}", taskId, success, fail);
    }

    /**
     * 获取任务进度
     */
    public Map<String, Object> getTaskProgress(String taskId) {
        Map<String, Object> progress = taskProgress.get(taskId);
        if (progress == null) {
            Map<String, Object> notFound = new HashMap<>();
            notFound.put("status", "NOT_FOUND");
            notFound.put("message", "任务不存在");
            return notFound;
        }
        return new HashMap<>(progress);
    }
}
