package com.example.crm.service;

import java.util.Map;

public interface SopExecutionService {

    /**
     * 执行模拟的 SOP 优惠券分发流程。
     * 模拟三步操作：生成二维码 → 发送消息 → 更新标签
     * @param customerId 客户ID
     * @param operatorId 操作人ID
     * @return 包含步骤日志和结果的 Map
     */
    Map<String, Object> executeCouponDispatch(Long customerId, Long operatorId);
}
