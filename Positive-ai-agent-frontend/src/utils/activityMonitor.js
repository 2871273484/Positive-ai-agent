/**
 * 用户活动监测器
 * 监测用户操作，超时未操作则自动退出登录
 */
import { Modal } from 'ant-design-vue'
import router from '../router'

class ActivityMonitor {
  constructor() {
    this.timeout = 3600000 // 1小时无操作超时
    this.timer = null
    this.isLoggedIn = false
    this.events = ['mousedown', 'mousemove', 'keydown', 'scroll', 'touchstart', 'click']
  }

  // 开始监测
  start() {
    const userInfo = localStorage.getItem('userInfo')
    if (!userInfo) return
    
    this.isLoggedIn = true
    this.resetTimer()
    this.bindEvents()
  }

  // 停止监测
  stop() {
    this.isLoggedIn = false
    this.clearTimer()
    this.unbindEvents()
  }

  // 重置计时器
  resetTimer() {
    this.clearTimer()
    if (!this.isLoggedIn) return
    
    this.timer = setTimeout(() => {
      this.handleTimeout()
    }, this.timeout)
  }

  // 清除计时器
  clearTimer() {
    if (this.timer) {
      clearTimeout(this.timer)
      this.timer = null
    }
  }

  // 处理超时
  handleTimeout() {
    // 清除登录状态
    localStorage.removeItem('userInfo')
    this.isLoggedIn = false
    this.unbindEvents()
    
    // 显示提示弹窗
    Modal.warning({
      title: '登录已过期',
      content: '您已超过1小时未操作，请重新登录',
      okText: '去登录',
      onOk: () => {
        router.push('/login')
      }
    })
  }

  // 绑定事件
  bindEvents() {
    this.handleActivity = () => this.resetTimer()
    this.events.forEach(event => {
      document.addEventListener(event, this.handleActivity, { passive: true })
    })
  }

  // 解绑事件
  unbindEvents() {
    if (this.handleActivity) {
      this.events.forEach(event => {
        document.removeEventListener(event, this.handleActivity)
      })
    }
  }

  // 检查并启动（用于登录后调用）
  checkAndStart() {
    const userInfo = localStorage.getItem('userInfo')
    if (userInfo) {
      this.start()
    } else {
      this.stop()
    }
  }
}

// 单例导出
const activityMonitor = new ActivityMonitor()
export default activityMonitor
