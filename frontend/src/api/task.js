import request from './request'

export const generateTasks = () => {
  return request.post('/follow-task/generate')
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
