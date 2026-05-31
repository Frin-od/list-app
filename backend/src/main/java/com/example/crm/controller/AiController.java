package com.example.crm.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.crm.common.Result;
import com.example.crm.dto.ScriptGenerationDTO;
import com.example.crm.service.AiInsightService;
import com.example.crm.service.AiScriptService;

/**
 * AI 智能服务接口
 */
@RestController
@RequestMapping("/api/v1/ai")
public class AiController {

    private final AiScriptService aiScriptService;
    private final AiInsightService aiInsightService;

    public AiController(AiScriptService aiScriptService, AiInsightService aiInsightService) {
        this.aiScriptService = aiScriptService;
        this.aiInsightService = aiInsightService;
    }

    /**
     * 生成智能话术
     */
    @PostMapping("/script/generate")
    public Result<Map<String, Object>> generateScript(@RequestBody ScriptGenerationDTO dto) {
        Map<String, Object> result = aiScriptService.generateScript(dto);
        return Result.success(result);
    }

    /**
     * 润色话术
     */
    @PostMapping("/script/polish")
    public Result<Map<String, Object>> polishScript(@RequestBody Map<String, String> request) {
        String originalText = request.get("originalText");
        String targetStyle = request.get("targetStyle");

        if (originalText == null || originalText.trim().isEmpty()) {
            return Result.error("原始话术不能为空");
        }

        Map<String, Object> result = aiScriptService.polishScript(originalText, targetStyle);
        return Result.success(result);
    }

    /**
     * 获取下一步最佳行动建议（NBA）
     */
    @GetMapping("/insight/nba")
    public Result<Map<String, Object>> getNextBestAction(@RequestParam Long customerId) {
        Map<String, Object> result = aiInsightService.getNextBestAction(customerId);
        return Result.success(result);
    }

    /**
     * 手动触发流失风险扫描
     */
    @PostMapping("/insight/scan-risk")
    public Result<Map<String, Object>> scanChurnRisk() {
        Map<String, Object> result = aiInsightService.scanChurnRisk();
        return Result.success(result);
    }
}
