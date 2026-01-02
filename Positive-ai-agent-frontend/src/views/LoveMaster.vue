<template>
  <ChatLayout
    app-name="情感顾问"
    app-icon="❤️"
    app-desc="智能情感顾问，帮你解答恋爱烦恼"
    placeholder="请输入你的恋爱烦恼..."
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
import { chatWithLoveApp } from '../api'

const router = useRouter()
const messages = ref([])
const connectionStatus = ref('disconnected')
const chatId = ref(generateChatId())
let sseConnection = null

const quickQuestions = [
  '如何表白成功率更高？',
  '异地恋如何维持感情？',
  '约会应该去哪里？',
  '如何判断对方是否喜欢我？'
]

function generateChatId() {
  return 'love_' + Date.now() + '_' + Math.random().toString(36).substring(2, 10)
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
  let aiMessageIndex = -1
  
  sseConnection = chatWithLoveApp(
    message, 
    chatId.value,
    // onMessage 回调
    (data) => {
      connectionStatus.value = 'connected'
      if (aiMessageIndex === -1) {
        aiMessageIndex = messages.value.length
        messages.value.push({
          content: data,
          isUser: false,
          time: Date.now()
        })
      } else {
        messages.value[aiMessageIndex].content += data
      }
    },
    // onError 回调
    (error) => {
      connectionStatus.value = 'error'
      console.error('聊天错误:', error.message)
      // 显示错误提示弹窗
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
    // onComplete 回调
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
