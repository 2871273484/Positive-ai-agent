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
import ChatLayout from '../components/ChatLayout.vue'
import { chatWithLoveApp } from '../api'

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
