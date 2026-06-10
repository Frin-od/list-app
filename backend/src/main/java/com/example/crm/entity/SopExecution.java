package com.example.crm.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * SOP 节点执行记录 — 每次"发送消息"都插一行
 */
@TableName("sop_execution")
public class SopExecution {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long followTaskId;

    private Long customerId;

    private String stage;

    private String stepTitle;

    private String actionType;

    /** 行为详情（用于 CALL/MEETING/MILESTONE 记录备注） */
    private String actionDetail;

    private String messageContent;

    private String wecomMsgid;

    private Integer wecomResponseCode;

    private String wecomResponseMsg;

    private String status;

    private LocalDateTime executedAt;

    private Long executedBy;

    private String verificationStatus;

    private LocalDateTime verificationCheckedAt;

    private Long verificationMatchId;

    private LocalDateTime createTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getFollowTaskId() {
        return followTaskId;
    }

    public void setFollowTaskId(Long followTaskId) {
        this.followTaskId = followTaskId;
    }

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

    public String getStepTitle() {
        return stepTitle;
    }

    public void setStepTitle(String stepTitle) {
        this.stepTitle = stepTitle;
    }

    public String getActionType() {
        return actionType;
    }

    public void setActionType(String actionType) {
        this.actionType = actionType;
    }

    public String getActionDetail() {
        return actionDetail;
    }

    public void setActionDetail(String actionDetail) {
        this.actionDetail = actionDetail;
    }

    public String getMessageContent() {
        return messageContent;
    }

    public void setMessageContent(String messageContent) {
        this.messageContent = messageContent;
    }

    public String getWecomMsgid() {
        return wecomMsgid;
    }

    public void setWecomMsgid(String wecomMsgid) {
        this.wecomMsgid = wecomMsgid;
    }

    public Integer getWecomResponseCode() {
        return wecomResponseCode;
    }

    public void setWecomResponseCode(Integer wecomResponseCode) {
        this.wecomResponseCode = wecomResponseCode;
    }

    public String getWecomResponseMsg() {
        return wecomResponseMsg;
    }

    public void setWecomResponseMsg(String wecomResponseMsg) {
        this.wecomResponseMsg = wecomResponseMsg;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getExecutedAt() {
        return executedAt;
    }

    public void setExecutedAt(LocalDateTime executedAt) {
        this.executedAt = executedAt;
    }

    public Long getExecutedBy() {
        return executedBy;
    }

    public void setExecutedBy(Long executedBy) {
        this.executedBy = executedBy;
    }

    public String getVerificationStatus() {
        return verificationStatus;
    }

    public void setVerificationStatus(String verificationStatus) {
        this.verificationStatus = verificationStatus;
    }

    public LocalDateTime getVerificationCheckedAt() {
        return verificationCheckedAt;
    }

    public void setVerificationCheckedAt(LocalDateTime verificationCheckedAt) {
        this.verificationCheckedAt = verificationCheckedAt;
    }

    public Long getVerificationMatchId() {
        return verificationMatchId;
    }

    public void setVerificationMatchId(Long verificationMatchId) {
        this.verificationMatchId = verificationMatchId;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }
}
