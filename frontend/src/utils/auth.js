const TOKEN_KEY = 'token'
const USER_KEY = 'userInfo'

export const getToken = () => {
  return localStorage.getItem(TOKEN_KEY)
}

export const setToken = (token) => {
  localStorage.setItem(TOKEN_KEY, token)
}

export const removeToken = () => {
  localStorage.removeItem(TOKEN_KEY)
}

export const getUserInfo = () => {
  const info = localStorage.getItem(USER_KEY)
  return info ? JSON.parse(info) : null
}

export const setUserInfo = (info) => {
  localStorage.setItem(USER_KEY, JSON.stringify(info))
}

export const removeUserInfo = () => {
  localStorage.removeItem(USER_KEY)
}

export const clearAuth = () => {
  removeToken()
  removeUserInfo()
}
