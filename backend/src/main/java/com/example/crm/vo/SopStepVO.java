package com.example.crm.vo;

/**
 * SOP 单步动作 VO
 * <p>
 * 描述一项标准操作流程中的具体动作：标题、说明、动作类型、优先级、建议完成时间。
 * </p>
 */
public class SopStepVO {

    /** 步骤序号（1-5） */
    private Integer order;

    /** 步骤标题 */
    private String title;

    /** 步骤说明（话术建议 / 操作要点） */
    private String description;

    /** 动作类型：MESSAGE / CALL / MEETING / MILESTONE */
    private String actionType;

    /** 动作类型标签（中文） */
    private String actionTypeLabel;

    /** 优先级：HIGH / MEDIUM / LOW */
    private String priority;

    /** 优先级标签（中文） */
    private String priorityLabel;

    /** 建议完成时间（距今 N 天） */
    private Integer dueDays;

    public Integer getOrder() {
        return order;
    }

    public void setOrder(Integer order) {
        this.order = order;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getActionType() {
        return actionType;
    }

    public void setActionType(String actionType) {
        this.actionType = actionType;
    }

    public String getActionTypeLabel() {
        return actionTypeLabel;
    }

    public void setActionTypeLabel(String actionTypeLabel) {
        this.actionTypeLabel = actionTypeLabel;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public String getPriorityLabel() {
        return priorityLabel;
    }

    public void setPriorityLabel(String priorityLabel) {
        this.priorityLabel = priorityLabel;
    }

    public Integer getDueDays() {
        return dueDays;
    }

    public void setDueDays(Integer dueDays) {
        this.dueDays = dueDays;
    }
}
