package com.example.crm.controller;

import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.crm.common.Result;
import com.example.crm.dto.ConfirmSuggestionRequest;
import com.example.crm.entity.AiSuggestion;
import com.example.crm.service.AiSuggestionService;

@RestController
@RequestMapping("/api/v1/ai")
public class AiSuggestionController {

    private static final Logger logger = LoggerFactory.getLogger(AiSuggestionController.class);

    private final AiSuggestionService aiSuggestionService;

    public AiSuggestionController(AiSuggestionService aiSuggestionService) {
        this.aiSuggestionService = aiSuggestionService;
    }

    @PostMapping("/suggest-tags")
    public Result<Map<String, Object>> suggestTags(@RequestBody Map<String, Long> request) {
        Long customerId = request.get("customer_id");
        if (customerId == null) {
            return Result.error(400, "customer_id 不能为空");
        }

        // 同步标记旧 PENDING 建议，防止前端轮询拿到旧数据
        aiSuggestionService.supersedePendingSuggestion(customerId);

        try {
            java.util.concurrent.CompletableFuture<Void> future = aiSuggestionService.suggestTagsForCustomer(customerId);
            try {
                future.get(10, java.util.concurrent.TimeUnit.SECONDS);
            } catch (java.util.concurrent.TimeoutException e) {
                return Result.success(Map.of("message", "AI 分析任务已提交，正在后台处理中，请稍后刷新查看"));
            } catch (java.util.concurrent.ExecutionException e) {
                Throwable cause = e.getCause();
                String errorMessage = cause != null ? cause.getMessage() : "未知错误";
                if (errorMessage.contains("API Key 未配置")) {
                    return Result.error(500, "AI 服务未配置：请在 application.yml 中配置 ai.api-key");
                } else if (errorMessage.contains("余额不足")) {
                    return Result.error(500, "AI 调用失败：余额不足，请充值后重试");
                } else if (errorMessage.contains("timeout")) {
                    return Result.error(500, "AI 调用失败：网络超时，请检查网络后重试");
                } else if (errorMessage.contains("Failed to parse JSON")) {
                    return Result.error(500, "AI 调用失败：AI 返回数据格式异常，请重试");
                } else {
                    return Result.error(500, "AI 智能打标失败：" + errorMessage);
                }
            }

            Map<String, Object> data = new HashMap<>();
            data.put("message", "AI 分析任务已提交，请稍后查看");
            return Result.success(data);
        } catch (Exception e) {
            logger.error("AI 智能打标失败", e);
            String errorMessage = e.getMessage();
            if (errorMessage != null && errorMessage.contains("API Key 未配置")) {
                return Result.error(500, "AI 服务未配置：请在 application.yml 中配置 ai.api-key");
            } else if (errorMessage != null && errorMessage.contains("余额不足")) {
                return Result.error(500, "AI 调用失败：余额不足，请充值后重试");
            } else if (errorMessage != null && errorMessage.contains("timeout")) {
                return Result.error(500, "AI 调用失败：网络超时，请检查网络后重试");
            } else {
                return Result.error(500, "AI 智能打标失败：" + (errorMessage != null ? errorMessage : "未知错误"));
            }
        }
    }

    @GetMapping("/suggestion")
    public Result<AiSuggestion> getSuggestion(@RequestParam("customerId") Long customerId) {
        AiSuggestion suggestion = aiSuggestionService.getPendingSuggestion(customerId);
        if (suggestion == null) {
            return Result.success(null);
        }
        return Result.success(suggestion);
    }

    @PostMapping("/suggestion/action")
    public Result<String> handleSuggestionAction(@RequestBody Map<String, Object> request) {
        logger.info("收到AI建议决策请求: {}", request);

        Long suggestionId = null;
        Object suggestionIdObj = request.get("suggestion_id");
        if (suggestionIdObj != null) {
            if (suggestionIdObj instanceof Number) {
                suggestionId = ((Number) suggestionIdObj).longValue();
            } else {
                try {
                    suggestionId = Long.parseLong(suggestionIdObj.toString());
                } catch (NumberFormatException e) {
                    return Result.error(400, "suggestion_id 格式错误");
                }
            }
        }

        String action = request.get("action") != null ? request.get("action").toString() : null;

        if (suggestionId == null || action == null) {
            return Result.error(400, "suggestion_id 和 action 不能为空");
        }

        if (!"APPROVE".equalsIgnoreCase(action) && !"REJECT".equalsIgnoreCase(action)) {
            return Result.error(400, "action 必须是 APPROVE 或 REJECT");
        }

        if ("APPROVE".equalsIgnoreCase(action)) {
            aiSuggestionService.acceptSuggestion(suggestionId);
            return Result.success("已采纳AI建议并自动打标签");
        } else {
            aiSuggestionService.rejectSuggestion(suggestionId);
            return Result.success("已拒绝AI建议");
        }
    }

    /**
     * 新端点：用户确认保存标签（支持现有标签 + 新创建标签）
     * 请求体：
     * {
     *   "suggestionId": 123,
     *   "customerId": 456,
     *   "existingTagNames": ["高净值客户"],
     *   "newTagNames": ["露营爱好者"]
     * }
     */
    @PostMapping("/suggestion/confirm")
    public Result<String> confirmSuggestion(@RequestBody ConfirmSuggestionRequest request) {
        logger.info("收到AI建议确认保存请求: {}", request);

        if (request.getSuggestionId() == null || request.getCustomerId() == null) {
            return Result.error(400, "suggestionId 和 customerId 不能为空");
        }

        // Controller 层校验：空列表检查
        boolean hasExisting = request.getExistingTagNames() != null && !request.getExistingTagNames().isEmpty();
        boolean hasNew = request.getNewTagNames() != null && !request.getNewTagNames().isEmpty();
        if (!hasExisting && !hasNew) {
            return Result.error(400, "请至少选择一个现有标签或新标签");
        }

        try {
            aiSuggestionService.confirmSuggestion(request);
            return Result.success("标签保存成功，新标签已自动创建并关联到客户");
        } catch (IllegalArgumentException e) {
            logger.warn("确认保存AI建议参数错误: {}", e.getMessage());
            return Result.error(400, e.getMessage());
        } catch (Exception e) {
            logger.error("确认保存AI建议失败", e);
            return Result.error(500, "保存失败，请稍后重试: " + e.getMessage());
        }
    }
}
