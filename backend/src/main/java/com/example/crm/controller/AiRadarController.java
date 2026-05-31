package com.example.crm.controller;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.crm.common.Result;
import com.example.crm.service.AiAnalysisService;

/**
 * AI 商机雷达接口
 */
@RestController
@RequestMapping("/api/v1/ai/radar")
public class AiRadarController {

    private final AiAnalysisService aiAnalysisService;

    public AiRadarController(AiAnalysisService aiAnalysisService) {
        this.aiAnalysisService = aiAnalysisService;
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
        List<Map<String, Object>> result = aiAnalysisService.getDashboardSummary();
        return Result.success(result);
    }

    /**
     * 获取高意向客户列表（成交概率 >= 80%，降序，前10条）
     */
    @GetMapping("/top-opportunities")
    public Result<List<Map<String, Object>>> getTopOpportunities() {
        List<Map<String, Object>> result = aiAnalysisService.getTopOpportunities();
        return Result.success(result);
    }

    /**
     * 获取已存储的雷达结果（不调用AI）
     */
    @GetMapping("/result")
    public Result<Map<String, Object>> getResult(@RequestParam Long customerId) {
        Map<String, Object> result = aiAnalysisService.getRadarResult(customerId);
        return Result.success(result);
    }
}
