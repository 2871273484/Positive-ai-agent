<template>
  <div class="chat-layout">
    <!-- 顶部导航 -->
    <div class="chat-header">
      <div class="header-left">
        <a-button type="text" @click="$router.push('/')" class="back-btn">
          <LeftOutlined />
        </a-button>
        <span class="app-icon">{{ appIcon }}</span>
        <span class="app-name">{{ appName }}</span>
      </div>
      <a-tag :color="connectionStatus === 'connected' ? 'green' : connectionStatus === 'connecting' ? 'blue' : 'default'">
        {{ statusText }}
      </a-tag>
    </div>
    
    <!-- 聊天消息区域 -->
    <div class="chat-messages" ref="messagesRef">
      <div v-if="messages.length === 0" class="empty-state">
        <div class="empty-icon">{{ appIcon }}</div>
        <h3>{{ appName }}</h3>
        <p>{{ appDesc }}</p>
        <div class="quick-questions">
          <span class="quick-title">有什么我能帮你的吗？</span>
          <div class="quick-list">
            <a-tag 
              v-for="(q, i) in quickQuestions" 
              :key="i" 
              class="quick-tag"
              @click="sendQuickQuestion(q)"
            >
              {{ q }}
            </a-tag>
          </div>
        </div>
      </div>
      
      <template v-else>
        <div 
          v-for="(msg, index) in messages" 
          :key="index" 
          class="message-item"
          :class="{ 'user-message': msg.isUser, 'ai-message': !msg.isUser }"
        >
          <div class="message-avatar">
            <a-avatar v-if="msg.isUser" :size="36" class="user-avatar">我</a-avatar>
            <a-avatar v-else :size="36" class="ai-avatar">{{ appIcon }}</a-avatar>
          </div>
          <div class="message-content">
            <div class="message-bubble" v-html="formatMessage(msg.content)"></div>
            <div class="message-time">{{ formatTime(msg.time) }}</div>
          </div>
        </div>
        
        <div v-if="connectionStatus === 'connecting'" class="message-item ai-message">
          <div class="message-avatar">
            <a-avatar :size="36" class="ai-avatar">{{ appIcon }}</a-avatar>
          </div>
          <div class="message-content">
            <div class="message-bubble typing">
              <span class="dot"></span>
              <span class="dot"></span>
              <span class="dot"></span>
            </div>
          </div>
        </div>
      </template>
    </div>
    
    <!-- 底部输入区域 -->
    <div class="chat-input-area">
      <div class="input-wrapper">
        <a-textarea
          v-model:value="inputMessage"
          :placeholder="placeholder"
          :auto-size="{ minRows: 1, maxRows: 4 }"
          @pressEnter="handleEnter"
        />
        <a-button 
          type="primary" 
          shape="circle"
          :disabled="!inputMessage.trim() || connectionStatus === 'connecting'"
          @click="handleSend"
        >
          <SendOutlined />
        </a-button>
      </div>
      <div class="input-tips">按 Enter 发送，Shift + Enter 换行</div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, nextTick, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { LeftOutlined, SendOutlined } from '@ant-design/icons-vue'
import { Modal } from 'ant-design-vue'

const props = defineProps({
  appName: { type: String, default: 'AI助手' },
  appIcon: { type: String, default: '🤖' },
  appDesc: { type: String, default: '智能对话助手' },
  placeholder: { type: String, default: '请输入消息...' },
  quickQuestions: { type: Array, default: () => [] },
  connectionStatus: { type: String, default: 'disconnected' },
  messages: { type: Array, default: () => [] }
})

const emit = defineEmits(['send', 'newChat'])
const router = useRouter()

const inputMessage = ref('')
const messagesRef = ref(null)

// 检查是否已登录
const checkLogin = () => {
  const userInfo = localStorage.getItem('userInfo')
  return !!userInfo
}

const statusText = computed(() => {
  switch (props.connectionStatus) {
    case 'connecting': return '思考中...'
    case 'connected': return '已连接'
    case 'error': return '连接错误'
    default: return '就绪'
  }
})

const formatMessage = (content) => {
  if (!content) return ''
  
  let result = content
  
  // 处理 [PDF]...[/PDF] 格式的下载链接
  const pdfBlockRegex = /\[PDF\](.*?)\[\/PDF\]/g
  const pdfBlocks = []
  result = result.replace(pdfBlockRegex, (match, fileName) => {
    const placeholder = `__PDF_BLOCK_${pdfBlocks.length}__`
    const downloadUrl = `http://localhost:8080/api/ai/file/download/pdf/${encodeURIComponent(fileName.trim())}`
    pdfBlocks.push(`<a href="${downloadUrl}" target="_blank" class="file-download pdf-download">📄 下载 ${fileName.trim()}</a>`)
    return placeholder
  })
  
  // 处理 [MD]...[/MD] 格式的 Markdown 下载链接
  const mdBlockRegex = /\[MD\](.*?)\[\/MD\]/g
  const mdBlocks = []
  result = result.replace(mdBlockRegex, (match, fileName) => {
    const placeholder = `__MD_BLOCK_${mdBlocks.length}__`
    const downloadUrl = `http://localhost:8080/api/ai/file/download/${encodeURIComponent(fileName.trim())}`
    mdBlocks.push(`<a href="${downloadUrl}" target="_blank" class="file-download md-download">📝 下载 ${fileName.trim()}</a>`)
    return placeholder
  })
  
  // 处理 [WEBPAGE]...[/WEBPAGE] 格式的网页内容
  const webpageBlockRegex = /\[WEBPAGE\]([\s\S]*?)\[\/WEBPAGE\]/g
  const webpageBlocks = []
  result = result.replace(webpageBlockRegex, (match, htmlContent) => {
    const placeholder = `__WEBPAGE_BLOCK_${webpageBlocks.length}__`
    webpageBlocks.push(`<div class="webpage-preview"><iframe srcdoc="${htmlContent.replace(/"/g, '&quot;')}" sandbox="allow-same-origin" style="width: 100%; height: 400px; border: 1px solid #e8e8e8; border-radius: 8px;"></iframe></div>`)
    return placeholder
  })
  
  // 处理 [IMAGES]...[/IMAGES] 格式的图片
  const imageBlockRegex = /\[IMAGES\]([\s\S]*?)\[\/IMAGES\]/g
  const imageBlocks = []
  result = result.replace(imageBlockRegex, (match, imageData) => {
    console.log('解析图片数据，原始长度:', imageData.length)
    const lines = imageData.trim().split('\n')
    console.log('图片数据行数:', lines.length)
    const images = lines.filter(line => line.trim().startsWith('data:image'))
    console.log('有效图片数量:', images.length)
    
    if (images.length === 0) {
      console.log('未找到有效图片数据')
      return '<div class="no-images">未找到图片</div>'
    }
    
    const imageHtml = images.map((base64, idx) => {
      console.log(`图片 ${idx + 1} Base64长度:`, base64.trim().length)
      return `<div class="image-item"><img src="${base64.trim()}" class="chat-image" onclick="window.open(this.src, '_blank')" /></div>`
    }).join('')
    
    const placeholder = `__IMAGE_BLOCK_${imageBlocks.length}__`
    imageBlocks.push(`<div class="image-gallery">${imageHtml}</div>`)
    return placeholder
  })
  
  // 处理图片保存路径信息
  const savedPathRegex = /图片已保存到本地:\n((?:\s+[^\n]+\n?)+)/g
  result = result.replace(savedPathRegex, (match, paths) => {
    const pathList = paths.trim().split('\n').map(p => p.trim()).filter(p => p)
    const pathHtml = pathList.map(p => `<div class="saved-path-item">${p}</div>`).join('')
    return `<div class="saved-paths"><div class="saved-paths-title">图片已保存到本地:</div>${pathHtml}</div>`
  })
  
  // 处理 Markdown 表格
  const tableBlocks = []
  const tableRegex = /(\|[^\n]+\|\n\|[-:\s|]+\|\n(?:\|[^\n]+\|\n?)+)/g
  result = result.replace(tableRegex, (match) => {
    const placeholder = `__TABLE_BLOCK_${tableBlocks.length}__`
    const rows = match.trim().split('\n')
    let tableHtml = '<table class="md-table">'
    
    rows.forEach((row, index) => {
      if (index === 1) return // 跳过分隔行
      const cells = row.split('|').filter(cell => cell.trim())
      const tag = index === 0 ? 'th' : 'td'
      tableHtml += '<tr>'
      cells.forEach(cell => {
        tableHtml += `<${tag}>${cell.trim()}</${tag}>`
      })
      tableHtml += '</tr>'
    })
    
    tableHtml += '</table>'
    tableBlocks.push(tableHtml)
    return placeholder
  })
  
  // 处理 **粗体**
  result = result.replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>')
  
  // HTML 转义和换行处理（保留已处理的 HTML 标签）
  result = result.replace(/\n/g, '<br>')
  
  // 还原所有特殊块
  pdfBlocks.forEach((block, index) => {
    result = result.replace(`__PDF_BLOCK_${index}__`, block)
  })
  mdBlocks.forEach((block, index) => {
    result = result.replace(`__MD_BLOCK_${index}__`, block)
  })
  webpageBlocks.forEach((block, index) => {
    result = result.replace(`__WEBPAGE_BLOCK_${index}__`, block)
  })
  imageBlocks.forEach((block, index) => {
    result = result.replace(`__IMAGE_BLOCK_${index}__`, block)
  })
  tableBlocks.forEach((block, index) => {
    result = result.replace(`__TABLE_BLOCK_${index}__`, block)
  })
  
  return result
}

const formatTime = (timestamp) => {
  if (!timestamp) return ''
  return new Date(timestamp).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

const handleEnter = (e) => {
  if (e.shiftKey) return
  e.preventDefault()
  handleSend()
}

const handleSend = () => {
  if (!inputMessage.value.trim()) return
  
  // 检查登录状态
  if (!checkLogin()) {
    Modal.confirm({
      title: '未登录',
      content: '您未登录，请先登录才能使用',
      okText: '去登录',
      cancelText: '取消',
      onOk: () => {
        router.push('/login')
      }
    })
    return
  }
  
  emit('send', inputMessage.value)
  inputMessage.value = ''
}

const sendQuickQuestion = (question) => {
  // 检查登录状态
  if (!checkLogin()) {
    Modal.confirm({
      title: '未登录',
      content: '您未登录，请先登录才能使用',
      okText: '去登录',
      cancelText: '取消',
      onOk: () => {
        router.push('/login')
      }
    })
    return
  }
  
  inputMessage.value = question
  handleSend()
}

const scrollToBottom = async () => {
  await nextTick()
  if (messagesRef.value) {
    messagesRef.value.scrollTop = messagesRef.value.scrollHeight
  }
}

watch(() => props.messages.length, scrollToBottom)
watch(() => props.messages.map(m => m.content).join(''), scrollToBottom)

onMounted(scrollToBottom)
</script>

<style scoped>
.chat-layout {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: #fff;
}

.chat-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 20px;
  border-bottom: 1px solid #f0f0f0;
  background: #fff;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.back-btn {
  color: #666;
}

.app-icon {
  font-size: 24px;
}

.app-name {
  font-size: 18px;
  font-weight: 600;
  color: #333;
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 24px;
  background: #fff;
}

.empty-state {
  text-align: center;
  padding: 60px 20px;
}

.empty-icon {
  font-size: 64px;
  margin-bottom: 16px;
}

.empty-state h3 {
  font-size: 24px;
  margin-bottom: 8px;
  color: #333;
}

.empty-state p {
  color: #8c8c8c;
  margin-bottom: 24px;
}

.quick-questions {
  max-width: 500px;
  margin: 0 auto;
}

.quick-title {
  display: block;
  margin-bottom: 12px;
  color: #8c8c8c;
}

.quick-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: center;
}

.quick-tag {
  cursor: pointer;
  padding: 6px 12px;
  border-radius: 16px;
}

.quick-tag:hover {
  color: #1890ff;
  border-color: #1890ff;
}

.message-item {
  display: flex;
  gap: 12px;
  margin-bottom: 24px;
}

.message-item.user-message {
  flex-direction: row-reverse;
}

.message-item.user-message .message-avatar {
  display: none;
}

.user-avatar {
  background: linear-gradient(135deg, #1890ff, #36cfc9);
}

.ai-avatar {
  background: #fff;
  font-size: 18px;
  border: 1px solid #e8e8e8;
}

.message-content {
  max-width: 70%;
}

.message-bubble {
  padding: 12px 16px;
  border-radius: 12px;
  line-height: 1.6;
  word-break: break-word;
}

.user-message .message-bubble {
  background: #fff;
  color: #333;
  border-radius: 12px;
  font-size: 16px;
  border: 1px solid #e8e8e8;
}

.ai-message .message-bubble {
  background: #fff;
  color: #333;
  border-bottom-left-radius: 4px;
  border: 1px solid #e8e8e8;
  font-family: "Microsoft YaHei", "SimHei", "Heiti SC", sans-serif;
}

.message-time {
  font-size: 12px;
  color: #8c8c8c;
  margin-top: 4px;
  text-align: right;
}

.user-message .message-time {
  text-align: left;
}

.typing {
  display: flex;
  gap: 4px;
  padding: 16px 20px;
}

.typing .dot {
  width: 8px;
  height: 8px;
  background: #8c8c8c;
  border-radius: 50%;
  animation: typing 1.4s infinite;
}

.typing .dot:nth-child(2) { animation-delay: 0.2s; }
.typing .dot:nth-child(3) { animation-delay: 0.4s; }

@keyframes typing {
  0%, 60%, 100% { transform: translateY(0); }
  30% { transform: translateY(-8px); }
}

.chat-input-area {
  padding: 16px 24px;
  border-top: 1px solid #f0f0f0;
  background: #fff;
}

.input-wrapper {
  display: flex;
  gap: 12px;
  align-items: flex-end;
  background: #fff;
  border-radius: 12px;
  padding: 8px 12px;
  border: 1px solid #e8e8e8;
}

.input-wrapper :deep(.ant-input) {
  border: none;
  background: transparent;
  box-shadow: none;
  resize: none;
}

.input-wrapper :deep(.ant-input:focus) {
  box-shadow: none;
}

.input-tips {
  text-align: center;
  font-size: 12px;
  color: #8c8c8c;
  margin-top: 8px;
}

/* 图片画廊样式 - 三张一排 */
.message-bubble :deep(.image-gallery) {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
  margin: 12px 0;
}

.message-bubble :deep(.image-item) {
  aspect-ratio: 1;
  overflow: hidden;
  border-radius: 8px;
  background: #fff;
  border: 1px solid #e8e8e8;
}

.message-bubble :deep(.chat-image) {
  width: 100%;
  height: 100%;
  object-fit: cover;
  cursor: pointer;
  transition: transform 0.2s;
}

.message-bubble :deep(.chat-image:hover) {
  transform: scale(1.02);
}

/* 文件下载按钮样式 */
.message-bubble :deep(.file-download) {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 10px 20px;
  border-radius: 8px;
  text-decoration: none;
  font-weight: 500;
  margin: 8px 4px;
  transition: all 0.2s;
}

.message-bubble :deep(.pdf-download) {
  background: linear-gradient(135deg, #ff6b6b, #ee5a5a);
  color: white;
}

.message-bubble :deep(.pdf-download:hover) {
  background: linear-gradient(135deg, #ff5252, #e53935);
  transform: translateY(-1px);
}

.message-bubble :deep(.md-download) {
  background: linear-gradient(135deg, #52c41a, #389e0d);
  color: white;
}

.message-bubble :deep(.md-download:hover) {
  background: linear-gradient(135deg, #45a049, #2e7d32);
  transform: translateY(-1px);
}

/* 网页预览样式 */
.message-bubble :deep(.webpage-preview) {
  margin: 12px 0;
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
}

.message-bubble :deep(.webpage-preview iframe) {
  display: block;
}

/* Markdown 表格样式 */
.message-bubble :deep(.md-table) {
  width: 100%;
  border-collapse: collapse;
  margin: 16px 0;
  font-size: 14px;
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 1px 3px rgba(0,0,0,0.1);
}

.message-bubble :deep(.md-table th) {
  background: linear-gradient(135deg, #667eea, #764ba2);
  color: white;
  padding: 12px 16px;
  text-align: left;
  font-weight: 600;
}

.message-bubble :deep(.md-table td) {
  padding: 10px 16px;
  border-bottom: 1px solid #f0f0f0;
  background: #fff;
}

.message-bubble :deep(.md-table tr:last-child td) {
  border-bottom: none;
}

.message-bubble :deep(.md-table tr:hover td) {
  background: #f9f9ff;
}

/* 粗体样式 */
.message-bubble :deep(strong) {
  color: #333;
  font-weight: 600;
}

/* 网页搜索内容样式 - 段落首行缩进，左对齐 */
.message-bubble {
  text-align: left;
  white-space: pre-wrap;
}

/* 搜索结果文章样式 */
.message-bubble :deep(.search-content) {
  text-align: justify;
  line-height: 1.8;
}

.message-bubble :deep(.search-content p) {
  text-indent: 2em;
  margin: 0;
  padding: 0;
  text-align: left;
}

/* 图片保存路径样式 */
.message-bubble :deep(.saved-paths) {
  margin-top: 12px;
  padding: 10px 14px;
  background: #f6ffed;
  border: 1px solid #b7eb8f;
  border-radius: 6px;
  font-size: 13px;
}

.message-bubble :deep(.saved-paths-title) {
  color: #52c41a;
  font-weight: 500;
  margin-bottom: 6px;
}

.message-bubble :deep(.saved-path-item) {
  color: #666;
  font-family: monospace;
  font-size: 12px;
  padding: 2px 0;
}
</style>
