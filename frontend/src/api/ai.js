/**
 * ai.js — AI 智能打标相关的 API 接口
 * =====================================
 *
 * AI 打标功能说明：
 *   系统会分析客户的聊天记录，自动推荐合适的标签。
 *   推荐分为两类：
 *     1. 匹配现有标签 — 从已有标签库中选出的
 *     2. 建议新标签 — AI 觉得需要但标签库中没有的
 *   用户在弹窗中选择后，调用 confirmSuggestion 确认保存。
 */

// 引入共享的 request 实例
import request from './request'

/**
 * 确认保存 AI 建议的标签
 *
 * 用户在弹窗中勾选好标签后，点击"确认保存"，前端调用此函数。
 * 请求体中包含：
 *   - suggestionId：AI 建议记录的 ID（用于标记该建议已处理）
 *   - customerId：客户的 ID
 *   - existingTagNames：用户勾选的"现有标签"名称数组
 *   - newTagNames：用户勾选的"新标签"名称数组（后端会自动创建到标签库）
 *
 * HTTP 请求：POST /api/v1/ai/suggestion/confirm
 *
 * @param {Object} data - 格式：
 *   {
 *     suggestionId: 123,
 *     customerId: 456,
 *     existingTagNames: ["高净值", "活跃"],
 *     newTagNames: ["夜猫子"]
 *   }
 * @returns {Promise<string>} 保存成功的提示消息
 */
export const confirmSuggestion = (data) => {
  return request.post('/ai/suggestion/confirm', data)
}
