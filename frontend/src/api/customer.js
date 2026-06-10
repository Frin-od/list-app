/**
 * customer.js — 客户（Customer）相关的 API 接口
 * ===============================================
 *
 * 客户是 CRM 系统的核心对象。
 * 这个文件封装了所有客户管理相关的后端请求：
 *   获取列表、搜索、打标签、CRUD 操作
 *
 * 参数传递方式说明：
 *   GET 请求的参数通过 { params: { key: value } } 放在 URL 后面
 *     → 最终变成 /api/v1/customer/search?keyword=张三
 *   POST/PUT 请求的参数直接放在请求体（body）中
 *     → 后端通过 @RequestBody 接收
 */

// 引入共享的 request 实例
import request from './request'

// ============================================================
//  客户管理
// ============================================================

/**
 * 获取所有客户的列表
 *
 * @returns {Promise<Array>} 客户对象数组
 */
export const getCustomerList = () => {
  return request.get('/customer/customers')
}

/**
 * 按关键词搜索客户
 *
 * @param {string} keyword - 搜索关键词（匹配姓名、邮箱、手机号、微信号）
 * @returns {Promise<Array>} 匹配的客户列表
 */
export const searchCustomers = (keyword) => {
  return request.get('/customer/search', { params: { keyword } })
}

/**
 * 给一个客户打标签（会替换该客户的全部标签）
 *
 * @param {number} customerId - 客户 ID
 * @param {number[]} tagIds - 标签 ID 数组，例如 [1, 5, 9]
 * @returns {Promise<void>}
 */
export const tagCustomer = (customerId, tagIds) => {
  // { customerId, tagIds } 是对象属性简写
  // 等同于 { customerId: customerId, tagIds: tagIds }
  return request.post('/customer/tag', { customerId, tagIds })
}

/**
 * 给多个客户批量打标签
 *
 * @param {Object} data - { customerIds: [1,2,3], tagIds: [5,6] }
 * @returns {Promise<void>}
 */
export const batchTagCustomers = (data) => {
  return request.post('/customer/batch-tag', data)
}

/**
 * 获取某个客户身上已有的所有标签 ID
 *
 * @param {number} customerId - 客户 ID
 * @returns {Promise<number[]>} 标签 ID 数组，例如 [1, 5, 9]
 */
export const getCustomerTags = (customerId) => {
  return request.get(`/customer/tags/${customerId}`)
}

/**
 * 创建新客户
 *
 * @param {Object} customer - 客户对象，包含 name, phone, email 等字段
 * @returns {Promise<void>}
 */
export const addCustomer = (customer) => {
  return request.post('/customer', customer)
}

/**
 * 更新客户信息
 *
 * @param {Object} customer - 客户对象（必须包含 id）
 * @returns {Promise<void>}
 */
export const updateCustomer = (customer) => {
  return request.put('/customer', customer)
}

/**
 * 删除客户
 *
 * @param {number} id - 客户 ID
 * @returns {Promise<void>}
 */
export const deleteCustomer = (id) => {
  return request.delete(`/customer/${id}`)
}

/**
 * 根据 ID 获取单个客户的详细信息
 *
 * @param {number} id - 客户 ID
 * @returns {Promise<Object>} 客户完整信息
 */
export const getCustomerById = (id) => {
  return request.get(`/customer/${id}`)
}

/**
 * 导入交易数据 Excel（匹配已有客户，更新成交金额/复购次数）
 *
 * @param {File} file - Excel 文件对象
 * @returns {Promise<Object>} { total, successCount, errorCount, errors[] }
 */
export const importTransaction = (file) => {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/customer/import-excel', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

/**
 * 获取客户的行为轨迹列表
 *
 * @param {number} customerId - 客户 ID
 * @returns {Promise<Array>} 行为轨迹记录数组
 */
export const getCustomerTracks = (customerId) => {
  return request.get(`/customer/${customerId}/tracks`)
}

/**
 * 模拟微信支付回调（仅开发环境）
 * <p>
 * 该接口会更新客户的累计成交金额、复购次数、最后成交时间，
 * 并触发 AI 洞察更新。由后端 mock-pay.enabled 配置开关控制。
 * </p>
 *
 * @param {Object} payload - 回调报文
 * @param {string} payload.openid - 客户微信 OpenID
 * @param {number} payload.totalFee - 支付金额（单位：分）
 * @param {string} payload.outTradeNo - 商户订单号
 * @returns {Promise<string>} 后端返回的 message
 */
export const mockPayCallback = (payload) => {
  return request.post('/mock-pay/notify', payload)
}
