/**
 * dashboard.js — 仪表盘数据相关 API
 */

import request from './request'

/**
 * 获取仪表盘统计数据（客户总数、本月新增等）
 * @returns {Promise<Object>} 统计数据
 */
export const getDashboardStats = () => {
  return request.get('/dashboard/stats')
}

/**
 * 获取仪表盘图表数据（趋势图、标签分布）
 * @returns {Promise<Object>} 图表数据
 */
export const getDashboardCharts = () => {
  return request.get('/dashboard/charts')
}
