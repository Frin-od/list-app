package com.example.crm.service;

import java.util.Map;

import com.example.crm.dto.MockPayNotifyDTO;

/**
 * 模拟微信支付回调 — 业务服务接口
 * <p>
 * 仅在 {@code mock-pay.enabled=true} 时由 MockPayController 调用。
 * 负责根据 openid 找到客户，累加成交金额与复购次数，并触发 AI 洞察更新。
 * </p>
 */
public interface MockPayService {

    /**
     * 处理模拟支付回调
     *
     * @param dto 回调报文（openid / totalFee / outTradeNo）
     * @return 更新结果摘要：{ customerId, customerName, newDealAmount, newRebuyCount }
     */
    Map<String, Object> handlePayment(MockPayNotifyDTO dto);
}
