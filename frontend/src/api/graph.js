/**
 * graph.js — 关系图谱相关的 API 接口
 * ===================================
 *
 * 关系图谱功能说明：
 *   系统会自动分析客户之间的隐性关系，用可视化的"力导向图"展示。
 *   例如：
 *     - 两个客户手机尾号相同 + 都带"广州"标签 → "疑似同事"连线
 *     - 多个"夜猫子高潜"客户 → 金色连线组成群体
 *     - 低效客户 → 灰色节点标记
 *
 *   analyze 接口返回完整的图谱数据：
 *     - nodes：客户节点（含分类、颜色、标签信息）
 *     - edges：连线（含颜色、宽度、关系类型）
 *     - legend：图例说明
 *
 *   mock/seed 接口用于注入演示数据（开发/演示用）
 */

// 引入共享的 request 实例
import request from './request'

/**
 * 获取关系图谱的边列表（旧版接口，保留兼容）
 *
 * @returns {Promise<Array>} 边对象数组 [{source, sourceName, target, targetName, label}]
 */
export const getGraphRelations = () => {
  return request.get('/graph/relations')
}

/**
 * 获取完整的图谱分析数据（新版接口，包含节点 + 边 + 图例）
 *
 * @returns {Promise<Object>} 格式：
 *   {
 *     nodes: [{id, name, category, color, tags, ...}],
 *     edges: [{source, target, label, lineStyle}],
 *     legend: { nodes: [...], edges: [...] },
 *     summary: { totalNodes, nightOwlCount, edgeCount }
 *   }
 */
export const getGraphAnalysis = () => {
  return request.get('/graph/analyze')
}

/**
 * 向数据库中注入演示用数据
 * 创建 3 个夜猫子高潜客户 + 2 个低效客户
 *
 * HTTP 请求：POST /api/v1/graph/mock/seed
 *
 * @returns {Promise<string>} 注入结果消息
 */
export const seedGraphMockData = () => {
  return request.post('/graph/mock/seed')
}
