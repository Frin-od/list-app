import request from './request'

export const checkCustomerAction = (customerId) => {
  return request.get('/customer/check-action', { params: { customerId } })
}
