import request from './request'

export const executeSopCoupon = (customerId) => {
  return request.post('/customer/sop/coupon', null, { params: { customerId } })
}
