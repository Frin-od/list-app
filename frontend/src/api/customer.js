/**
 * customer.js — 客户（Customer）相关的 API 接口
 * ===============================================
 *
 * 客户是 CRM 系统的核心对象。
 * 这个文件封装了所有客户管理相关的后端请求：
 *   获取列表、搜索、打标签、CRUD 操作
 *
 * 关于 Mock 模式：
 *   Mock 模式用于演示/测试。开启后，AI 打标功能不会真正调用 AI API，
 *   而是返回预设的模拟数据。toggleAiMock() 可以在前端动态切换。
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
//  Mock 模式配置
// ============================================================

/**
 * 获取 AI Mock 模式的当前开关状态
 *
 * @returns {Promise<Object>} { mockEnabled: true/false, provider: "...", model: "..." }
 */
export const getAiMockStatus = () => {
  return request.get('/mock/ai-status')
}

/**
 * 切换 AI Mock 模式的开关
 *
 * @param {boolean} enabled - true = 开模拟，false = 关模拟（使用真实 AI API）
 * @returns {Promise<Object>} 包含切换后的状态信息
 */
export const toggleAiMock = (enabled) => {
  // POST 请求，第二个参数 null 表示没有请求体
  // { params: { enabled } } 把参数放在 URL 查询字符串中
  //   → POST /api/v1/mock/ai-toggle?enabled=true
  return request.post('/mock/ai-toggle', null, { params: { enabled } })
}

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
