/**
 * radar.js — AI 商机雷达相关 API
 */

import request from './request'

/**
 * 触发 AI 商机雷达分析（手动，绕过冷却）
 * @param {number} customerId - 客户 ID
 * @returns {Promise<Object>} 雷达分析结果
 */
export const triggerRadarAnalysis = (customerId) => {
  return request.post('/ai/radar/analyze', null, { params: { customerId } })
}

/**
 * 获取已存储的雷达结果（不调用 AI）
 * @param {number} customerId - 客户 ID
 * @returns {Promise<Object>} 雷达数据
 */
export const getRadarResult = (customerId) => {
  return request.get('/ai/radar/result', { params: { customerId } })
}

/**
 * 获取首页仪表盘摘要（高意向客户 + 产品推荐 + 关怀提醒）
 * @returns {Promise<Array>} 仪表盘商机摘要
 */
export const getDashboardSummary = () => {
  return request.get('/ai/radar/dashboard-summary')
}

/**
 * 获取高意向客户列表（成交概率 >= 80%，前10条）
 * @returns {Promise<Array>} 高意向客户列表
 */
export const getTopOpportunities = () => {
  return request.get('/ai/radar/top-opportunities')
}
