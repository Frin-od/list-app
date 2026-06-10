package com.example.crm.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * SOP 步骤模板实体
 * <p>
 * 对应数据库表 sop_step_template，存储各阶段的运营步骤模板
 * </p>
 */
@TableName("sop_step_template")
public class SopStepTemplate {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 阶段代码: VIP, DORMANT, LOYAL_CUSTOMER, ENGAGED, NEW_CUSTOMER, PROSPECT */
    private String stage;

    /** 步骤序号(从1开始) */
    private Integer stepOrder;

    /** 步骤标题 */
    private String title;

    /** 步骤详细说明 */
    private String description;

    /** 动作类型: MESSAGE, CALL, MEETING, MILESTONE */
    private String actionType;

    /** 动作类型中文标签 */
    private String actionTypeLabel;

    /** 优先级: HIGH, MEDIUM, LOW */
    private String priority;

    /** 优先级中文标签 */
    private String priorityLabel;

    /** 距今N天执行 */
    private Integer dueDays;

    /** 是否启用: 1=启用, 0=禁用 */
    private Integer enabled;

    /** 删除标记: 0=正常, 1=已删除 */
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    // ==================== Getters and Setters ====================

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getStage() {
        return stage;
    }

    public void setStage(String stage) {
        this.stage = stage;
    }

    public Integer getStepOrder() {
        return stepOrder;
    }

    public void setStepOrder(Integer stepOrder) {
        this.stepOrder = stepOrder;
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

    public Integer getEnabled() {
        return enabled;
    }

    public void setEnabled(Integer enabled) {
        this.enabled = enabled;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }
}
