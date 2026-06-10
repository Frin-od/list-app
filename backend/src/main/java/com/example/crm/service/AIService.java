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
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import com.example.crm.config.AiConfig;
import com.example.crm.exception.BusinessException;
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

        } catch (HttpClientErrorException e) {
            // DashScope 返回 4xx 时解析具体错误码（欠费 / Key 无效 / 限流等）
            String errorCode = parseDashScopeErrorCode(e.getResponseBodyAsString());
            int httpStatus = e.getStatusCode().value();
            String userMessage = switch (errorCode) {
                case "Arrearage" -> "AI 模型 token 余额不足，请充值后重试";
                case "InvalidApiKey" -> "AI API Key 无效，请联系管理员";
                case "Throttling.RateQuota" -> "AI 调用频率超限，请稍后重试";
                case "AllocationQuota.FreeTierOnly" ->
                    "AI 免费额度已用完，请联系管理员切换到付费模型或在阿里云百炼控制台关闭「仅免费额度」模式";
                case "QuotaExceeded" -> "AI 配额已耗尽，请联系管理员";
                case "Model.NotFound" -> "AI 模型不存在或无权访问，请联系管理员检查模型配置";
                default -> "AI 服务调用失败" +
                    (errorCode.isEmpty() ? " (HTTP " + httpStatus + ")" : ": " + errorCode);
            };
            int businessCode = (httpStatus == 401 || httpStatus == 403) ? 503 : 500;
            log.error("AI API 调用被拒: code={}, http={}, message={}", errorCode, httpStatus, e.getMessage());
            throw new BusinessException(businessCode, userMessage);
        } catch (Exception e) {
            log.error("AI API 调用失败: {}", e.getMessage(), e);
            throw new BusinessException(500, "AI 服务暂时不可用，请稍后重试");
        }
    }

    /**
     * 从 DashScope 错误响应体中解析错误码
     * 响应格式: {"code": "Arrearage", "message": "...", "request_id": "..."}
     */
    private String parseDashScopeErrorCode(String responseBody) {
        try {
            JsonNode node = objectMapper.readTree(responseBody);
            return node.path("code").asText("");
        } catch (Exception e) {
            log.debug("无法解析 DashScope 错误响应体: {}", responseBody);
            return "";
        }
    }
}
