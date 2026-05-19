import request from './request'

export const simulateSend = (customerId, message) => {
  return request.post('/simulate/send', null, { params: { customerId, message } })
}
