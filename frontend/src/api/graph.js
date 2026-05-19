import request from './request'

/**
 * 获取边列表（兼容旧调用方）
 */
export const getGraphRelations = () => {
  return request.get('/graph/relations')
}

/**
 * 获取完整图谱数据（节点 + 边 + 图例 + 统计）
 */
export const getGraphAnalysis = () => {
  return request.get('/graph/analyze')
}

/**
 * 生成图谱演示数据
 */
export const seedGraphMockData = () => {
  return request.post('/graph/mock/seed')
}
