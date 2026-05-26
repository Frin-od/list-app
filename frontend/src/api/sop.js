/**
 * sop.js — SOP（标准操作流程）相关的 API 接口
 * ==============================================
 *
 * SOP 功能说明：
 *   SOP（Standard Operating Procedure）= 标准操作流程
 *   系统预设一些营销动作模板（如"发送优惠券"、"发送激活邮件"），
 *   客服人员可以直接执行这些标准化操作，提高效率。
 */

// 引入共享的 request 实例
import request from './request'

/**
 * 为客户执行"发放优惠券"的 SOP 动作
 *
 * HTTP 请求：POST /api/v1/customer/sop/coupon?customerId=123
 *
 * @param {number} customerId - 客户 ID
 * @returns {Promise<Object>} 执行结果（是否成功、优惠券信息等）
 */
export const executeSopCoupon = (customerId) => {
  // POST 请求，customerId 放在 URL 查询参数中
  return request.post('/customer/sop/coupon', null, { params: { customerId } })
}
