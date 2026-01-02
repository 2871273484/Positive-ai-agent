import axios from 'axios'

// 根据环境变量设置 API 基础 URL
const API_BASE_URL = process.env.NODE_ENV === 'production' 
 ? '/api' // 生产环境使用相对路径，适用于前后端部署在同一域名下
 : 'http://localhost:8080/api' // 开发环境指向本地后端服务

/**
 * SSE 连接管理类
 * 单次请求，不自动重连
 */
class SSEConnection {
  constructor(url, params, onMessage, onError, onComplete) {
    this.url = url
    this.params = params
    this.onMessage = onMessage
    this.onError = onError
    this.onComplete = onComplete
    this.eventSource = null
    this.isClosed = false
    this.responseTimeout = 60000 // 60秒响应超时
    this.timeoutTimer = null
    this.hasReceivedMessage = false
  }

  connect() {
    if (this.isClosed) return

    // 构建带参数的URL
    const queryString = Object.keys(this.params)
      .map(key => `${encodeURIComponent(key)}=${encodeURIComponent(this.params[key])}`)
      .join('&')
    
    const fullUrl = `${API_BASE_URL}${this.url}?${queryString}`
    
    // 创建EventSource
    this.eventSource = new EventSource(fullUrl)
    
    // 设置响应超时
    this.startTimeout()

    this.eventSource.onmessage = event => {
      const data = event.data
      
      // 收到消息，清除超时计时器
      this.hasReceivedMessage = true
      this.clearTimeout()
      
      // 检查是否是特殊标记
      if (data === '[DONE]') {
        if (this.onComplete) this.onComplete()
        this.close()
      } else if (data && data.trim()) {
        // 处理普通消息
        if (this.onMessage) this.onMessage(data)
      }
    }
    
    this.eventSource.onerror = () => {
      this.clearTimeout()
      
      // 收到过消息说明流正常结束
      if (this.hasReceivedMessage) {
        if (this.onComplete) this.onComplete()
        this.close()
        return
      }
      
      // 没收到消息就出错，通知错误
      console.error('SSE 连接错误')
      if (this.onError) this.onError(new Error('连接失败，请检查网络或稍后重试'))
      this.close()
    }
  }

  startTimeout() {
    this.clearTimeout()
    this.timeoutTimer = setTimeout(() => {
      if (!this.hasReceivedMessage && !this.isClosed) {
        console.error('SSE 响应超时')
        if (this.onError) this.onError(new Error('AI 响应超时，请稍后重试'))
        this.close()
      }
    }, this.responseTimeout)
  }

  clearTimeout() {
    if (this.timeoutTimer) {
      clearTimeout(this.timeoutTimer)
      this.timeoutTimer = null
    }
  }

  close() {
    if (this.isClosed) return
    this.isClosed = true
    this.clearTimeout()
    if (this.eventSource) {
      this.eventSource.close()
      this.eventSource = null
    }
  }
}

/**
 * 封装SSE连接
 * @param {string} url - 接口路径
 * @param {object} params - 请求参数
 * @param {function} onMessage - 消息回调
 * @param {function} onError - 错误回调
 * @param {function} onComplete - 完成回调
 * @returns {SSEConnection} SSE连接实例
 */
export const connectSSE = (url, params, onMessage, onError, onComplete) => {
  const connection = new SSEConnection(url, params, onMessage, onError, onComplete)
  connection.connect()
  return connection
}

// 情感顾问聊天
export const chatWithLoveApp = (message, chatId, onMessage, onError, onComplete) => {
  return connectSSE('/ai/love_app/chat/sse', { message, chatId }, onMessage, onError, onComplete)
}

// 美食专家聊天
export const chatWithFoodApp = (message, chatId, onMessage, onError, onComplete) => {
  return connectSSE('/ai/food_app/chat/sse', { message, chatId }, onMessage, onError, onComplete)
}

// 旅行规划聊天
export const chatWithTravelApp = (message, chatId, onMessage, onError, onComplete) => {
  return connectSSE('/ai/travel_app/chat/sse', { message, chatId }, onMessage, onError, onComplete)
}

// 编程助手聊天
export const chatWithProgrammingApp = (message, chatId, onMessage, onError, onComplete) => {
  return connectSSE('/ai/programmingApp_app/chat/sse', { message, chatId }, onMessage, onError, onComplete)
}

// Positive超级智能体聊天
export const chatWithManus = (message, chatId, onMessage, onError, onComplete) => {
  return connectSSE('/ai/manus/chat', { message, chatId }, onMessage, onError, onComplete)
}

// 图片搜索 - 直接返回 Base64 图片
export const searchImages = async (query, count = 3) => {
  const response = await axios.get(`${API_BASE_URL}/ai/image/search`, {
    params: { query, count }
  })
  return response.data
}

export default {
  chatWithLoveApp,
  chatWithFoodApp,
  chatWithTravelApp,
  chatWithProgrammingApp,
  chatWithManus,
  searchImages
} 