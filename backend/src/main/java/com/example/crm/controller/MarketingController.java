package com.example.crm.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.crm.common.Result;
import com.example.crm.dto.MarketingTaskDTO;
import com.example.crm.service.MarketingService;

/**
 * 批量营销控制器
 */
@RestController
@RequestMapping("/api/v1/marketing")
public class MarketingController {

    private final MarketingService marketingService;

    public MarketingController(MarketingService marketingService) {
        this.marketingService = marketingService;
    }

    /**
     * 推演预测 - 返回预计打开率和转化率
     */
    @PostMapping("/predict")
    public Result<Map<String, Object>> predict(@RequestBody MarketingTaskDTO dto) {
        Map<String, Object> result = marketingService.predictConversion(
                dto.getTargetCustomerIds(), dto.getMessageContent());
        return Result.success(result);
    }

    /**
     * 触发异步群发任务
     */
    @PostMapping("/execute")
    public Result<Map<String, String>> execute(@RequestBody MarketingTaskDTO dto) {
        String taskId = marketingService.executeBatchMarketing(dto);
        return Result.success(Map.of("taskId", taskId, "message", "任务已提交"));
    }

    /**
     * 轮询任务进度
     */
    @GetMapping("/task/{taskId}/progress")
    public Result<Map<String, Object>> getProgress(@PathVariable String taskId) {
        Map<String, Object> progress = marketingService.getTaskProgress(taskId);
        return Result.success(progress);
    }
}
