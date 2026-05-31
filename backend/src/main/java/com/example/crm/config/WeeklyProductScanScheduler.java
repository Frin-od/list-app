package com.example.crm.config;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.example.crm.service.AiAnalysisService;

/**
 * 周度深度商机扫描定时任务
 */
@Component
public class WeeklyProductScanScheduler {

    private static final Logger log = LoggerFactory.getLogger(WeeklyProductScanScheduler.class);

    private final AiAnalysisService aiAnalysisService;

    public WeeklyProductScanScheduler(AiAnalysisService aiAnalysisService) {
        this.aiAnalysisService = aiAnalysisService;
    }

    @Scheduled(cron = "0 0 0 ? * SUN")
    public void weeklyDeepScan() {
        log.info("周度深度商机扫描开始...");
        try {
            Map<String, Object> result = aiAnalysisService.weeklyDeepScan();
            log.info("周度深度扫描完成: {}", result);
        } catch (Exception e) {
            log.error("周度深度扫描失败", e);
        }
    }
}
