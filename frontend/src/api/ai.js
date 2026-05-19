import request from './request'

/**
 * 确认保存 AI 建议（支持现有标签 + 新创建标签）
 */
export const confirmSuggestion = (data) => {
  return request.post('/ai/suggestion/confirm', data)
}
