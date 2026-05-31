package com.example.crm.dto;

/**
 * AI 话术生成请求 DTO
 */
public class ScriptGenerationDTO {

    /** 客户 ID */
    private Long customerId;

    /**
     * 场景类型：
     * BREAK_ICE - 破冰
     * PROMOTE - 促单
     * RETAIN - 挽留
     */
    private String scenario;

    /**
     * 话术风格：
     * PROFESSIONAL - 专业
     * FRIENDLY - 亲切
     * HUMOROUS - 幽默
     */
    private String style;

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public String getScenario() {
        return scenario;
    }

    public void setScenario(String scenario) {
        this.scenario = scenario;
    }

    public String getStyle() {
        return style;
    }

    public void setStyle(String style) {
        this.style = style;
    }
}
