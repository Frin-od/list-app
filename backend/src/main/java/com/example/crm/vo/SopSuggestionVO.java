package com.example.crm.vo;

import java.util.List;
import java.util.Map;

/**
 * SOP 客户运营建议 VO
 * <p>
 * 综合本地启发式分析 + 可选 AI 复核，输出当前客户的熟络程度阶段、关键指标
 * 以及 5 步操作清单。
 * </p>
 */
public class SopSuggestionVO {

    /** 客户ID */
    private Long customerId;

    /** 阶段代码：NEW_CUSTOMER / ENGAGED / LOYAL_CUSTOMER / DORMANT / PROSPECT / VIP */
    private String stage;

    /** 阶段中文标签 */
    private String stageLabel;

    /** 阶段描述（用于在 UI 中显示一句简短解释） */
    private String stageDescription;

    /** 当前亲密分（0-100） */
    private Integer intimacyScore;

    /** 关键指标：daysSinceLastContact / daysSinceLastDeal / recentMessageCount30d / hasExplicitNeed / hasThanked / closingProbability */
    private Map<String, Object> metrics;

    /** SOP 步骤清单（5 步） */
    private List<SopStepVO> steps;

    /** AI 智能建议（仅对高价值客户可能存在，可能为 null） */
    private String aiSummary;

    /** AI 是否实际被调用 */
    private Boolean aiCalled;

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public String getStage() {
        return stage;
    }

    public void setStage(String stage) {
        this.stage = stage;
    }

    public String getStageLabel() {
        return stageLabel;
    }

    public void setStageLabel(String stageLabel) {
        this.stageLabel = stageLabel;
    }

    public String getStageDescription() {
        return stageDescription;
    }

    public void setStageDescription(String stageDescription) {
        this.stageDescription = stageDescription;
    }

    public Integer getIntimacyScore() {
        return intimacyScore;
    }

    public void setIntimacyScore(Integer intimacyScore) {
        this.intimacyScore = intimacyScore;
    }

    public Map<String, Object> getMetrics() {
        return metrics;
    }

    public void setMetrics(Map<String, Object> metrics) {
        this.metrics = metrics;
    }

    public List<SopStepVO> getSteps() {
        return steps;
    }

    public void setSteps(List<SopStepVO> steps) {
        this.steps = steps;
    }

    public String getAiSummary() {
        return aiSummary;
    }

    public void setAiSummary(String aiSummary) {
        this.aiSummary = aiSummary;
    }

    public Boolean getAiCalled() {
        return aiCalled;
    }

    public void setAiCalled(Boolean aiCalled) {
        this.aiCalled = aiCalled;
    }
}
