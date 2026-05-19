package com.example.crm.async;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
public class MessageTask {

    private static final Logger log = LoggerFactory.getLogger(MessageTask.class);

    @Async("taskExecutor")
    @SuppressWarnings("java:S2925")
    public void sendBatchMessage(List<Long> customerIds, String message) {
        log.info("开始批量发送消息，客户数量: {}", customerIds.size());
        for (Long customerId : customerIds) {
            try {
                Thread.sleep(100);
                log.info("发送消息给客户: {}, 内容: {}", customerId, message);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("消息发送被中断", e);
            }
        }
        log.info("批量消息发送完成");
    }
}
