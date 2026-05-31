package com.example.crm.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.example.crm.service.FollowTaskService;

@Component
public class FollowTaskScheduler {

    private static final Logger logger = LoggerFactory.getLogger(FollowTaskScheduler.class);

    private final FollowTaskService followTaskService;

    public FollowTaskScheduler(FollowTaskService followTaskService) {
        this.followTaskService = followTaskService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        new Thread(() -> {
            try {
                Thread.sleep(5 * 60 * 1000);
                logger.info("启动后首次执行任务生成...");
                int count = followTaskService.generateTasks();
                logger.info("启动后首次任务生成完成，共 {} 条", count);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }).start();
    }

    @Scheduled(cron = "0 0 2 * * ?")
    public void scheduledGenerate() {
        logger.info("定时任务生成开始...");
        try {
            int count = followTaskService.generateTasks();
            logger.info("定时任务生成完成，共 {} 条", count);
        } catch (Exception e) {
            logger.error("定时任务生成失败", e);
        }
    }
}
