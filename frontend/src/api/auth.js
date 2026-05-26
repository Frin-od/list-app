/**
 * auth.js — 用户认证（登录/登出）相关的 API 接口
 * ================================================
 *
 * 认证流程：
 *   1. 用户在前端输入用户名和密码
 *   2. 调用 login() 发送到后端
 *   3. 后端验证密码，返回 JWT token（加密的身份凭证）
 *   4. 前端把 token 存到 localStorage，之后每次请求自动带上
 *   5. getUserInfo() 用 token 获取当前用户信息
 *   6. logout() 退出登录
 *
 * JWT（JSON Web Token）是什么？
 *   一串加密的字符串，包含用户身份信息。
 *   后端签发 → 前端存储 → 每次请求带上 → 后端验证。
 *   就像酒店房卡 — 前台给你发卡，你每次进门刷卡，退房时交回。
 */

// 引入共享的 request 实例
import request from './request'

/**
 * 用户登录
 *
 * HTTP 请求：POST /api/v1/auth/login
 * 请求体：{ username: "admin", password: "123456" }
 * 后端返回：{ token: "eyJhbG...", userInfo: {...} }
 *
 * @param {Object} data - { username, password }
 * @returns {Promise<Object>} 登录成功后返回 token 和用户信息
 */
export const login = (data) => {
  return request.post('/auth/login', data)
}

/**
 * 获取当前登录用户的信息
 *
 * 通过 token 识别用户身份，不需要传用户 ID
 *
 * HTTP 请求：GET /api/v1/auth/info
 *
 * @returns {Promise<Object>} 用户信息对象（用户名、角色等）
 */
export const getUserInfo = () => {
  return request.get('/auth/info')
}

/**
 * 退出登录
 *
 * HTTP 请求：POST /api/v1/auth/logout
 *
 * @returns {Promise<void>}
 */
export const logout = () => {
  return request.post('/auth/logout')
}
