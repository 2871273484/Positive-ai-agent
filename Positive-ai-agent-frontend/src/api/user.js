import axios from 'axios'
import {
  isUnauthorizedCode,
  isUnauthorizedHttpStatus,
  promptLoginRequired
} from '../utils/authGuard'

// 开发走 Vite 代理，生产走 Nginx 同源反代，均使用相对路径
const API_BASE = import.meta.env.VITE_API_BASE_URL || '/api'

// 创建axios实例
const request = axios.create({
  baseURL: API_BASE,
  timeout: 10000,
  withCredentials: true
})

// 请求拦截器
request.interceptors.request.use(
  config => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers['Authorization'] = `Bearer ${token}`
    }
    return config
  },
  error => Promise.reject(error)
)

// 响应拦截器
request.interceptors.response.use(
  response => {
    const res = response.data
    // 登录/注册接口本身返回业务错误时，不要当成登录失效弹窗
    const url = response.config?.url || ''
    const isAuthApi = url.includes('/user/login') || url.includes('/user/register')

    if (res.code === 0) {
      return res
    }

    if (!isAuthApi && isUnauthorizedCode(res.code)) {
      promptLoginRequired()
      return Promise.reject(new Error(res.message || '未登录'))
    }

    return Promise.reject(new Error(res.message || '请求失败'))
  },
  error => {
    const status = error.response?.status
    const bizCode = error.response?.data?.code
    const url = error.config?.url || ''
    const isAuthApi = url.includes('/user/login') || url.includes('/user/register')

    if (!isAuthApi && (isUnauthorizedHttpStatus(status) || isUnauthorizedCode(bizCode))) {
      promptLoginRequired()
    }
    return Promise.reject(error)
  }
)

// 用户注册
export const userRegister = (data) => {
  return request.post('/user/register', data)
}

// 用户登录
export const userLogin = (data) => {
  return request.post('/user/login', data)
}

// 用户注销
export const userLogout = () => {
  return request.post('/user/logout')
}

// 获取当前登录用户
export const getCurrentUser = () => {
  return request.get('/user/get/login')
}

// 管理员 - 新增用户
export const addUser = (data) => {
  return request.post('/user/add', data)
}

// 管理员 - 删除用户
export const deleteUser = (id) => {
  return request.post('/user/delete', { id })
}

// 管理员 - 更新用户
export const updateUser = (data) => {
  return request.post('/user/update', data)
}

// 管理员 - 分页查询用户
export const getUserListPage = (data) => {
  return request.post('/user/list/page/vo', data)
}

// 管理员 - 分页查询用户 Token 用量
export const getTokenUsageListPage = (params) => {
  return request.get('/token-usage/list/page', { params })
}

export default request
