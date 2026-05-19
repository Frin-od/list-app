import request from './request'

// ============= Mock 模式配置 API =============

export const getAiMockStatus = () => {
  return request.get('/mock/ai-status')
}

export const toggleAiMock = (enabled) => {
  return request.post('/mock/ai-toggle', null, { params: { enabled } })
}

// ============= 客户相关 API =============

export const getCustomerList = () => {
  return request.get('/customer/customers')
}

export const searchCustomers = (keyword) => {
  return request.get('/customer/search', { params: { keyword } })
}

export const tagCustomer = (customerId, tagIds) => {
  return request.post('/customer/tag', { customerId, tagIds })
}

export const batchTagCustomers = (data) => {
  return request.post('/customer/batch-tag', data)
}

export const getCustomerTags = (customerId) => {
  return request.get(`/customer/tags/${customerId}`)
}

export const addCustomer = (customer) => {
  return request.post('/customer', customer)
}

export const updateCustomer = (customer) => {
  return request.put('/customer', customer)
}

export const deleteCustomer = (id) => {
  return request.delete(`/customer/${id}`)
}

export const getCustomerById = (id) => {
  return request.get(`/customer/${id}`)
}
