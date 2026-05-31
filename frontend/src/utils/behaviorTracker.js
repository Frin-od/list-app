/**
 * behaviorTracker.js — 轻量级用户行为埋点工具
 */

import { logUserBehavior } from '@/api/behavior'

// 防抖定时器
let debounceTimer = null
// 页面停留计时
const pageStayTimers = {}

/**
 * 上报行为数据（内部方法，带防抖和错误捕获）
 */
const report = (data) => {
  if (debounceTimer) clearTimeout(debounceTimer)
  debounceTimer = setTimeout(() => {
    logUserBehavior(data).catch((err) => {
      console.warn('[BehaviorTracker] 上报失败:', err.message)
    })
  }, 300)
}

/**
 * 记录点击事件
 * @param {string} targetId - 被点击元素标识
 * @param {string} targetType - 元素类型（如 customer, button, card）
 */
export const trackClick = (targetId, targetType) => {
  report({
    action: 'click',
    targetId,
    targetType,
    timestamp: Date.now()
  })
}

/**
 * 记录页面停留时长（开始计时）
 * @param {string} pageName - 页面名称
 */
export const trackPageEnter = (pageName) => {
  pageStayTimers[pageName] = Date.now()
}

/**
 * 记录页面停留时长（结束并上报）
 * @param {string} pageName - 页面名称
 */
export const trackPageLeave = (pageName) => {
  const enterTime = pageStayTimers[pageName]
  if (!enterTime) return

  const duration = Math.round((Date.now() - enterTime) / 1000)
  delete pageStayTimers[pageName]

  report({
    action: 'page_stay',
    pageName,
    duration,
    timestamp: Date.now()
  })
}
