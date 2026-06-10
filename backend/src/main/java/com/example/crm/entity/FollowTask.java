package com.example.crm.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.example.crm.common.BaseEntity;

@TableName("follow_task")
public class FollowTask extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long customerId;

    private String taskType;

    private LocalDateTime triggerTime;

    private String status;

    /** 优先级 HIGH/MEDIUM/LOW 来自 SopStepVO.priority */
    private String priority;

    /** 建议任务隐藏态: 0=主任务 1=被合并隐藏 */
    private Integer hidden;

    private Long sopTemplateId;

    @TableField(exist = false)
    private String customerName;

    @TableField(exist = false)
    private String customerPhone;

    @TableField(exist = false)
    private LocalDateTime customerLastContactTime;

    @TableField(exist = false)
    private Integer customerIntimacyScore;

    /**
     * 从 taskType 解析出的 actionType（MESSAGE/CALL/MEETING/MILESTONE）— 仅在 join 查询时填充
     * 不存数据库。前端用它判断该显示"生成消息"还是"标记完成（电话/会议/里程碑）"按钮
     */
    @TableField(exist = false)
    private String actionType;

    @Override
    public Long getId() {
        return id;
    }

    @Override
    public void setId(Long id) {
        this.id = id;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public String getTaskType() {
        return taskType;
    }

    public void setTaskType(String taskType) {
        this.taskType = taskType;
    }

    public LocalDateTime getTriggerTime() {
        return triggerTime;
    }

    public void setTriggerTime(LocalDateTime triggerTime) {
        this.triggerTime = triggerTime;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public Integer getHidden() {
        return hidden;
    }

    public void setHidden(Integer hidden) {
        this.hidden = hidden;
    }

    public Long getSopTemplateId() {
        return sopTemplateId;
    }

    public void setSopTemplateId(Long sopTemplateId) {
        this.sopTemplateId = sopTemplateId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public void setCustomerPhone(String customerPhone) {
        this.customerPhone = customerPhone;
    }

    public LocalDateTime getCustomerLastContactTime() {
        return customerLastContactTime;
    }

    public void setCustomerLastContactTime(LocalDateTime customerLastContactTime) {
        this.customerLastContactTime = customerLastContactTime;
    }

    public Integer getCustomerIntimacyScore() {
        return customerIntimacyScore;
    }

    public void setCustomerIntimacyScore(Integer customerIntimacyScore) {
        this.customerIntimacyScore = customerIntimacyScore;
    }

    public String getActionType() {
        return actionType;
    }

    public void setActionType(String actionType) {
        this.actionType = actionType;
    }
}
