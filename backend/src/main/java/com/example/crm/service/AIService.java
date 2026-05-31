package com.example.crm.service;

import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.example.crm.config.AiConfig;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * AI 基础服务 - 封装与大模型交互的通用方法
 */
@Service
public class AIService {

    private static final Logger log = LoggerFactory.getLogger(AIService.class);

    private final AiConfig aiConfig;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public AIService(AiConfig aiConfig, RestTemplateBuilder restTemplateBuilder) {
        this.aiConfig = aiConfig;
        this.objectMapper = new ObjectMapper();

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(aiConfig.getTimeoutSeconds() * 1000);
        this.restTemplate = restTemplateBuilder.requestFactory(() -> factory).build();
    }

    /**
     * 调用大模型 API 生成内容
     *
     * @param prompt 提示词
     * @return 生成的文本内容
     */
    public String generateContent(String prompt) {
        try {
            String url = aiConfig.getBaseUrl() + "/chat/completions";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(aiConfig.getApiKey());

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", aiConfig.getModel());
            // system 角色合并到 user prompt，兼容 MiMo 等不支持 system role 的模型
            String fullPrompt = "你是一名专业的销售顾问和客户关系管理专家。\n\n" + prompt;
            requestBody.put("messages", new Object[]{
                    Map.of("role", "user", "content", fullPrompt)
            });
            requestBody.put("temperature", 0.7);
            requestBody.put("max_tokens", 1000);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            log.info("调用 AI API: provider={}, model={}", aiConfig.getProvider(), aiConfig.getModel());
            String response = restTemplate.postForObject(url, entity, String.class);

            JsonNode jsonNode = objectMapper.readTree(response);
            String content = jsonNode.path("choices").path(0).path("message").path("content").asText();

            // 内容为空时重试一次（MiMo 等模型偶尔返回空）
            if (content.isEmpty()) {
                log.warn("AI 返回内容为空，重试一次...");
                response = restTemplate.postForObject(url, entity, String.class);
                jsonNode = objectMapper.readTree(response);
                content = jsonNode.path("choices").path(0).path("message").path("content").asText();
            }

            log.info("AI 生成完成，内容长度: {}", content.length());
            return content;

        } catch (Exception e) {
            log.error("AI API 调用失败: {}", e.getMessage(), e);
            throw new RuntimeException("AI 服务暂时不可用，请稍后重试: " + e.getMessage());
        }
    }
}
