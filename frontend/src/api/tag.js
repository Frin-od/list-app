/**
 * tag.js — 标签（Tag）相关的 API 接口
 * =====================================
 *
 * 标签是用来给客户分类的标记，比如"VIP客户"、"高净值"、"价格敏感"等。
 * 这个文件封装了所有标签相关的后端请求。
 *
 * 每个函数都返回一个 Promise 对象。
 * Promise 是 JavaScript 处理异步操作的方式 —
 * 你可以把它理解成"未来会返回的结果"。
 * 用 await 可以等待 Promise 完成并拿到结果：
 *   const tags = await getTagList()
 *
 * HTTP 方法说明：
 *   GET     = 获取数据（读）
 *   POST    = 创建数据（增）
 *   PUT     = 更新数据（改）
 *   DELETE  = 删除数据（删）
 */

// 引入共享的 request 实例（相当于"快递员"）
// './request' 表示和当前文件在同一个文件夹下的 request.js
import request from './request'

/**
 * 获取所有标签的列表
 *
 * HTTP 请求：GET /api/v1/tag/list
 * 后端会返回当前用户可见的所有标签：
 *   - 公共标签（所有人都能看到）
 *   - 自己创建的私有标签（只有自己能看）
 *
 * @returns {Promise<Array>} 标签对象数组，每个标签包含 id, name, color 等字段
 */
export const getTagList = () => {
  // request.get() 发送 GET 请求
  // 不需要传参数，因为不需要指定哪个标签
  return request.get('/tag/list')
}

/**
 * 获取某个客户身上已有的标签
 *
 * HTTP 请求：GET /api/v1/tag/customer/123
 * URL 中的 123 是客户的 ID
 *
 * @param {number} customerId - 客户的 ID
 * @returns {Promise<Array>} 该客户已有的标签列表
 */
export const getTagsByCustomer = (customerId) => {
  // 反引号 ` ` 是模板字符串，${customerId} 会被替换成实际的客户 ID
  // 例如 customerId = 5 → 请求路径为 /tag/customer/5
  return request.get(`/tag/customer/${customerId}`)
}

/**
 * 创建一个新标签
 *
 * HTTP 请求：POST /api/v1/tag
 * 请求体中携带标签信息（名称、颜色、描述等）
 * 后端会自动把当前用户设为标签的拥有者（私有标签）
 *
 * @param {Object} data - 标签数据对象，例如 { name: "夜猫子", color: "#FF5500", description: "深夜活跃" }
 * @returns {Promise<void>} 创建成功没有返回值
 */
export const createTag = (data) => {
  // request.post(url, body) 发送 POST 请求
  // 第二个参数 data 会被自动转为 JSON 格式放在请求体中
  return request.post('/tag', data)
}

/**
 * 更新一个已有标签的信息
 *
 * HTTP 请求：PUT /api/v1/tag/5
 * 请求体中携带要修改的字段
 *
 * @param {number} id - 要修改的标签 ID
 * @param {Object} data - 要更新的字段，例如 { name: "新名称", color: "#0000FF" }
 * @returns {Promise<void>}
 */
export const updateTag = (id, data) => {
  // request.put() 发送 PUT 请求，用于更新资源
  return request.put(`/tag/${id}`, data)
}

/**
 * 删除一个标签
 *
 * HTTP 请求：DELETE /api/v1/tag/5
 * 后端会校验权限：
 *   - 公共标签（ownerId 为空）：只有管理员能删
 *   - 私有标签（ownerId 不为空）：只有创建者本人能删
 *
 * @param {number} id - 要删除的标签 ID
 * @returns {Promise<void>}
 */
export const deleteTag = (id) => {
  // request.delete() 发送 DELETE 请求
  return request.delete(`/tag/${id}`)
}
