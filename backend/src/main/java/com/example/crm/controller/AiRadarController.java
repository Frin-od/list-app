package com.example.crm.controller;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.crm.common.Result;
import com.example.crm.common.UserContext;
import com.example.crm.dao.UserMapper;
import com.example.crm.entity.User;
import com.example.crm.service.AiAnalysisService;

/**
 * AI 商机雷达接口
 * <p>
 * 所有列表类接口（dashboard-summary / top-opportunities）均按
 * {@code filterUserId} 做数据隔离：管理员看全量，非管理员只看自己名下。
 * 模式与 {@code DashboardController} 一致。
 * </p>
 */
@RestController
@RequestMapping("/api/v1/ai/radar")
public class AiRadarController {

    private static final Logger log = LoggerFactory.getLogger(AiRadarController.class);

    private final AiAnalysisService aiAnalysisService;
    private final UserMapper userMapper;

    public AiRadarController(AiAnalysisService aiAnalysisService, UserMapper userMapper) {
        this.aiAnalysisService = aiAnalysisService;
        this.userMapper = userMapper;
    }

    /**
     * 手动触发分析（绕过冷却机制）
     */
    @PostMapping("/analyze")
    public Result<Map<String, Object>> analyze(@RequestParam Long customerId) {
        Map<String, Object> result = aiAnalysisService.analyzeCustomer(customerId, true);
        return Result.success(result);
    }

    /**
     * 首页仪表盘摘要：高意向客户聚合（含产品推荐和关怀提醒）
     */
    @GetMapping("/dashboard-summary")
    public Result<List<Map<String, Object>>> getDashboardSummary() {
        Long filterUserId = resolveFilterUserId();
        log.info("AI dashboard-summary requested: filterUserId={}", filterUserId);
        return Result.success(aiAnalysisService.getDashboardSummary(filterUserId));
    }

    /**
     * 获取高意向客户列表（成交概率 >= 80%，降序，前10条）
     */
    @GetMapping("/top-opportunities")
    public Result<List<Map<String, Object>>> getTopOpportunities() {
        Long filterUserId = resolveFilterUserId();
        log.info("AI top-opportunities requested: filterUserId={}", filterUserId);
        return Result.success(aiAnalysisService.getTopOpportunities(filterUserId));
    }

    /**
     * 获取已存储的雷达结果（不调用AI）
     */
    @GetMapping("/result")
    public Result<Map<String, Object>> getResult(@RequestParam Long customerId) {
        Map<String, Object> result = aiAnalysisService.getRadarResult(customerId);
        return Result.success(result);
    }

    /**
     * 计算当前用户的过滤 ID：admin 看全量返回 null；其他用户返回自身 userId。
     */
    private Long resolveFilterUserId() {
        if (UserContext.isAdmin()) {
            return null;
        }
        String username = UserContext.getCurrentUsername().orElse(null);
        if (username == null) {
            return null;
        }
        User user = userMapper.selectByUsername(username);
        return user != null ? user.getId() : null;
    }
}
