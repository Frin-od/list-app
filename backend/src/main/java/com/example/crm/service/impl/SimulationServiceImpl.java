package com.example.crm.service.impl;

import com.example.crm.dao.TagMapper;
import com.example.crm.entity.Customer;
import com.example.crm.entity.Tag;
import com.example.crm.service.CustomerService;
import com.example.crm.service.SimulationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class SimulationServiceImpl implements SimulationService {

    private static final Logger log = LoggerFactory.getLogger(SimulationServiceImpl.class);

    private final TagMapper tagMapper;
    private final CustomerService customerService;

    public SimulationServiceImpl(TagMapper tagMapper, CustomerService customerService) {
        this.tagMapper = tagMapper;
        this.customerService = customerService;
    }

    @Override
    public Map<String, Object> simulateSend(Long customerId, String message) {
        // 1. 获取客户信息
        Customer customer = customerService.getById(customerId);
        String customerName = (customer != null) ? customer.getName() : "未知客户";

        // 2. 获取客户标签
        List<Tag> tags = tagMapper.selectByCustomerId(customerId);
        Set<String> tagNames = tags.stream().map(Tag::getName).collect(Collectors.toSet());

        log.info("营销推演开始，客户: {}[ID={}], 标签: {}", customerName, customerId, tagNames);

        // 3. 基础默认值
        double openRate = 0.60;
        double replyRate = 0.30;

        // 4. 规则引擎
        // 规则1：话术包含"免费"
        if (message != null && message.contains("免费")) {
            openRate = Math.min(openRate + 0.15, 1.0);
            if (tagNames.contains("价格敏感")) {
                replyRate = 0.20; // 价格敏感客户对"免费"回复率较低（见多不怪）
            } else {
                replyRate = Math.min(replyRate + 0.10, 1.0);
            }
        }

        // 规则2：话术包含"限时"
        if (message != null && message.contains("限时")) {
            openRate = Math.min(openRate + 0.10, 1.0);
            replyRate = Math.min(replyRate + 0.15, 1.0);
        }

        // 规则3：话术包含"VIP"且客户带"高净值"标签
        if (message != null && message.contains("VIP") && tagNames.contains("高净值客户")) {
            openRate = Math.min(openRate + 0.20, 1.0);
            replyRate = Math.min(replyRate + 0.15, 1.0);
        }

        // 规则4：话术过长(>200字) → 打开率下降
        if (message != null && message.length() > 200) {
            openRate = Math.max(openRate - 0.10, 0.0);
        }

        // 5. 组装结果
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("openRate", Math.round(openRate * 100));
        result.put("replyRate", Math.round(replyRate * 100));
        result.put("customerName", customerName);
        result.put("customerTags", tagNames);
        result.put("simulated", true);

        log.info("营销推演完成，客户: {}，打开率: {}%，回复率: {}%",
                customerName, result.get("openRate"), result.get("replyRate"));

        return result;
    }
}
