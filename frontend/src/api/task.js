import request from './request'

/**
 * 生成任务（V2.4 支持选择客户）
 * @param {number[]} customerIds - 可选，指定客户 ID 列表
 */
export const generateTasks = (customerIds) => {
  const body = customerIds ? { customerIds } : {}
  return request.post('/follow-task/generate', body)
}

export const getTaskList = (status) => {
  return request.get('/follow-task/list', { params: { status } })
}

export const getTaskDetail = (taskId) => {
  return request.get(`/follow-task/${taskId}`)
}

export const markTaskDone = (taskId) => {
  return request.put(`/follow-task/${taskId}/done`)
}

/**
 * 获取建议任务
 * @param {number} customerId
 */
export const getSuggestedTasks = (customerId) => {
  return request.get('/follow-task/suggested', { params: { customerId } })
}

/**
 * 提升建议任务为主任务
 * @param {number} taskId
 */
export const promoteTask = (taskId) => {
  return request.post(`/follow-task/${taskId}/promote`)
}

/**
 * 获取 SOP 节点执行预览（默认话术 + 客户 + 阶段信息）
 * @param {number} taskId
 * @returns {Promise<Object>} SopPreviewVO
 */
export const getSopPreview = (taskId) => {
  return request.get(`/follow-task/${taskId}/sop-preview`)
}

/**
 * 调 WeCom 群发任务（mock），写 sop_execution，标 FollowTask DONE
 * @param {number} taskId
 * @param {string} messageContent 用户编辑后的最终话术
 */
export const sendSopMessage = (taskId, messageContent) => {
  return request.post(`/follow-task/${taskId}/send-message`, { messageContent })
}

/**
 * 核验一条 SOP 执行（检索 ChatRecord 看客户是否真的回复）
 * @param {number} executionId
 */
export const verifySopExecution = (executionId) => {
  return request.post(`/follow-task/execution/${executionId}/verify`)
}

/**
 * 标记非 MESSAGE 类 SOP 节点为已完成（不调 WeCom）
 * 用于 CALL/MEETING/MILESTONE 步骤
 * @param {number} taskId
 * @param {string} actionType CALL/MEETING/MILESTONE
 * @param {string} note 备注
 */
export const markSopActionDone = (taskId, actionType, note) => {
  return request.post(`/follow-task/${taskId}/mark-action-done`, { actionType, note })
}
