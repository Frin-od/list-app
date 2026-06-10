package com.example.crm.service.impl;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.crm.config.CacheConfig;
import com.example.crm.dao.ChatRecordMapper;
import com.example.crm.dao.SopStepTemplateMapper;
import com.example.crm.dao.TagMapper;
import com.example.crm.entity.ChatRecord;
import com.example.crm.entity.Customer;
import com.example.crm.entity.SopStepTemplate;
import com.example.crm.entity.Tag;
import com.example.crm.exception.BusinessException;
import com.example.crm.service.AIService;
import com.example.crm.service.IntimacyCalculatorService;
import com.example.crm.service.SopService;
import com.example.crm.vo.SopStepVO;
import com.example.crm.vo.SopSuggestionVO;

/**
 * SOP 客户运营建议服务实现
 * <p>
 * 核心思想：阶段判定纯本地计算（无 AI 消耗），AI 仅作为高价值客户的二次复核。
 * 步骤模板从数据库加载，使用 Spring Cache (Caffeine) 提高性能。
 * </p>
 */
@Service
public class SopServiceImpl implements SopService {

    private static final Logger log = LoggerFactory.getLogger(SopServiceImpl.class);

    /** 关键词：用于检测客户是否表达明确需求（v1 简化版） */
    private static final List<String> NEED_KEYWORDS = Arrays.asList("想", "要", "买", "需要", "准备", "打算", "考虑");

    /** 关键词：用于检测是否表达感谢 */
    private static final List<String> THANK_KEYWORDS = Arrays.asList("谢谢", "感谢", "辛苦", "thank");

    /** 触发 AI 复核的最小亲密分 */
    private static final int AI_MIN_INTIMACY = 70;

    /** 触发 AI 复核的最小成交概率 */
    private static final int AI_MIN_CLOSING = 80;

    /** AI 距离上次分析最少间隔（天） */
    private static final int AI_MIN_DAYS_SINCE_LAST = 7;

    /** AI prompt 聊天记录总长度上限（字） */
    private static final int AI_MAX_CHARS = 1500;

    private final IntimacyCalculatorService intimacyCalculatorService;
    private final ChatRecordMapper chatRecordMapper;
    private final AIService aiService;
    private final TagMapper tagMapper;
    private final SopStepTemplateMapper sopStepTemplateMapper;

    public SopServiceImpl(IntimacyCalculatorService intimacyCalculatorService,
                          ChatRecordMapper chatRecordMapper,
                          AIService aiService,
                          TagMapper tagMapper,
                          SopStepTemplateMapper sopStepTemplateMapper) {
        this.intimacyCalculatorService = intimacyCalculatorService;
        this.chatRecordMapper = chatRecordMapper;
        this.aiService = aiService;
        this.tagMapper = tagMapper;
        this.sopStepTemplateMapper = sopStepTemplateMapper;
    }

    @Override
    public SopSuggestionVO generateSop(Customer customer) {
        return generateSop(customer, true);
    }

    @Override
    public SopSuggestionVO generateSop(Customer customer, boolean includeAi) {
        if (customer == null) {
            throw new BusinessException(400, "客户不能为空");
        }

        LocalDateTime now = LocalDateTime.now();

        // 1. 加载最近 30 天聊天记录
        List<ChatRecord> recent30 = loadRecentChats(customer.getId(), now, 30);

        // 2. 计算关键指标
        Map<String, Object> metrics = computeMetrics(customer, recent30, now);

        // 3. 计算当前亲密分（若已有则复用，避免重复计算）
        Integer intimacyScore = customer.getIntimacyScore();
        if (intimacyScore == null) {
            intimacyScore = intimacyCalculatorService.calculateScore(customer.getId());
            customer.setIntimacyScore(intimacyScore);
        }
        metrics.put("intimacyScore", intimacyScore);

        // 4. 阶段判定（标签优先，其次行为）
        StageDecision decision = assessStage(customer, recent30, intimacyScore, now);
        metrics.putAll(decision.extraMetrics);

        // 5. 步骤模板（从数据库加载，使用 Spring Cache）
        List<SopStepVO> steps = buildSteps(decision.stage);

        // 6. AI 复核（受控触发；includeAi=false 时跳过整个流程）
        AiResult aiResult = includeAi
                ? maybeCallAi(customer, recent30, decision.stage, now)
                : new AiResult(false, null);
        metrics.put("aiTriggered", aiResult.called);

        // 7. 组装返回
        SopSuggestionVO vo = new SopSuggestionVO();
        vo.setCustomerId(customer.getId());
        vo.setStage(decision.stage);
        vo.setStageLabel(decision.label);
        vo.setStageDescription(decision.description);
        vo.setIntimacyScore(intimacyScore);
        vo.setMetrics(metrics);
        vo.setSteps(steps);
        vo.setAiSummary(aiResult.summary);
        vo.setAiCalled(aiResult.called);

        return vo;
    }

    @Override
    public SopStepVO findStepTemplate(String stage, String stepTitle) {
        if (stage == null || stepTitle == null) return null;
        // 使用单条查询，避免加载整个列表
        SopStepTemplate tpl = sopStepTemplateMapper.selectByStageAndTitle(stage, stepTitle);
        if (tpl == null) return null;
        return toSopStepVO(tpl);
    }

    // ========== 阶段判定（标签优先 + 行为判定） ==========

    private StageDecision assessStage(Customer customer, List<ChatRecord> recent30,
                                     int intimacyScore, LocalDateTime now) {
        // === 标签优先判定（最高优先级） ===
        StageDecision tagDecision = assessStageByTag(customer);
        if (tagDecision != null) {
            log.debug("客户 {} 标签匹配阶段: {}", customer.getId(), tagDecision.stage);
            return tagDecision;
        }
        // === END 标签优先判定 ===

        // === 行为判定 ===
        Long daysSinceLastContact = daysBetween(customer.getLastContactTime(), now);
        Long daysSinceLastDeal = daysBetween(customer.getLastDealTime(), now);
        int rebuy = customer.getRebuyCount() != null ? customer.getRebuyCount() : 0;
        BigDecimal dealAmount = customer.getDealAmount() != null ? customer.getDealAmount() : BigDecimal.ZERO;
        int closingProb = customer.getClosingProbability() != null ? customer.getClosingProbability() : 0;
        long daysSinceCreate = customer.getCreateTime() != null
                ? Math.max(0, Duration.between(customer.getCreateTime(), now).toDays())
                : 999;

        Map<String, Object> extra = new HashMap<>();
        extra.put("daysSinceCreate", daysSinceCreate);
        extra.put("daysSinceLastContact", daysSinceLastContact);
        extra.put("daysSinceLastDeal", daysSinceLastDeal);
        extra.put("rebuyCount", rebuy);
        extra.put("dealAmount", dealAmount);
        extra.put("closingProbability", closingProb);

        // VIP 优先级最高：成交概率 ≥ 90
        if (closingProb >= 90) {
            return new StageDecision(STAGE_VIP, "VIP 客户", "极高意向，1v1 跟进", extra);
        }
        // 沉睡：90 天无联系
        if (customer.getLastContactTime() != null && daysSinceLastContact != null && daysSinceLastContact > 90) {
            return new StageDecision(STAGE_DORMANT, "沉睡客户", "90 天无互动，需激活", extra);
        }
        // 老客：亲密分高 + 多次复购 + 高额成交
        if (intimacyScore >= AI_MIN_INTIMACY && rebuy >= 3 && dealAmount.compareTo(new BigDecimal("1000")) >= 0) {
            return new StageDecision(STAGE_LOYAL_CUSTOMER, "老客户", "稳定高价值，长期维护", extra);
        }
        // 熟络：亲密分中等 + 近期互动频繁
        if (intimacyScore >= 30 && recent30.size() >= 3) {
            return new StageDecision(STAGE_ENGAGED, "熟络客户", "频繁互动，可推进成交", extra);
        }
        // 新客：刚创建 + 几乎无互动
        if (daysSinceCreate <= 7 && customer.getLastContactTime() == null) {
            return new StageDecision(STAGE_NEW_CUSTOMER, "新客户", "刚加入，需快速建立信任", extra);
        }
        // 默认潜在客户
        return new StageDecision(STAGE_PROSPECT, "潜在客户", "基础接触中，需求未明", extra);
    }

    /**
     * 根据客户标签判定阶段（标签具有最高优先级）
     * <p>
     * 使用优先级遍历策略：VIP 第一轮独立遍历必然最先匹配，
     * 其余按优先级串行 fallback，避免标签顺序导致的误匹配。
     * </p>
     *
     * @param customer 客户实体
     * @return 阶段判定结果，如果无匹配标签则返回 null
     */
    private StageDecision assessStageByTag(Customer customer) {
        try {
            List<Tag> tags = tagMapper.selectByCustomerId(customer.getId());
            if (tags == null || tags.isEmpty()) {
                return null;
            }

            // 第一轮：VIP 独立遍历（最高优先级）
            for (Tag tag : tags) {
                String name = tag.getName();
                if (name == null || name.isBlank()) continue;
                if (containsAny(name, "VIP")) {
                    return new StageDecision(STAGE_VIP, "VIP 客户", "极高意向，1v1 跟进", new HashMap<>());
                }
            }

            // 第二轮：老客
            for (Tag tag : tags) {
                String name = tag.getName();
                if (name == null || name.isBlank()) continue;
                String upper = name.toUpperCase();
                if (containsAny(name, "老客", "忠实") || upper.equals("LOYAL") || upper.equals("LOYAL_CUSTOMER")) {
                    return new StageDecision(STAGE_LOYAL_CUSTOMER, "老客户", "稳定高价值，长期维护", new HashMap<>());
                }
            }

            // 第三轮：沉睡
            for (Tag tag : tags) {
                String name = tag.getName();
                if (name == null || name.isBlank()) continue;
                String upper = name.toUpperCase();
                if (containsAny(name, "沉睡", "休眠") || upper.equals("DORMANT")) {
                    return new StageDecision(STAGE_DORMANT, "沉睡客户", "90 天无互动，需激活", new HashMap<>());
                }
            }

            // 第四轮：熟络
            for (Tag tag : tags) {
                String name = tag.getName();
                if (name == null || name.isBlank()) continue;
                String upper = name.toUpperCase();
                if (containsAny(name, "熟络", "活跃") || upper.equals("ENGAGED")) {
                    return new StageDecision(STAGE_ENGAGED, "熟络客户", "频繁互动，可推进成交", new HashMap<>());
                }
            }

            // 第五轮：新客
            for (Tag tag : tags) {
                String name = tag.getName();
                if (name == null || name.isBlank()) continue;
                String upper = name.toUpperCase();
                if (containsAny(name, "新客") || upper.equals("NEW_CUSTOMER") || upper.equals("NEW")) {
                    return new StageDecision(STAGE_NEW_CUSTOMER, "新客户", "刚加入，需快速建立信任", new HashMap<>());
                }
            }

            // 第六轮：潜在
            for (Tag tag : tags) {
                String name = tag.getName();
                if (name == null || name.isBlank()) continue;
                String upper = name.toUpperCase();
                if (containsAny(name, "潜在") || upper.equals("PROSPECT")) {
                    return new StageDecision(STAGE_PROSPECT, "潜在客户", "基础接触中，需求未明", new HashMap<>());
                }
            }
        } catch (Exception e) {
            log.warn("客户 {} 标签查询失败，降级到行为判定: {}", customer.getId(), e.getMessage());
        }
        return null;
    }

    /**
     * 检查字符串是否包含任意一个关键词
     */
    private static boolean containsAny(String s, String... keywords) {
        for (String k : keywords) {
            if (s.contains(k)) return true;
        }
        return false;
    }

    // ========== 关键指标 ==========

    private Map<String, Object> computeMetrics(Customer customer, List<ChatRecord> recent30, LocalDateTime now) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("customerId", customer.getId());
        m.put("customerName", customer.getName());
        m.put("recentMessageCount30d", recent30.size());

        // 需求关键词检测
        boolean hasExplicitNeed = recent30.stream()
                .filter(r -> r.getContent() != null)
                .anyMatch(r -> {
                    String c = r.getContent();
                    for (String kw : NEED_KEYWORDS) {
                        if (c.contains(kw)) return true;
                    }
                    return false;
                });
        m.put("hasExplicitNeed", hasExplicitNeed);

        // 感谢关键词检测
        boolean hasThanked = recent30.stream()
                .filter(r -> r.getContent() != null)
                .anyMatch(r -> {
                    String c = r.getContent();
                    for (String kw : THANK_KEYWORDS) {
                        if (c.contains(kw)) return true;
                    }
                    return false;
                });
        m.put("hasThanked", hasThanked);

        return m;
    }

    // ========== 步骤模板（从数据库加载 + Spring Cache） ==========

    /**
     * 从数据库加载步骤模板，并使用 Spring Cache (Caffeine) 缓存
     *
     * @param stage 阶段代码
     * @return 步骤模板列表
     */
    @Cacheable(value = CacheConfig.CACHE_SOP_STEP_TEMPLATE, key = "#stage", unless = "#result == null || #result.isEmpty()")
    public List<SopStepVO> loadStepTemplates(String stage) {
        if (stage == null) {
            return Collections.emptyList();
        }
        log.debug("步骤模板缓存未命中，从数据库加载: stage={}", stage);
        List<SopStepTemplate> templates = sopStepTemplateMapper.selectByStageOrderAsc(stage);
        if (templates == null || templates.isEmpty()) {
            log.warn("数据库中未找到阶段 {} 的步骤模板", stage);
            return Collections.emptyList();
        }
        List<SopStepVO> steps = new ArrayList<>(templates.size());
        for (SopStepTemplate t : templates) {
            steps.add(toSopStepVO(t));
        }
        log.info("已加载阶段 {} 的 {} 个步骤模板到缓存", stage, steps.size());
        return steps;
    }

    /**
     * 清空 SOP 步骤模板缓存
     * <p>
     * 供后续管理接口调用，当管理员修改模板后清除缓存使其生效。
     * </p>
     */
    @CacheEvict(value = CacheConfig.CACHE_SOP_STEP_TEMPLATE, allEntries = true)
    public void evictStepTemplateCache() {
        log.info("已清空 SOP 步骤模板缓存");
    }

    /**
     * 构建步骤列表（供 generateSop 使用）
     */
    private List<SopStepVO> buildSteps(String stage) {
        List<SopStepVO> templates = loadStepTemplates(stage);
        if (templates == null || templates.isEmpty()) {
            return Collections.emptyList();
        }
        // 返回副本，避免缓存被外部修改
        return new ArrayList<>(templates);
    }

    /**
     * 将 SopStepTemplate 实体转换为 SopStepVO
     */
    private SopStepVO toSopStepVO(SopStepTemplate t) {
        SopStepVO vo = new SopStepVO();
        vo.setOrder(t.getStepOrder() != null ? t.getStepOrder() : 0);
        vo.setTitle(t.getTitle());
        vo.setDescription(t.getDescription());
        vo.setActionType(t.getActionType());
        vo.setActionTypeLabel(t.getActionTypeLabel());
        vo.setPriority(t.getPriority());
        vo.setPriorityLabel(t.getPriorityLabel());
        vo.setDueDays(t.getDueDays());
        return vo;
    }

    // ========== AI 复核 ==========

    private AiResult maybeCallAi(Customer customer, List<ChatRecord> recent30, String stage, LocalDateTime now) {
        // 仅对高价值客户（亲密分高 或 成交概率高）触发
        Integer intimacyScore = customer.getIntimacyScore() == null ? 0 : customer.getIntimacyScore();
        Integer closingProb = customer.getClosingProbability() == null ? 0 : customer.getClosingProbability();
        boolean highValue = STAGE_LOYAL_CUSTOMER.equals(stage)
                || STAGE_VIP.equals(stage)
                || intimacyScore >= AI_MIN_INTIMACY
                || closingProb >= AI_MIN_CLOSING;
        if (!highValue) {
            return new AiResult(false, null);
        }

        // 冷却：距上次分析 < 7 天则跳过
        if (customer.getLastAiAnalysisTime() != null) {
            long daysSince = Duration.between(customer.getLastAiAnalysisTime(), now).toDays();
            if (daysSince < AI_MIN_DAYS_SINCE_LAST) {
                return new AiResult(false, null);
            }
        }

        // 聊天记录总长度上限
        String chatText = joinChats(recent30, AI_MAX_CHARS);
        if (chatText == null || chatText.isEmpty()) {
            return new AiResult(false, null);
        }

        String prompt = String.format(
                "你是一名资深销售教练。基于以下客户信息与近 30 天聊天记录片段，" +
                "用 1 句话总结客户当前购买意向与情绪，再给出 2-3 条具体的下一步行动建议。\n\n" +
                "【客户信息】\n" +
                "- 姓名：%s\n" +
                "- 当前阶段：%s\n" +
                "- 亲密分：%d / 100\n" +
                "- 最近联系：%s\n" +
                "- 最近成交：%s\n" +
                "- 累计成交：%s 元\n" +
                "- 复购次数：%d\n\n" +
                "【聊天记录】\n%s\n\n" +
                "【输出要求】严格按以下 JSON 格式：\n" +
                "{\"summary\": \"一句意向与情绪总结\", \"nextActions\": [\"行动1\", \"行动2\", \"行动3\"]}",
                customer.getName() == null ? "未知" : customer.getName(),
                stage,
                intimacyScore,
                customer.getLastContactTime() == null ? "无" : customer.getLastContactTime().toString(),
                customer.getLastDealTime() == null ? "无" : customer.getLastDealTime().toString(),
                customer.getDealAmount() == null ? "0" : customer.getDealAmount().toPlainString(),
                customer.getRebuyCount() == null ? 0 : customer.getRebuyCount(),
                chatText
        );

        try {
            String raw = aiService.generateContent(prompt);
            log.info("SOP AI 复核完成: customerId={}, summaryLen={}", customer.getId(), raw == null ? 0 : raw.length());
            return new AiResult(true, raw);
        } catch (Exception e) {
            log.warn("SOP AI 复核失败: customerId={}, err={}", customer.getId(), e.getMessage());
            return new AiResult(false, null);
        }
    }

    // ========== 工具方法 ==========

    private List<ChatRecord> loadRecentChats(Long customerId, LocalDateTime now, int days) {
        LocalDateTime start = now.minusDays(days);
        LambdaQueryWrapper<ChatRecord> q = new LambdaQueryWrapper<>();
        q.eq(ChatRecord::getCustomerId, customerId)
                .eq(ChatRecord::getDeleted, 0)
                .ge(ChatRecord::getCreateTime, start)
                .orderByDesc(ChatRecord::getCreateTime);
        return chatRecordMapper.selectList(q);
    }

    private String joinChats(List<ChatRecord> records, int maxChars) {
        if (records == null || records.isEmpty()) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        for (ChatRecord r : records) {
            if (r.getContent() != null) {
                sb.append(r.getContent()).append("\n");
                if (sb.length() >= maxChars) {
                    return sb.substring(0, maxChars);
                }
            }
        }
        return sb.toString();
    }

    private Long daysBetween(LocalDateTime from, LocalDateTime to) {
        if (from == null) {
            return null;
        }
        return Math.max(0, Duration.between(from, to).toDays());
    }

    // ========== 内部值对象 ==========

    private record StageDecision(String stage, String label, String description, Map<String, Object> extraMetrics) {}

    private record AiResult(boolean called, String summary) {}
}
