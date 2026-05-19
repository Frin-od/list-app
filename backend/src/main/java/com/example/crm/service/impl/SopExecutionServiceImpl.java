package com.example.crm.service.impl;

import com.example.crm.service.SopExecutionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class SopExecutionServiceImpl implements SopExecutionService {

    private static final Logger log = LoggerFactory.getLogger(SopExecutionServiceImpl.class);

    @Override
    public Map<String, Object> executeCouponDispatch(Long customerId, Long operatorId) {
        log.info("SOP 发券开始，客户ID: {}, 操作人ID: {}", customerId, operatorId);

        List<Map<String, Object>> steps = new ArrayList<>();
        long startTime = System.currentTimeMillis();

        // 步骤 1：生成二维码
        sleepQuietly(800);
        steps.add(Map.of(
                "step", "generate_qr",
                "stepName", "生成优惠券二维码",
                "status", "done",
                "message", "已生成优惠券二维码",
                "duration", System.currentTimeMillis() - startTime
        ));
        log.info("SOP 步骤1完成：生成二维码");

        // 步骤 2：发送消息
        sleepQuietly(1200);
        steps.add(Map.of(
                "step", "send_message",
                "stepName", "发送优惠券消息",
                "status", "done",
                "message", "已向客户发送优惠券消息",
                "duration", System.currentTimeMillis() - startTime
        ));
        log.info("SOP 步骤2完成：发送消息");

        // 步骤 3：更新标签
        sleepQuietly(500);
        steps.add(Map.of(
                "step", "update_tag",
                "stepName", "更新客户标签",
                "status", "done",
                "message", "已为客户添加「已发券」标签",
                "duration", System.currentTimeMillis() - startTime
        ));
        log.info("SOP 步骤3完成：更新标签");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("customerId", customerId);
        result.put("qrCodeUrl", "https://api.qrserver.com/v1/create-qr-code/?size=200x200&data=coupon-mock-" + customerId);
        result.put("steps", steps);
        result.put("totalDuration", System.currentTimeMillis() - startTime);

        log.info("SOP 发券完成，客户ID: {}，总耗时: {}ms", customerId, result.get("totalDuration"));
        return result;
    }

    private void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("SOP 执行被中断", e);
        }
    }
}
