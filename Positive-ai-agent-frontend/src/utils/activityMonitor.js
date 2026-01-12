// 用户活动监测工具
class ActivityMonitor {
  constructor() {
    this.timeout = null
    this.isActive = false
    this.inactivityTime = 30 * 60 * 1000 // 30分钟无操作
  }

  start(callback) {
    this.isActive = true
    this.resetTimer(callback)
    
    // 监听用户活动
    const events = ['mousedown', 'mousemove', 'keypress', 'scroll', 'touchstart', 'click']
    events.forEach(event => {
      document.addEventListener(event, () => this.resetTimer(callback), true)
    })
  }

  resetTimer(callback) {
    if (!this.isActive) return
    
    clearTimeout(this.timeout)
    this.timeout = setTimeout(() => {
      if (callback && typeof callback === 'function') {
        callback()
      }
    }, this.inactivityTime)
  }

  stop() {
    this.isActive = false
    clearTimeout(this.timeout)
  }

  checkAndStart() {
    // 检查是否已登录，如果已登录则启动监测
    const userInfo = localStorage.getItem('userInfo')
    if (userInfo) {
      this.start(() => {
        // 超时后自动退出
        localStorage.removeItem('userInfo')
        localStorage.removeItem('token')
        window.location.href = '/login'
      })
    }
  }
}

export default new ActivityMonitor()
