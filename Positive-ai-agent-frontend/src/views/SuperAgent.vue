<template>
  <ChatLayout
    app-name="Positive超级智能体"
    app-icon="🤖"
    app-desc="全能型AI助手，解决各类专业问题"
    placeholder="探索 AI，从这里开始"
    :quick-questions="quickQuestions"
    :connection-status="connectionStatus"
    :messages="messages"
    @send="handleSend"
    @new-chat="handleNewChat"
  />
</template>

<script setup>
import { ref, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { Modal } from 'ant-design-vue'
import ChatLayout from '../components/ChatLayout.vue'
import { chatWithManus } from '../api'

const router = useRouter()
const messages = ref([])
const connectionStatus = ref('disconnected')
const chatId = ref(generateChatId())
let sseConnection = null

const quickQuestions = [
  '搜索猫咪图片',
  '搜索风景图片',
  '介绍一下量子计算',
  '如何提高工作效率？'
]

function generateChatId() {
  return 'manus_' + Date.now() + '_' + Math.random().toString(36).substring(2, 10)
}

const handleSend = (message) => {
  messages.value.push({
    content: message,
    isUser: true,
    time: Date.now()
  })
  
  if (sseConnection) {
    sseConnection.close()
  }
  
  connectionStatus.value = 'connecting'
  let currentMessageIndex = -1
  let imageBuffer = '' // 用于缓存图片数据
  let isCollectingImages = false
  
  sseConnection = chatWithManus(
    message, 
    chatId.value,
    (data) => {
      connectionStatus.value = 'connected'
      
      console.log('收到数据，长度:', data.length)
      
      // 检查是否开始收集图片数据
      if (data.includes('[IMAGES]') && !data.includes('[/IMAGES]')) {
        isCollectingImages = true
        imageBuffer = data
        console.log('开始收集图片数据...')
        return
      }
      
      // 如果正在收集图片数据
      if (isCollectingImages) {
        imageBuffer += data
        if (imageBuffer.includes('[/IMAGES]')) {
          isCollectingImages = false
          data = imageBuffer
          imageBuffer = ''
          console.log('图片数据收集完成，总长度:', data.length)
        } else {
          return // 继续等待更多数据
        }
      }
      
      // 每个步骤都作为新消息（以 "第" 开头且包含 "步" 的是新步骤）
      const isNewStep = /第.+步/.test(data)
      
      // 每个步骤都单独显示为一个消息框
      if (isNewStep) {
        messages.value.push({
          content: data,
          isUser: false,
          time: Date.now()
        })
        currentMessageIndex = messages.value.length - 1
      } else if (currentMessageIndex >= 0) {
        // 追加到当前消息
        messages.value[currentMessageIndex].content += data
      } else {
        // 第一条消息
        messages.value.push({
          content: data,
          isUser: false,
          time: Date.now()
        })
        currentMessageIndex = messages.value.length - 1
      }
    },
    (error) => {
      connectionStatus.value = 'error'
      console.error('聊天错误:', error.message)
      if (error.message.includes('身份已过期') || error.message.includes('未登录')) {
        Modal.warning({
          title: '登录已过期',
          content: error.message,
          okText: '去登录',
          onOk: () => {
            router.push('/login')
          }
        })
      } else {
        Modal.error({
          title: '请求失败',
          content: error.message
        })
      }
    },
    () => {
      connectionStatus.value = 'disconnected'
    }
  )
}

const handleNewChat = () => {
  messages.value = []
  chatId.value = generateChatId()
  connectionStatus.value = 'disconnected'
  if (sseConnection) {
    sseConnection.close()
  }
}

onBeforeUnmount(() => {
  if (sseConnection) {
    sseConnection.close()
  }
})
</script>
