package com.example.crm.service.impl;

import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.crm.dao.SopMessageTemplateMapper;
import com.example.crm.entity.Customer;
import com.example.crm.entity.SopMessageTemplate;
import com.example.crm.service.SopMessageTemplateService;

@Service
public class SopMessageTemplateServiceImpl
        extends ServiceImpl<SopMessageTemplateMapper, SopMessageTemplate>
        implements SopMessageTemplateService {

    @Override
    public SopMessageTemplate getTemplate(String stage, String stepTitle) {
        if (stage == null || stepTitle == null) return null;
        return baseMapper.selectByStageAndTitle(stage, stepTitle);
    }

    @Override
    public String fillPlaceholders(String template, Customer customer, String stageLabel) {
        if (template == null) return "";
        if (customer == null) {
            return template.replace("{name}", "客户").replace("{stageLabel}", stageLabel == null ? "" : stageLabel);
        }
        String name = customer.getName() == null || customer.getName().isEmpty() ? "客户" : customer.getName();
        return template
                .replace("{name}", name)
                .replace("{stageLabel}", stageLabel == null ? "" : stageLabel);
    }
}
