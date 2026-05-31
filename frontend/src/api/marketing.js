/**
 * marketing.js — 批量营销相关 API
 */

import request from './request'

/**
 * 推演预测 - 返回预计打开率和转化率
 * @param {Object} data - { targetCustomerIds: [1,2,3], messageContent: "话术内容" }
 * @returns {Promise<Object>} 预测数据
 */
export const predictConversion = (data) => {
  return request.post('/marketing/predict', data)
}

/**
 * 触发异步群发任务
 * @param {Object} data - { targetCustomerIds: [1,2,3], messageContent: "话术内容" }
 * @returns {Promise<Object>} { taskId: "xxx" }
 */
export const executeMarketing = (data) => {
  return request.post('/marketing/execute', data)
}

/**
 * 轮询任务进度
 * @param {string} taskId - 任务 ID
 * @returns {Promise<Object>} 任务进度
 */
export const getTaskProgress = (taskId) => {
  return request.get(`/marketing/task/${taskId}/progress`)
}
