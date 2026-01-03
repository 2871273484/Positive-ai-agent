import axios from 'axios'

// 根据环境变量设置 API 基础 URL
const API_BASE_URL = process.env.NODE_ENV === 'production' 
 ? '/api' // 生产环境使用相对路径，适用于前后端部署在同一域名下
 : 'http://localhost:8080/api' // 开发环境指向本地后端服务

/**
 * SSE 连接管理类
 * 使用 fetch 实现，支持携带 Cookie 凭证
 */
class SSEConnection {
  constructor(url, params, onMessage, onError, onComplete) {
    this.url = url
    this.params = params
    this.onMessage = onMessage
    this.onError = onError
    this.onComplete = onComplete
    this.abortController = null
    this.isClosed = false
    this.responseTimeout = 3600000 // 1小时响应超时
    this.timeoutTimer = null
    this.hasReceivedMessage = false
  }

  async connect() {
    if (this.isClosed) return

    // 构建带参数的URL
    const queryString = Object.keys(this.params)
      .map(key => `${encodeURIComponent(key)}=${encodeURIComponent(this.params[key])}`)
      .join('&')
    
    const fullUrl = `${API_BASE_URL}${this.url}?${queryString}`
    
    // 创建 AbortController 用于取消请求
    this.abortController = new AbortController()
    
    // 设置响应超时
    this.startTimeout()

    try {
      const response = await fetch(fullUrl, {
        method: 'GET',
        credentials: 'include', // 关键：携带 Cookie/Session
        headers: {
          'Accept': 'text/event-stream',
          'Cache-Control': 'no-cache'
        },
        signal: this.abortController.signal
      })

      if (!response.ok) {
        if (response.status === 401 || response.status === 403) {
          throw new Error('未登录，请先登录')
        }
        throw new Error(`请求失败: ${response.status}`)
      }

      const reader = response.body.getReader()
      const decoder = new TextDecoder()
      let buffer = ''

      while (!this.isClosed) {
        const { done, value } = await reader.read()
        
        if (done) {
          this.clearTimeout()
          if (this.onComplete) this.onComplete()
          this.close()
          break
        }

        // 收到消息，清除超时计时器
        this.hasReceivedMessage = true
        this.clearTimeout()

        buffer += decoder.decode(value, { stream: true })
        const lines = buffer.split('\n')
        buffer = lines.pop() || '' // 保留未完成的行

        for (const line of lines) {
          if (line.startsWith('data:')) {
            const data = line.slice(5).trim()
            
            if (data === '[DONE]') {
              if (this.onComplete) this.onComplete()
              this.close()
              return
            } else if (data) {
              if (this.onMessage) this.onMessage(data)
            }
          }
        }
      }
    } catch (error) {
      this.clearTimeout()
      
      if (error.name === 'AbortError') {
        return
      }

      console.error('SSE 连接错误:', error)
      if (this.onError) this.onError(error)
      this.close()
    }
  }

  startTimeout() {
    this.clearTimeout()
    this.timeoutTimer = setTimeout(() => {
      if (!this.hasReceivedMessage && !this.isClosed) {
        console.error('SSE 响应超时')
        // 清除本地登录状态
        localStorage.removeItem('userInfo')
        if (this.onError) this.onError(new Error('身份已过期，请重新登录'))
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
    if (this.abortController) {
      this.abortController.abort()
      this.abortController = null
    }
  }
}

/**
 * 封装SSE连接
 */
export const connectSSE = (url, params, onMessage, onError, onComplete) => {
  const connection = new SSEConnection(url, params, onMessage, onError, onComplete)
  connection.connect()
  return connection
}

// 情感顾问聊天 - 移除 request 参数，后端会自动从 HttpServletRequest 获取 Session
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
    params: { query, count },
    withCredentials: true
  })
  return response.data
}

// 图片分析 - 上传图片并获取分析结果
export const analyzeImageUpload = async (file, prompt, analysisType = 'scene_description') => {
  const formData = new FormData()
  formData.append('image', file)
  formData.append('prompt', prompt)
  formData.append('analysisType', analysisType)
  
  const response = await axios.post(`${API_BASE_URL}/image-analysis/analyze/upload`, formData, {
    headers: {
      'Content-Type': 'multipart/form-data'
    },
    withCredentials: true
  })
  return response.data
}

// 图片分析聊天
export const chatWithImageAnalysis = (message, chatId, onMessage, onError, onComplete) => {
  return connectSSE('/image-analysis/chat/sse', { message, chatId }, onMessage, onError, onComplete)
}

export default {
  chatWithLoveApp,
  chatWithFoodApp,
  chatWithTravelApp,
  chatWithProgrammingApp,
  chatWithManus,
  searchImages,
  analyzeImageUpload,
  chatWithImageAnalysis
}
