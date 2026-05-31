package com.example.crm.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.example.crm.dao.CustomerMapper;
import com.example.crm.dao.CustomerTagMapper;
import com.example.crm.dao.TagMapper;
import com.example.crm.dto.ScriptGenerationDTO;
import com.example.crm.entity.Customer;
import com.example.crm.entity.CustomerTrack;
import com.example.crm.entity.Tag;

/**
 * AI 智能话术服务
 */
@Service
public class AiScriptService {

    private static final Logger log = LoggerFactory.getLogger(AiScriptService.class);

    private final AIService aiService;
    private final CustomerMapper customerMapper;
    private final CustomerTagMapper customerTagMapper;
    private final TagMapper tagMapper;
    private final CustomerTrackService trackService;

    public AiScriptService(AIService aiService, CustomerMapper customerMapper,
                           CustomerTagMapper customerTagMapper, TagMapper tagMapper,
                           CustomerTrackService trackService) {
        this.aiService = aiService;
        this.customerMapper = customerMapper;
        this.customerTagMapper = customerTagMapper;
        this.tagMapper = tagMapper;
        this.trackService = trackService;
    }

    /**
     * 生成智能话术
     */
    public Map<String, Object> generateScript(ScriptGenerationDTO dto) {
        Long customerId = dto.getCustomerId();
        String scenario = dto.getScenario();
        String style = dto.getStyle();

        // 查询客户信息
        Customer customer = customerMapper.selectById(customerId);
        if (customer == null) {
            throw new RuntimeException("客户不存在");
        }

        // 查询客户标签
        List<Long> tagIds = customerTagMapper.selectTagIdsByCustomerId(customerId);
        List<Tag> tags = tagIds.isEmpty() ? List.of() : tagMapper.selectBatchIds(tagIds);
        String tagNames = tags.isEmpty() ? "无" : String.join("、", tags.stream().map(Tag::getName).toArray(String[]::new));

        // 查询最近 3 条互动轨迹
        List<CustomerTrack> recentTracks = trackService.getByCustomerId(customerId);
        StringBuilder trackSummary = new StringBuilder();
        int count = 0;
        for (CustomerTrack track : recentTracks) {
            if (count >= 3) break;
            trackSummary.append("- ").append(track.getActionDetail()).append("\n");
            count++;
        }
        if (trackSummary.length() == 0) {
            trackSummary.append("暂无互动记录");
        }

        // 构建场景描述
        String scenarioDesc = getScenarioDescription(scenario);
        String styleDesc = getStyleDescription(style);

        // 构建 Prompt
        String prompt = String.format(
                "你是一名金牌销售顾问，请根据以下客户信息生成话术。\n\n" +
                "【客户信息】\n" +
                "- 姓名：%s\n" +
                "- 标签：%s\n" +
                "- 亲密度评分：%s\n" +
                "- 最近互动：\n%s\n" +
                "【生成要求】\n" +
                "- 场景：%s\n" +
                "- 风格：%s\n" +
                "- 生成 2 条话术，每条话术单独成段\n" +
                "- 话术要自然、有温度，避免过于生硬的销售感",
                customer.getName(),
                tagNames,
                customer.getIntimacyScore() != null ? customer.getIntimacyScore() + "分" : "未评分",
                trackSummary.toString(),
                scenarioDesc,
                styleDesc
        );

        log.info("生成话术: 客户={}, 场景={}, 风格={}", customerId, scenario, style);

        String content = aiService.generateContent(prompt);

        Map<String, Object> result = new HashMap<>();
        result.put("customerId", customerId);
        result.put("customerName", customer.getName());
        result.put("scenario", scenario);
        result.put("style", style);
        result.put("scripts", content);
        return result;
    }

    /**
     * 润色话术
     */
    public Map<String, Object> polishScript(String originalText, String targetStyle) {
        String styleDesc = getStyleDescription(targetStyle);

        String prompt = String.format(
                "请将以下销售话术改写为【%s】风格，保持原意但提升感染力：\n\n%s",
                styleDesc, originalText
        );

        log.info("润色话术: 目标风格={}, 原文长度={}", targetStyle, originalText.length());

        String content = aiService.generateContent(prompt);

        Map<String, Object> result = new HashMap<>();
        result.put("original", originalText);
        result.put("style", targetStyle);
        result.put("polished", content);
        return result;
    }

    private String getScenarioDescription(String scenario) {
        if (scenario == null) return "通用跟进";
        switch (scenario) {
            case "BREAK_ICE": return "破冰（首次接触，建立信任）";
            case "PROMOTE": return "促单（推动客户下单）";
            case "RETAIN": return "挽留（防止客户流失）";
            default: return "通用跟进";
        }
    }

    private String getStyleDescription(String style) {
        if (style == null || style.isEmpty()) return "自然得体";
        switch (style) {
            case "PROFESSIONAL": return "专业严谨";
            case "FRIENDLY": return "亲切温暖";
            case "HUMOROUS": return "幽默风趣";
            default: return "自然得体";
        }
    }
}
