package com.example.crm.service;

import com.example.crm.entity.Customer;
import com.example.crm.entity.SopMessageTemplate;

/**
 * SOP 节点话术模板服务
 */
public interface SopMessageTemplateService {

    /**
     * 按 (stage, stepTitle) 查默认话术，找不到返回 null
     */
    SopMessageTemplate getTemplate(String stage, String stepTitle);

    /**
     * 把模板里的 {name} {stageLabel} 等占位符替换为客户/阶段实际值
     */
    String fillPlaceholders(String template, Customer customer, String stageLabel);
}
