package com.example.crm.service;

import com.example.crm.entity.Customer;
import com.example.crm.vo.SopStepVO;
import com.example.crm.vo.SopSuggestionVO;

/**
 * SOP 客户运营建议服务
 * <p>
 * 阶段判定采用本地启发式（无 AI 调用），AI 复核仅在满足"高价值 + 距上次分析≥7天 + 聊天≤1500字"三个条件时触发。
 * </p>
 */
public interface SopService {

    /**
     * 阶段代码常量
     */
    String STAGE_NEW_CUSTOMER = "NEW_CUSTOMER";
    String STAGE_ENGAGED = "ENGAGED";
    String STAGE_LOYAL_CUSTOMER = "LOYAL_CUSTOMER";
    String STAGE_DORMANT = "DORMANT";
    String STAGE_PROSPECT = "PROSPECT";
    String STAGE_VIP = "VIP";

    /**
     * 为指定客户生成 SOP 运营建议
     *
     * @param customer 客户实体（必填）
     * @return 包含阶段、指标、5 步动作清单、AI 摘要的 VO
     */
    SopSuggestionVO generateSop(Customer customer);

    /**
     * 同上，但显式控制是否触发 AI 复核
     *
     * @param customer  客户实体（必填）
     * @param includeAi true = 满足条件时调用 AI 复核（与原行为一致）；false = 纯本地计算，禁用 AI
     */
    SopSuggestionVO generateSop(Customer customer, boolean includeAi);

    /**
     * 查 SOP 步骤模板：按 (stage, stepTitle) 找到 SopStepVO（包含 actionType, description, priority）
     * 返回 null 表示找不到
     */
    SopStepVO findStepTemplate(String stage, String stepTitle);
}
