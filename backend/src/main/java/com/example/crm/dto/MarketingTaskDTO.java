package com.example.crm.dto;

import java.util.List;

/**
 * 批量营销任务 DTO
 */
public class MarketingTaskDTO {

    /** 目标客户 ID 列表 */
    private List<Long> targetCustomerIds;

    /** 营销话术内容 */
    private String messageContent;

    /** 是否仅推演（不实际发送） */
    private Boolean predictOnly;

    public List<Long> getTargetCustomerIds() {
        return targetCustomerIds;
    }

    public void setTargetCustomerIds(List<Long> targetCustomerIds) {
        this.targetCustomerIds = targetCustomerIds;
    }

    public String getMessageContent() {
        return messageContent;
    }

    public void setMessageContent(String messageContent) {
        this.messageContent = messageContent;
    }

    public Boolean getPredictOnly() {
        return predictOnly;
    }

    public void setPredictOnly(Boolean predictOnly) {
        this.predictOnly = predictOnly;
    }
}
