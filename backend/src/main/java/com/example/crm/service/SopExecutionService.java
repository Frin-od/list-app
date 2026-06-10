package com.example.crm.service;

import java.util.List;
import java.util.Map;

import com.example.crm.entity.SopExecution;

public interface SopExecutionService {

    /**
     * 老接口：模拟优惠券分发（保留兼容，调用方为 CustomerController.executeSopCoupon）
     */
    Map<String, Object> executeCouponDispatch(Long customerId, Long operatorId);

    /**
     * 新流程：执行 SOP 节点的"发送消息"
     * <p>
     * 流程：调 WeCom mock add_msg_template → 写 sop_execution → 标 FollowTask DONE
     * </p>
     *
     * @param taskId         FollowTask.id
     * @param messageContent 用户编辑后的最终话术（已含占位符替换）
     * @param operatorId     操作人 userId
     * @return SopExecution 记录
     */
    SopExecution executeSopStep(Long taskId, String messageContent, Long operatorId);

    /**
     * 核验一条 SOP 执行：检索该客户在 executed_at 之后的 ChatRecord，
     * 看是否能找到一条 content 包含 messageContent 前 20 字关键字的消息。
     */
    SopExecution verifyExecution(Long executionId);

    /**
     * 拿到某 follow_task 关联的所有 execution（按时间倒序）
     */
    List<SopExecution> listByFollowTaskId(Long followTaskId);

    /**
     * 标记非 MESSAGE 类型的 SOP 节点为已完成（不调 WeCom）
     * 用于 CALL/MEETING/MILESTONE 类步骤：销售只需确认"我做了"+ 备注
     */
    SopExecution markActionDone(Long taskId, String actionType, String note, Long operatorId);
}
