package com.example.crm.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.crm.common.UserContext;
import com.example.crm.dao.CustomerMapper;
import com.example.crm.dao.UserMapper;
import com.example.crm.dto.MockPayNotifyDTO;
import com.example.crm.entity.Customer;
import com.example.crm.entity.User;
import com.example.crm.exception.BusinessException;
import com.example.crm.service.AIService;
import com.example.crm.service.CustomerTrackService;
import com.example.crm.service.MockPayService;

/**
 * 模拟微信支付回调 — 业务实现
 * <p>
 * 处理流程：
 * <ol>
 *   <li>根据 openid 查询 customer 表</li>
 *   <li>校验当前用户对该客户的归属权（非 admin 仅能操作自己的客户）</li>
 *   <li>金额单位转换：分 → 元（保留 2 位小数）</li>
 *   <li>累加 deal_amount / rebuy_count / last_deal_time，固定 closing_probability=85</li>
 *   <li>调用 AIService 生成 ai_insight_summary（带兜底文案）</li>
 *   <li>持久化并通过 CustomerTrackService 记录 MOCK_PAY 行为</li>
 * </ol>
 */
@Service
public class MockPayServiceImpl implements MockPayService {

    private static final Logger log = LoggerFactory.getLogger(MockPayServiceImpl.class);

    /** 模拟支付成功后的固定成交概率（高意向） */
    private static final int HIGH_CLOSING_PROBABILITY = 85;

    /** 模拟支付触发的 AI 分析层级（2 = 标准） */
    private static final int STANDARD_ANALYSIS_TIER = 2;

    private final CustomerMapper customerMapper;
    private final UserMapper userMapper;
    private final CustomerTrackService trackService;
    private final AIService aiService;

    public MockPayServiceImpl(CustomerMapper customerMapper, UserMapper userMapper,
                              CustomerTrackService trackService, AIService aiService) {
        this.customerMapper = customerMapper;
        this.userMapper = userMapper;
        this.trackService = trackService;
        this.aiService = aiService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> handlePayment(MockPayNotifyDTO dto) {
        if (dto == null || dto.getOpenid() == null || dto.getOpenid().isEmpty()) {
            throw new BusinessException(400, "openid 不能为空");
        }
        if (dto.getTotalFee() == null || dto.getTotalFee() <= 0) {
            throw new BusinessException(400, "totalFee 必须为正整数（单位：分）");
        }

        // 1) 查询客户（按 wechat_id 唯一匹配，逻辑删除过滤）
        Customer customer = customerMapper.selectOne(
                new LambdaQueryWrapper<Customer>()
                        .eq(Customer::getWechatId, dto.getOpenid())
                        .eq(Customer::getDeleted, 0)
                        .last("LIMIT 1")
        );
        if (customer == null) {
            throw new BusinessException(404, "客户未找到");
        }

        // 2) 归属权校验：非 admin 只能操作自己创建的客户
        Long currentUserId = resolveCurrentUserId();
        if (currentUserId == null) {
            throw new BusinessException(401, "未登录或用户不存在");
        }
        if (!UserContext.isAdmin() && !currentUserId.equals(customer.getCreateBy())) {
            throw new BusinessException(403, "无权修改此客户");
        }

        // 3) 金额转换：分 → 元，保留 2 位小数（四舍五入）
        BigDecimal payAmount = BigDecimal.valueOf(dto.getTotalFee())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        // 4) 累加金额 / 复购次数 / 时间
        BigDecimal originalAmount = customer.getDealAmount() != null
                ? customer.getDealAmount()
                : BigDecimal.ZERO;
        int originalRebuy = customer.getRebuyCount() != null ? customer.getRebuyCount() : 0;

        customer.setDealAmount(originalAmount.add(payAmount));
        customer.setRebuyCount(originalRebuy + 1);
        customer.setLastDealTime(LocalDateTime.now());
        customer.setUpdateTime(LocalDateTime.now());
        customer.setClosingProbability(HIGH_CLOSING_PROBABILITY);

        // 5) AI 洞察（带兜底文案）
        String insight = generateAiInsight(customer, payAmount, originalRebuy + 1);
        customer.setAiInsightSummary(insight);
        customer.setLastAiAnalysisTime(LocalDateTime.now());
        customer.setAnalysisTier(STANDARD_ANALYSIS_TIER);

        // 6) 持久化
        int updated = customerMapper.updateById(customer);
        if (updated == 0) {
            throw new BusinessException(500, "更新客户数据失败");
        }

        // 7) 行为轨迹记录
        String detail = String.format(
                "{\"outTradeNo\":\"%s\",\"payAmount\":%s,\"newDealAmount\":%s,\"newRebuyCount\":%d}",
                dto.getOutTradeNo() != null ? dto.getOutTradeNo() : "",
                payAmount.toPlainString(),
                customer.getDealAmount().toPlainString(),
                customer.getRebuyCount()
        );
        trackService.record(customer.getId(), "MOCK_PAY", detail, currentUserId);

        log.info("[MOCK] 支付处理完成: 客户={}, 累计金额={}元, 复购次数={}",
                customer.getName(), customer.getDealAmount(), customer.getRebuyCount());

        // 8) 返回结果摘要
        Map<String, Object> result = new HashMap<>();
        result.put("customerId", customer.getId());
        result.put("customerName", customer.getName());
        result.put("newDealAmount", customer.getDealAmount());
        result.put("newRebuyCount", customer.getRebuyCount());
        return result;
    }

    /**
     * 调用 AIService 生成销售洞察文案；若 AI 调用失败，使用固定兜底文案，
     * 保证主链路（金额累加、复购计数）不受 AI 异常影响。
     */
    private String generateAiInsight(Customer customer, BigDecimal payAmount, int newRebuyCount) {
        String prompt = String.format(
                "请根据以下客户支付信息，生成一条不超过 30 字的【销售跟进洞察】，语气专业简洁：\n" +
                "客户姓名：%s\n" +
                "本次支付：%s 元\n" +
                "累计成交：%s 元\n" +
                "复购次数：%d\n" +
                "请直接输出洞察内容，不要带任何前缀或解释。",
                customer.getName(),
                payAmount.toPlainString(),
                customer.getDealAmount() != null ? customer.getDealAmount().toPlainString() : "0.00",
                newRebuyCount
        );

        try {
            String content = aiService.generateContent(prompt);
            if (content != null && !content.isBlank()) {
                return content.trim();
            }
            log.warn("[MOCK] AI 返回内容为空，使用兜底文案");
        } catch (Exception e) {
            log.warn("[MOCK] AI 洞察生成失败，使用兜底文案: {}", e.getMessage());
        }

        return String.format(
                "客户刚刚完成一笔 %s 元的购买，购买力强，建议推荐高阶产品。",
                payAmount.toPlainString()
        );
    }

    /**
     * 从 SecurityContext 中的 username 反查 sys_user.id，
     * 与 CustomerServiceImpl#getCurrentUserId 保持一致。
     */
    private Long resolveCurrentUserId() {
        return UserContext.getCurrentUsername()
                .map(username -> {
                    User user = userMapper.selectByUsername(username);
                    return user != null ? user.getId() : null;
                })
                .orElse(null);
    }
}
