package com.example.crm.controller;

import com.example.crm.common.Result;
import com.example.crm.config.AiConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Mock 配置控制器
 * 提供前端动态切换 Mock 模式的 API
 */
@RestController
@RequestMapping("/api/v1/mock")
public class MockConfigController {

    private static final Logger logger = LoggerFactory.getLogger(MockConfigController.class);

    private final AiConfig aiConfig;

    public MockConfigController(AiConfig aiConfig) {
        this.aiConfig = aiConfig;
    }

    /**
     * 获取当前 Mock 配置状态
     */
    @GetMapping("/ai-status")
    public Result<Map<String, Object>> getAiMockStatus() {
        Map<String, Object> data = new HashMap<>();
        data.put("mockEnabled", aiConfig.getMockEnabled());
        data.put("aiConfigured", isAiConfigured());
        data.put("provider", aiConfig.getProvider());
        data.put("model", aiConfig.getModel());
        data.put("mockMode", Boolean.TRUE.equals(aiConfig.getMockEnabled()) ? "模拟模式" : "真实API模式");

        logger.info("前端查询 AI Mock 状态: mockEnabled={}, aiConfigured={}",
                aiConfig.getMockEnabled(), isAiConfigured());

        return Result.success(data);
    }

    /**
     * 切换 Mock 模式
     * @param enabled true=开启Mock模式, false=关闭Mock模式
     */
    @PostMapping("/ai-toggle")
    public Result<Map<String, Object>> toggleAiMock(@RequestParam boolean enabled) {
        boolean previousValue = Boolean.TRUE.equals(aiConfig.getMockEnabled());
        aiConfig.setMockEnabled(enabled);

        logger.info("AI Mock 模式切换: {} -> {}, 操作者: 前端界面",
                previousValue ? "开启" : "关闭", enabled ? "开启" : "关闭");

        Map<String, Object> data = new HashMap<>();
        data.put("mockEnabled", aiConfig.getMockEnabled());
        data.put("previousValue", previousValue);
        data.put("currentMode", enabled ? "模拟模式" : "真实API模式");
        data.put("message", enabled ? "已切换到模拟模式，AI打标将返回预设数据" : "已切换到真实API模式");

        return Result.success(data);
    }

    /**
     * 检查 AI 是否已正确配置（真实API模式需要有效的API Key）
     */
    private boolean isAiConfigured() {
        String apiKey = aiConfig.getApiKey();
        return apiKey != null
                && !apiKey.isEmpty()
                && !apiKey.startsWith("sk-your")
                && !apiKey.startsWith("sk-xxx");
    }
}
