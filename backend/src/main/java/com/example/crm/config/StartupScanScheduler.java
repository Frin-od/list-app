package com.example.crm.config;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.example.crm.dao.CustomerMapper;
import com.example.crm.entity.Customer;
import com.example.crm.service.AiAnalysisService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;

/**
 * 启动时全量商机扫描 — 服务启动后自动在后台异步扫描所有客户
 */
@Component
public class StartupScanScheduler {

    private static final Logger log = LoggerFactory.getLogger(StartupScanScheduler.class);

    private final AiAnalysisService aiAnalysisService;
    private final CustomerMapper customerMapper;
    private final Executor taskExecutor;

    public StartupScanScheduler(AiAnalysisService aiAnalysisService,
                                CustomerMapper customerMapper,
                                @Qualifier("taskExecutor") Executor taskExecutor) {
        this.aiAnalysisService = aiAnalysisService;
        this.customerMapper = customerMapper;
        this.taskExecutor = taskExecutor;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        log.info("===== AI 商机雷达：启动时全量扫描已触发 =====");
        CompletableFuture.runAsync(this::scanAllCustomers, taskExecutor)
                .thenAccept(v -> log.info("===== AI 商机雷达：启动时全量扫描完成 ====="))
                .exceptionally(ex -> {
                    log.error("AI 商机雷达：启动时全量扫描异常", ex);
                    return null;
                });
    }

    private void scanAllCustomers() {
        List<Customer> customers = customerMapper.selectList(
                new QueryWrapper<Customer>().eq("deleted", 0)
        );

        int total = customers.size();
        int success = 0;
        int error = 0;
        int skipped = 0;

        log.info("AI 商机雷达：待扫描客户总数 = {}", total);

        for (int i = 0; i < customers.size(); i++) {
            Customer customer = customers.get(i);
            try {
                var result = aiAnalysisService.analyzeCustomer(customer.getId(), true);
                if (Boolean.TRUE.equals(result.get("skipped"))) {
                    skipped++;
                    log.debug("AI 商机雷达：跳过客户 (冷却中) [{}/{}] id={}, name={}",
                            i + 1, total, customer.getId(), customer.getName());
                } else {
                    success++;
                    log.info("AI 商机雷达：分析完成 [{}/{}] id={}, name={}, tier={}, prob={}",
                            i + 1, total, customer.getId(), customer.getName(),
                            result.get("analysisTier"), result.get("closingProbability"));
                }
            } catch (Exception e) {
                error++;
                log.error("AI 商机雷达：分析失败 [{}/{}] id={}, name={}, error={}",
                        i + 1, total, customer.getId(), customer.getName(), e.getMessage());
            }
        }

        log.info("AI 商机雷达：启动时扫描结束 — 总计={}, 成功={}, 跳过={}, 失败={}",
                total, success, skipped, error);
    }
}
