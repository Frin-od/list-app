/**
 * ai.js — AI 智能服务相关 API
 */

import request from './request'

/**
 * 确认保存 AI 建议的标签
 * @param {Object} data - { suggestionId, customerId, existingTagNames, newTagNames }
 * @returns {Promise<string>}
 */
export const confirmSuggestion = (data) => {
  return request.post('/ai/suggestion/confirm', data)
}

/**
 * 生成智能话术
 * @param {Object} data - { customerId, scenario: BREAK_ICE|PROMOTE|RETAIN, style: PROFESSIONAL|FRIENDLY|HUMOROUS }
 * @returns {Promise<Object>} { scripts: "..." }
 */
export const generateScript = (data) => {
  return request.post('/ai/script/generate', data)
}

/**
 * 润色话术
 * @param {Object} data - { originalText, targetStyle }
 * @returns {Promise<Object>} { polished: "..." }
 */
export const polishScript = (data) => {
  return request.post('/ai/script/polish', data)
}

/**
 * 获取下一步最佳行动建议（NBA）
 * @param {number} customerId - 客户 ID
 * @returns {Promise<Object>} { suggestion: "..." }
 */
export const getNextBestAction = (customerId) => {
  return request.get('/ai/insight/nba', { params: { customerId } })
}

/**
 * 手动触发流失风险扫描
 * @returns {Promise<Object>} { totalScanned, highRiskCount, tasksCreated }
 */
export const scanChurnRisk = () => {
  return request.post('/ai/insight/scan-risk')
}
