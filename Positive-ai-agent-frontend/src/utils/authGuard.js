import { Modal } from '@arco-design/web-vue'
import router from '../router'

let showingLoginModal = false

export function clearAuthStorage() {
  localStorage.removeItem('userInfo')
  localStorage.removeItem('token')
}

export function isUnauthorizedCode(code) {
  return code === 40100
}

export function isUnauthorizedHttpStatus(status) {
  return status === 401 || status === 403
}

/**
 * 登录失效时弹出友好提示，点击「去登录」跳转登录页。
 * 使用单例锁，避免并发请求重复弹窗。
 */
export function promptLoginRequired(content) {
  if (showingLoginModal) {
    return
  }
  if (router.currentRoute.value.path === '/login') {
    clearAuthStorage()
    return
  }

  showingLoginModal = true
  clearAuthStorage()

  Modal.confirm({
    title: '登录已失效',
    content: content || '服务已重启或登录状态已过期，请重新登录后再操作。',
    okText: '去登录',
    cancelText: '取消',
    maskClosable: false,
    onOk: () => {
      showingLoginModal = false
      router.push('/login')
    },
    onCancel: () => {
      showingLoginModal = false
    }
  })
}
