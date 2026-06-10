package com.example.crm.controller;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.crm.common.Result;
import com.example.crm.dto.MockPayNotifyDTO;
import com.example.crm.exception.BusinessException;
import com.example.crm.service.MockPayService;

/**
 * 模拟微信支付回调 — 仅开发环境
 * <p>
 * 路径风格与 WeComCallbackController 保持一致。
 * 入口通过 {@code mock-pay.enabled} 配置开关控制：
 * <ul>
 *   <li>local / dev：默认 true，可触发模拟支付</li>
 *   <li>prod：强制 false，所有请求返回 403</li>
 * </ul>
 * </p>
 */
@RestController
@RequestMapping("/api/v1/mock-pay")
public class MockPayController {

    private static final Logger logger = LoggerFactory.getLogger(MockPayController.class);

    @Value("${mock-pay.enabled:false}")
    private boolean mockPayEnabled;

    private final MockPayService mockPayService;

    public MockPayController(MockPayService mockPayService) {
        this.mockPayService = mockPayService;
    }

    /**
     * 接收模拟支付回调
     * <p>
     * POST /api/v1/mock-pay/notify
     * </p>
     *
     * @param dto 回调报文（JSON）
     * @return 统一响应，data 字段为成功消息文本
     */
    @PostMapping("/notify")
    public Result<String> handleNotify(@RequestBody MockPayNotifyDTO dto) {
        // 1) 环境开关校验：prod 环境直接拒绝
        if (!mockPayEnabled) {
            logger.warn("[MOCK] 收到回调但 mock-pay.enabled=false，拒绝处理");
            throw new BusinessException(403, "模拟支付回调未启用");
        }

        // 2) 打印入参日志
        logger.info("[MOCK] 收到模拟支付回调: openid={}, totalFee={}分, outTradeNo={}",
                dto.getOpenid(), dto.getTotalFee(), dto.getOutTradeNo());

        // 3) 业务处理
        Map<String, Object> result = mockPayService.handlePayment(dto);

        // 4) 构造成功消息并返回
        String message = String.format(
                "支付处理成功：客户 %s 累计成交更新为 %s 元，复购 %d 次",
                result.get("customerName"),
                result.get("newDealAmount"),
                result.get("newRebuyCount")
        );
        return Result.success(message);
    }
}
