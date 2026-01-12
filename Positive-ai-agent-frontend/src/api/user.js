import axios from 'axios'

const API_BASE = 'http://localhost:8080/api'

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
    if (res.code === 0) {
      return res
    } else {
      return Promise.reject(new Error(res.message || '请求失败'))
    }
  },
  error => {
    if (error.response?.status === 401 || error.response?.status === 403) {
      localStorage.removeItem('userInfo')
      localStorage.removeItem('token')
      window.location.href = '/login'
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

export default request
