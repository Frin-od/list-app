/**
 * behavior.js — 用户行为埋点 API
 */

import request from './request'

/**
 * 上报用户行为
 * @param {Object} data - 行为数据 { action, targetId, targetType, pageName, duration, ... }
 * @returns {Promise<string>}
 */
export const logUserBehavior = (data) => {
  return request.post('/behavior/log', data)
}
