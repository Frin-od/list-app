/**
 * guardian.js — 客户关怀/守护相关的 API 接口
 * ============================================
 *
 * "守护"功能：系统监测客户的异常行为（如长时间未联系、情绪负面等），
 * 提醒客服人员及时跟进处理。
 */

// 引入共享的 request 实例
import request from './request'

/**
 * 检查某个客户是否需要客服人员介入处理
 *
 * HTTP 请求：GET /api/v1/customer/check-action?customerId=123
 *
 * @param {number} customerId - 客户 ID
 * @returns {Promise<Object>} 检查结果（是否需要行动、行动建议等）
 */
export const checkCustomerAction = (customerId) => {
  // GET 请求的参数通过 { params: { customerId } } 放在 URL 后面
  return request.get('/customer/check-action', { params: { customerId } })
}
