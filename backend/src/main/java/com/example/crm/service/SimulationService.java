package com.example.crm.service;

import java.util.Map;

public interface SimulationService {

    /**
     * 模拟消息发送效果。
     * 基于规则计算打开率和回复率。
     * @param customerId 目标客户ID
     * @param message 要模拟的话术内容
     * @return 包含 openRate 和 replyRate 的 map
     */
    Map<String, Object> simulateSend(Long customerId, String message);
}
