/**
 * sop.js — SOP（标准操作流程）相关的 API 接口
 * ==============================================
 *
 * SOP 功能说明：
 *   SOP（Standard Operating Procedure）= 标准操作流程
 *   系统基于客户的熟络度（亲密分 / 成交概率 / 聊天互动）自动判定阶段
 *   （新客/熟络/老客/沉睡/潜在/VIP），并按阶段给出 5 步标准动作清单。
 *
 * 阶段判定为本地计算（不消耗 token），AI 复核仅对高价值客户触发。
 */

import request from './request'

/**
 * 获取指定客户的 SOP 运营建议
 *
 * HTTP 请求：GET /api/v1/sop/customer/{customerId}
 *
 * @param {number} customerId - 客户 ID
 * @returns {Promise<Object>} SOP 建议（阶段、阶段标签、阶段说明、亲密分、
 *                            关键指标、5 步动作清单、AI 摘要）
 */
export const getCustomerSop = (customerId) => {
  return request.get(`/sop/customer/${customerId}`)
}

/**
 * [旧] 为客户执行"发放优惠券"的 SOP 动作
 *
 * HTTP 请求：POST /api/v1/customer/sop/coupon?customerId=123
 *
 * @deprecated 保留导出，后端接口仍可用。前端 UI 已下线（2026-06-03）
 */
export const executeSopCoupon = (customerId) => {
  return request.post('/customer/sop/coupon', null, { params: { customerId } })
}
