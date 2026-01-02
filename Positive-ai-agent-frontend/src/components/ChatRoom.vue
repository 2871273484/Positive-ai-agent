<template>
  <div class="chat-container">
    <!-- 聊天记录区域 -->
    <div class="chat-messages" ref="messagesContainer">
      <div v-for="(msg, index) in messages" :key="index" class="message-wrapper">
        <!-- AI消息 -->
        <div v-if="!msg.isUser" 
             class="message ai-message" 
             :class="[msg.type]">
          <div class="avatar ai-avatar">
            <AiAvatarFallback :type="aiType" />
          </div>
          <div class="message-bubble">
            <div class="ai-name">{{ aiName }}</div>
            <div class="message-content" v-html="formatMessage(msg.content)"></div>
            <div class="message-time">{{ formatTime(msg.time) }}</div>
          </div>
        </div>
        
        <!-- 用户消息 -->
        <div v-else class="message user-message" :class="[msg.type]">
          <div class="message-bubble">
            <div class="message-content">{{ msg.content }}</div>
            <div class="message-time">{{ formatTime(msg.time) }}</div>
          </div>
          <div class="avatar user-avatar">
            <div class="avatar-placeholder">我</div>
          </div>
        </div>
      </div>
      
      <!-- 连接状态指示 -->
      <div v-if="connectionStatus === 'connecting'" class="typing-indicator-wrapper">
        <div class="typing-indicator">
          <span></span>
          <span></span>
          <span></span>
        </div>
      </div>
    </div>

    <!-- 输入区域 -->
    <div class="chat-input-container">
      <div class="chat-input">
        <textarea 
          v-model="inputMessage" 
          @keydown="handleKeyDown"
          :placeholder="placeholder" 
          class="input-box"
          :disabled="connectionStatus === 'connecting'"
          rows="1"
        ></textarea>
        <div class="button-group">
          <button 
            @click="handleClearChat" 
            class="clear-button"
            :disabled="connectionStatus === 'connecting'"
            title="清空会话"
          >清空</button>
          <button 
            @click="sendMessage" 
            class="send-button"
            :disabled="connectionStatus === 'connecting' || !inputMessage.trim()"
          >发送</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, nextTick, watch, onMounted } from 'vue'
import AiAvatarFallback from './AiAvatarFallback.vue'

const props = defineProps({
  messages: {
    type: Array,
    default: () => []
  },
  connectionStatus: {
    type: String,
    default: 'disconnected'
  },
  aiType: {
    type: String,
    default: 'default'
  },
  aiName: {
    type: String,
    default: 'AI助手'
  },
  placeholder: {
    type: String,
    default: '请输入消息...'
  },
  enableCodeHighlight: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['send-message', 'clear-chat'])

const inputMessage = ref('')
const messagesContainer = ref(null)

// 处理键盘事件
const handleKeyDown = (e) => {
  // Ctrl/Cmd + Enter 发送消息
  if ((e.ctrlKey || e.metaKey) && e.key === 'Enter') {
    e.preventDefault()
    sendMessage()
  }
  // 普通 Enter 换行（默认行为）
}

// 发送消息
const sendMessage = () => {
  if (!inputMessage.value.trim()) return
  
  emit('send-message', inputMessage.value)
  inputMessage.value = ''
}

// 清空会话
const handleClearChat = () => {
  if (confirm('确定要清空当前会话吗？')) {
    emit('clear-chat')
  }
}

// 格式化消息内容（支持代码高亮）
const formatMessage = (content) => {
  if (!content) return ''
  
  let formatted = content
  
  // 转义 HTML 特殊字符
  formatted = formatted
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
  
  // 如果启用代码高亮，处理代码块
  if (props.enableCodeHighlight) {
    // 处理代码块 ```language\ncode\n```
    formatted = formatted.replace(/```(\w+)?\n([\s\S]*?)```/g, (match, lang, code) => {
      const language = lang || 'plaintext'
      return `<div class="code-block">
        <div class="code-header">
          <span class="code-language">${language}</span>
          <button class="copy-code-btn" onclick="copyCode(this)">复制代码</button>
        </div>
        <pre><code class="language-${language}">${code.trim()}</code></pre>
      </div>`
    })
    
    // 处理行内代码 `code`
    formatted = formatted.replace(/`([^`]+)`/g, '<code class="inline-code">$1</code>')
  }
  
  // 处理换行
  formatted = formatted.replace(/\n/g, '<br>')
  
  // 处理情感关键词（仅情感顾问）
  if (props.aiType === 'love') {
    formatted = formatted
      .replace(/喜欢/g, '喜欢❤️')
      .replace(/爱/g, '爱❤️')
      .replace(/分手/g, '分手😔')
      .replace(/难过/g, '难过😔')
  }
  
  return formatted
}

// 格式化时间
const formatTime = (timestamp) => {
  const date = new Date(timestamp)
  return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

// 自动滚动到底部
const scrollToBottom = async () => {
  await nextTick()
  if (messagesContainer.value) {
    messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
  }
}

// 监听消息变化
watch(() => props.messages.length, () => {
  scrollToBottom()
})

watch(() => props.messages.map(m => m.content).join(''), () => {
  scrollToBottom()
})

onMounted(() => {
  scrollToBottom()
  
  // 添加全局复制代码函数
  if (props.enableCodeHighlight) {
    window.copyCode = function(btn) {
      const codeBlock = btn.closest('.code-block')
      const code = codeBlock.querySelector('code').textContent
      navigator.clipboard.writeText(code).then(() => {
        btn.textContent = '已复制'
        setTimeout(() => {
          btn.textContent = '复制代码'
        }, 2000)
      })
    }
  }
})
</script>

<style scoped>
.chat-container {
  display: flex;
  flex-direction: column;
  height: 70vh;
  min-height: 600px;
  background-color: #f5f5f5;
  border-radius: 8px;
  overflow: hidden;
  position: relative;
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  padding-bottom: 100px;
  display: flex;
  flex-direction: column;
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 90px;
}

.message-wrapper {
  margin-bottom: 16px;
  display: flex;
  flex-direction: column;
  width: 100%;
}

.message {
  display: flex;
  align-items: flex-start;
  max-width: 85%;
  margin-bottom: 8px;
}

.user-message {
  margin-left: auto;
  flex-direction: row;
}

.ai-message {
  margin-right: auto;
}

.avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  overflow: hidden;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
}

.user-avatar {
  margin-left: 8px;
}

.ai-avatar {
  margin-right: 8px;
}

.avatar-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: #007bff;
  color: white;
  font-weight: bold;
}

.message-bubble {
  padding: 12px;
  border-radius: 18px;
  position: relative;
  word-wrap: break-word;
  min-width: 100px;
}

.user-message .message-bubble {
  background-color: #007bff;
  color: white;
  border-bottom-right-radius: 4px;
  text-align: left;
}

.ai-message .message-bubble {
  background-color: #e9e9eb;
  color: #333;
  border-bottom-left-radius: 4px;
  text-align: left;
}

.ai-name {
  font-size: 12px;
  color: #666;
  margin-bottom: 4px;
  font-weight: 500;
}

.message-content {
  font-size: 16px;
  line-height: 1.5;
  white-space: pre-wrap;
}

.message-time {
  font-size: 12px;
  opacity: 0.7;
  margin-top: 4px;
  text-align: right;
}

.typing-indicator-wrapper {
  display: flex;
  align-items: center;
  margin-bottom: 16px;
}

.typing-indicator {
  display: flex;
  gap: 4px;
  padding: 12px 16px;
  background-color: #e9e9eb;
  border-radius: 18px;
  margin-left: 44px;
}

.typing-indicator span {
  width: 8px;
  height: 8px;
  background-color: #999;
  border-radius: 50%;
  animation: typing 1.4s infinite;
}

.typing-indicator span:nth-child(2) {
  animation-delay: 0.2s;
}

.typing-indicator span:nth-child(3) {
  animation-delay: 0.4s;
}

@keyframes typing {
  0%, 60%, 100% {
    transform: translateY(0);
    opacity: 0.7;
  }
  30% {
    transform: translateY(-10px);
    opacity: 1;
  }
}

.chat-input-container {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  background-color: white;
  border-top: 1px solid #e0e0e0;
  z-index: 100;
  height: 90px;
  box-shadow: 0 -2px 10px rgba(0, 0, 0, 0.05);
}

.chat-input {
  display: flex;
  padding: 16px;
  height: 100%;
  box-sizing: border-box;
  align-items: flex-start;
  gap: 12px;
}

.input-box {
  flex-grow: 1;
  border: 1px solid #ddd;
  border-radius: 20px;
  padding: 10px 16px;
  font-size: 16px;
  resize: none;
  min-height: 40px;
  max-height: 58px;
  outline: none;
  transition: border-color 0.3s;
  overflow-y: auto;
  font-family: inherit;
}

.input-box:focus {
  border-color: #007bff;
}

.button-group {
  display: flex;
  gap: 8px;
  flex-direction: column;
}

.send-button, .clear-button {
  border: none;
  border-radius: 20px;
  padding: 0 20px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.3s;
  height: 28px;
  white-space: nowrap;
}

.send-button {
  background-color: #007bff;
  color: white;
}

.send-button:hover:not(:disabled) {
  background-color: #0069d9;
}

.clear-button {
  background-color: #f0f0f0;
  color: #666;
}

.clear-button:hover:not(:disabled) {
  background-color: #e0e0e0;
}

.send-button:disabled, .clear-button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

/* 代码块样式 */
:deep(.code-block) {
  margin: 8px 0;
  border-radius: 8px;
  overflow: hidden;
  background-color: #282c34;
}

:deep(.code-header) {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 12px;
  background-color: #21252b;
  border-bottom: 1px solid #181a1f;
}

:deep(.code-language) {
  color: #abb2bf;
  font-size: 12px;
  text-transform: uppercase;
}

:deep(.copy-code-btn) {
  background-color: #3e4451;
  color: #abb2bf;
  border: none;
  padding: 4px 12px;
  border-radius: 4px;
  font-size: 12px;
  cursor: pointer;
  transition: background-color 0.2s;
}

:deep(.copy-code-btn:hover) {
  background-color: #4e5561;
}

:deep(.code-block pre) {
  margin: 0;
  padding: 12px;
  overflow-x: auto;
  background-color: #282c34;
}

:deep(.code-block code) {
  color: #abb2bf;
  font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
  font-size: 14px;
  line-height: 1.5;
}

:deep(.inline-code) {
  background-color: #f4f4f4;
  color: #e83e8c;
  padding: 2px 6px;
  border-radius: 4px;
  font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
  font-size: 14px;
}

@media (max-width: 768px) {
  .message {
    max-width: 95%;
  }
  
  .message-content {
    font-size: 15px;
  }
  
  .chat-input {
    padding: 12px;
  }
  
  .input-box {
    padding: 8px 12px;
  }
  
  .send-button, .clear-button {
    padding: 0 15px;
    font-size: 13px;
  }
}

@media (max-width: 480px) {
  .avatar {
    width: 32px;
    height: 32px;
  }
  
  .message-bubble {
    padding: 10px;
  }
  
  .message-content {
    font-size: 14px;
  }
  
  .chat-input-container {
    height: 80px;
  }
  
  .chat-messages {
    bottom: 80px;
  }
}
</style> 