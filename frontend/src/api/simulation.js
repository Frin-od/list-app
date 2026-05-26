/**
 * simulation.js — 营销推演相关的 API 接口
 * ==========================================
 *
 * "营销推演"功能说明：
 *   模拟向客户发送特定营销话术后的效果预测。
 *   帮助销售人员在真正联系客户之前，预估不同话术的响应效果。
 */

// 引入共享的 request 实例
import request from './request'

/**
 * 模拟向客户发送营销消息，获取效果预测
 *
 * HTTP 请求：POST /api/v1/simulate/send?customerId=123&message=您好...
 *
 * @param {number} customerId - 目标客户 ID
 * @param {string} message - 拟发送的营销话术内容
 * @returns {Promise<Object>} 模拟结果（预测响应率、情感分析等）
 */
export const simulateSend = (customerId, message) => {
  // POST 请求，参数放在 URL 查询字符串中，不需要请求体
  return request.post('/simulate/send', null, { params: { customerId, message } })
}
