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
      <!-- 分析类型选择器 -->
      <div v-if="supportsImageUpload" class="analysis-type-selector">
        <span class="selector-label">分析类型：</span>
        <a-select
          v-model:value="selectedAnalysisType"
          class="analysis-type-select"
          @change="handleAnalysisTypeChange"
        >
          <a-select-option 
            v-for="(name, value) in analysisTypes" 
            :key="value" 
            :value="value"
          >
            {{ name }}
          </a-select-option>
        </a-select>
      </div>
      
      <!-- 图片上传按钮 -->
      <div v-if="supportsImageUpload" class="upload-container">
        <input 
          ref="fileInputRef" 
          type="file" 
          accept="image/*" 
          style="display: none"
          @change="handleFileChange"
        />
        <a-button 
          type="default" 
          shape="circle"
          @click="triggerFileInput"
          :disabled="connectionStatus === 'connecting'"
        >
          📷
        </a-button>
        <span class="upload-tip">上传图片进行分析</span>
      </div>
      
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
          :disabled="(!inputMessage.trim() && !pendingFile) || connectionStatus === 'connecting'"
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
import { Modal, message } from 'ant-design-vue'

const props = defineProps({
  appName: { type: String, default: 'AI助手' },
  appIcon: { type: String, default: '🤖' },
  appDesc: { type: String, default: '智能对话助手' },
  placeholder: { type: String, default: '请输入消息...' },
  quickQuestions: { type: Array, default: () => [] },
  connectionStatus: { type: String, default: 'disconnected' },
  messages: { type: Array, default: () => [] },
  supportsImageUpload: { type: Boolean, default: false },
  analysisTypes: { type: Object, default: () => ({}) }
})

const emit = defineEmits(['send', 'newChat', 'image-upload', 'analysis-type-change'])
const router = useRouter()

const inputMessage = ref('')
const messagesRef = ref(null)
const fileInputRef = ref(null)
const selectedAnalysisType = ref(Object.keys(props.analysisTypes)[0] || 'scene_description')
const pendingFile = ref(null)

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
    const lines = imageData.trim().split('\n')
    const images = lines.filter(line => line.trim().startsWith('data:image'))
    
    if (images.length === 0) {
      return '<div class="no-images">未找到图片</div>'
    }
    
    const imageHtml = images.map((base64) => {
      return `<div class="image-item"><img src="${base64.trim()}" class="chat-image" onclick="window.open(this.src, '_blank')" /></div>`
    }).join('')
    
    const placeholder = `__IMAGE_BLOCK_${imageBlocks.length}__`
    imageBlocks.push(`<div class="image-gallery">${imageHtml}</div>`)
    return placeholder
  })
  
  // 处理代码块 ```language ... ``` (支持多行)
  const codeBlocks = []
  
  // 代码语法高亮
  const highlightCode = (code, lang) => {
    let highlighted = code
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
    
    // 在注释前添加换行
    highlighted = highlighted.replace(/([^\n\s])(\/\/|#(?!\[)|--\s|\/\*)/g, '$1\n$2')
    
    // 保存字符串，避免被其他规则影响
    const strings = []
    highlighted = highlighted.replace(/"([^"\\]|\\.)*"/g, (match) => {
      strings.push(`<span class="hl-string">${match}</span>`)
      return `__STRING_${strings.length - 1}__`
    })
    
    // 保存注释
    const comments = []
    // 单行注释 //
    highlighted = highlighted.replace(/(\/\/[^\n]*)/g, (match) => {
      comments.push(`<span class="hl-comment">${match}</span>`)
      return `__COMMENT_${comments.length - 1}__`
    })
    // 多行注释 /* */
    highlighted = highlighted.replace(/(\/\*[\s\S]*?\*\/)/g, (match) => {
      comments.push(`<span class="hl-comment">${match}</span>`)
      return `__COMMENT_${comments.length - 1}__`
    })
    // Python/Shell 注释 #
    highlighted = highlighted.replace(/(#[^\n]*)/g, (match) => {
      comments.push(`<span class="hl-comment">${match}</span>`)
      return `__COMMENT_${comments.length - 1}__`
    })
    
    // Java/JavaScript 关键字
    const keywords = ['public', 'private', 'protected', 'static', 'final', 'class', 'interface', 'extends', 'implements', 'new', 'return', 'if', 'else', 'for', 'while', 'do', 'switch', 'case', 'break', 'continue', 'try', 'catch', 'finally', 'throw', 'throws', 'void', 'int', 'long', 'double', 'float', 'boolean', 'char', 'byte', 'short', 'null', 'true', 'false', 'this', 'super', 'import', 'package', 'const', 'let', 'var', 'function', 'async', 'await', 'export', 'default', 'from']
    keywords.forEach(kw => {
      const regex = new RegExp(`\\b(${kw})\\b`, 'g')
      highlighted = highlighted.replace(regex, '<span class="hl-keyword">$1</span>')
    })
    
    // 类名（大写开头的单词）
    highlighted = highlighted.replace(/\b([A-Z][a-zA-Z0-9_]*)\b/g, '<span class="hl-class">$1</span>')
    
    // 方法名（后面跟着括号的单词）
    highlighted = highlighted.replace(/\b([a-z][a-zA-Z0-9_]*)\s*\(/g, '<span class="hl-method">$1</span>(')
    
    // 数字
    highlighted = highlighted.replace(/\b(\d+\.?\d*)\b/g, '<span class="hl-number">$1</span>')
    
    // 注解 @xxx
    highlighted = highlighted.replace(/(@\w+)/g, '<span class="hl-annotation">$1</span>')
    
    // 还原字符串
    strings.forEach((str, i) => {
      highlighted = highlighted.replace(`__STRING_${i}__`, str)
    })
    
    // 还原注释
    comments.forEach((comment, i) => {
      highlighted = highlighted.replace(`__COMMENT_${i}__`, comment)
    })
    
    return highlighted
  }
  
  // 匹配完整的代码块
  result = result.replace(/```(\w*)\s*\n([\s\S]*?)\n```/g, (match, lang, code) => {
    const placeholder = `__CODE_BLOCK_${codeBlocks.length}__`
    const langLabel = lang ? `<span class="code-lang">${lang}</span>` : ''
    const formattedCode = highlightCode(code, lang)
    codeBlocks.push(`<div class="code-block">${langLabel}<pre><code>${formattedCode}</code></pre></div>`)
    return placeholder
  })
  
  // 再次尝试匹配没有换行的代码块
  result = result.replace(/```(\w*)([\s\S]*?)```/g, (match, lang, code) => {
    const placeholder = `__CODE_BLOCK_${codeBlocks.length}__`
    const langLabel = lang ? `<span class="code-lang">${lang}</span>` : ''
    const formattedCode = highlightCode(code.trim(), lang)
    codeBlocks.push(`<div class="code-block">${langLabel}<pre><code>${formattedCode}</code></pre></div>`)
    return placeholder
  })
  
  // 处理未闭合的代码块（流式传输中）
  const unclosedCodeMatch = result.match(/```(\w*)\s*\n?([\s\S]*)$/)
  if (unclosedCodeMatch && !result.includes('__CODE_BLOCK_')) {
    const lang = unclosedCodeMatch[1]
    const code = unclosedCodeMatch[2]
    const langLabel = lang ? `<span class="code-lang">${lang}</span>` : ''
    const formattedCode = highlightCode(code, lang)
    const placeholder = `__CODE_BLOCK_${codeBlocks.length}__`
    codeBlocks.push(`<div class="code-block">${langLabel}<pre><code>${formattedCode}</code></pre></div>`)
    result = result.replace(/```(\w*)\s*\n?([\s\S]*)$/, placeholder)
  }
  
  // 处理行内代码 `code`
  const inlineCodeBlocks = []
  result = result.replace(/`([^`\n]+)`/g, (match, code) => {
    const placeholder = `__INLINE_CODE_${inlineCodeBlocks.length}__`
    inlineCodeBlocks.push(`<code class="inline-code">${code.replace(/</g, '&lt;').replace(/>/g, '&gt;')}</code>`)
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
  
  // 处理标题 ### 标题
  result = result.replace(/^#### (.+)$/gm, '<h4 class="md-h4">$1</h4>')
  result = result.replace(/^### (.+)$/gm, '<h3 class="md-h3">$1</h3>')
  result = result.replace(/^## (.+)$/gm, '<h2 class="md-h2">$1</h2>')
  result = result.replace(/^# (.+)$/gm, '<h1 class="md-h1">$1</h1>')
  
  // 处理带emoji的标题格式（如：👋 友好开场、✅ 步骤 1:）
  result = result.replace(/^([\u{1F300}-\u{1F9FF}]|[\u{2600}-\u{26FF}]|[\u{2700}-\u{27BF}]|✅|❌|⚠️|💡|📌|🔥|⭐|🎯|📝|🚀|💻|🔧|📦|🎨|🌟)\s*(.+)$/gmu, '<div class="emoji-title"><span class="emoji">$1</span><span class="title-text">$2</span></div>')
  
  // 处理有序列表（数字列表）
  result = result.replace(/^(\d+)\.\s+(.+)$/gm, '<div class="list-item ordered"><span class="list-number">$1.</span><span class="list-content">$2</span></div>')
  
  // 处理 •关键词：格式（优先处理，因为这是新的标准格式）
  // 匹配格式：•关键词：内容（支持中文冒号和英文冒号，关键词和内容之间可以有空格）
  result = result.replace(/^•\s*([^：:\n]+?)\s*[：:]\s*(.+)$/gm, (match, keyword, content) => {
    // HTML转义函数
    const escapeHtml = (text) => {
      if (!text) return ''
      return String(text)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;')
    }
    const escapedKeyword = escapeHtml(keyword.trim())
    const escapedContent = escapeHtml(content.trim())
    return `<div class="list-item keyword-item"><span class="list-bullet">•</span><span class="keyword-label">${escapedKeyword}</span><span class="keyword-colon">：</span><span class="list-content">${escapedContent}</span></div>`
  })
  
  // 处理无序列表（- 或 * 开头）
  result = result.replace(/^[-*]\s+(.+)$/gm, '<div class="list-item unordered"><span class="list-bullet">•</span><span class="list-content">$1</span></div>')
  
  // 处理单独的 • 开头的列表（不包含冒号的）
  result = result.replace(/^•\s*([^：:]+)$/gm, '<div class="list-item unordered"><span class="list-bullet">•</span><span class="list-content">$1</span></div>')
  
  // 处理带checkbox的列表 ✅ 或 ☑️
  result = result.replace(/^(✅|☑️|✔️)\s*(.+)$/gm, '<div class="list-item checkbox checked"><span class="checkbox-icon">$1</span><span class="list-content">$2</span></div>')
  
  // 处理 **粗体**（关键词格式：**关键词**：）
  // 先处理带冒号的粗体关键词格式
  result = result.replace(/\*\*([^*:]+)\*\*：/g, '<strong class="keyword-label">$1</strong>：')
  // 再处理其他粗体
  result = result.replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>')
  
  // 处理 *斜体*
  result = result.replace(/\*([^*]+)\*/g, '<em>$1</em>')
  
  // 处理分隔线 ---
  result = result.replace(/^---$/gm, '<hr class="md-hr">')
  
  // 处理引用 > 内容
  result = result.replace(/^>\s*(.+)$/gm, '<blockquote class="md-quote">$1</blockquote>')
  
  // HTML 转义和换行处理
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
  codeBlocks.forEach((block, index) => {
    result = result.replace(`__CODE_BLOCK_${index}__`, block)
  })
  inlineCodeBlocks.forEach((block, index) => {
    result = result.replace(`__INLINE_CODE_${index}__`, block)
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
  if (!inputMessage.value.trim() && !pendingFile.value) return
  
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
  
  if (pendingFile.value) {
    // 如果有待上传的文件，先上传文件
    emit('image-upload', pendingFile.value, inputMessage.value)
    pendingFile.value = null
  } else {
    // 否则发送普通消息
    emit('send', inputMessage.value)
  }
  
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

const triggerFileInput = () => {
  if (fileInputRef.value) {
    fileInputRef.value.click()
  }
}

const handleFileChange = (e) => {
  const file = e.target.files[0]
  if (!file) return
  
  // 检查文件类型
  if (!file.type.startsWith('image/')) {
    message.error('只支持上传图片文件')
    e.target.value = '' // 清空输入
    return
  }
  
  // 检查文件大小 (10MB)
  const maxSize = 10 * 1024 * 1024
  if (file.size > maxSize) {
    message.error('图片大小不能超过10MB')
    e.target.value = '' // 清空输入
    return
  }
  
  // 保存待上传的文件
  pendingFile.value = file
  
  // 显示提示信息
  if (inputMessage.value.trim()) {
    message.success(`已选择图片: ${file.name}，点击发送按钮开始分析`)
  } else {
    message.success(`已选择图片: ${file.name}，可以添加描述或直接分析`)
  }
}

const handleAnalysisTypeChange = (value) => {
  selectedAnalysisType.value = value
  emit('analysis-type-change', value)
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
  color: #02090b;
  border-color: #ffffff;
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
  font-weight: normal;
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
  display: flex;
  flex-direction: column;
  gap: 12px;
}

/* 分析类型选择器样式 */
.analysis-type-selector {
  display: flex;
  align-items: center;
  gap: 8px;
}

.selector-label {
  font-size: 14px;
  color: #666;
}

.analysis-type-select {
  flex: 1;
  max-width: 200px;
}

/* 图片上传容器样式 */
.upload-container {
  display: flex;
  align-items: center;
  gap: 8px;
}

.upload-tip {
  font-size: 13px;
  color: #8c8c8c;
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
  font-weight: 700;
  display: inline;
}

/* 关键词标签样式（**关键词**：格式） */
.message-bubble :deep(strong.keyword-label) {
  color: #02090b;
  font-weight: 700;
  display: block;
  padding: 2px 4px;
  background: #ffffff;
  border-radius: 4px;
  margin: 4px 0;
  width: fit-content;
}

/* 斜体样式 */
.message-bubble :deep(em) {
  font-style: italic;
  color: #555;
  display: inline;
  font-weight: normal;
}

/* 普通文本样式 */
.message-bubble :deep(span),
.message-bubble :deep(div:not(.code-block):not(.image-gallery):not(.saved-paths):not(.list-item):not(.emoji-title)) {
  font-weight: normal;
}

/* 标题样式 */
.message-bubble :deep(.md-h1) {
  font-size: 24px;
  font-weight: 700;
  color: #1a1a1a;
  margin: 20px 0 12px 0;
  padding-bottom: 8px;
  border-bottom: 2px solid #e8e8e8;
}

.message-bubble :deep(.md-h2) {
  font-size: 20px;
  font-weight: 600;
  color: #1a1a1a;
  margin: 18px 0 10px 0;
}

.message-bubble :deep(.md-h3) {
  font-size: 17px;
  font-weight: 600;
  color: #333;
  margin: 16px 0 8px 0;
}

.message-bubble :deep(.md-h4) {
  font-size: 15px;
  font-weight: 600;
  color: #444;
  margin: 14px 0 6px 0;
}

/* Emoji标题样式 */
.message-bubble :deep(.emoji-title) {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: #333;
  margin: 16px 0 8px 0;
}

.message-bubble :deep(.emoji-title .emoji) {
  font-size: 18px;
}

/* 列表样式 */
.message-bubble :deep(.list-item) {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin: 6px 0;
  line-height: 1.6;
}

.message-bubble :deep(.list-item.ordered .list-number) {
  color: #666;
  font-weight: 500;
  min-width: 20px;
}

.message-bubble :deep(.list-item.unordered .list-bullet) {
  color: #999;
  font-size: 8px;
  margin-top: 6px;
}

.message-bubble :deep(.list-item.checkbox .checkbox-icon) {
  color: #52c41a;
}

/* 关键词列表项样式（•关键词：格式） */
.message-bubble :deep(.list-item.keyword-item) {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin: 8px 0;
  line-height: 1.8;
  padding: 4px 0;
}

.message-bubble :deep(.list-item.keyword-item .list-bullet) {
  color: #1890ff;
  font-size: 16px;
  font-weight: 600;
  margin-top: 2px;
  flex-shrink: 0;
}

.message-bubble :deep(.list-item.keyword-item .keyword-label) {
  color: #1890ff;
  font-weight: 700;
  font-size: 15px;
  padding: 2px 6px;
  background: #f0f7ff;
  border-radius: 4px;
  flex-shrink: 0;
}

.message-bubble :deep(.list-item.keyword-item .keyword-colon) {
  color: #333;
  font-weight: 500;
  flex-shrink: 0;
}

.message-bubble :deep(.list-item.keyword-item .list-content) {
  color: #333;
  flex: 1;
  line-height: 1.8;
}

/* 列表项目符号加粗标题样式（• 标题：格式） */
.message-bubble :deep(.bullet-point-title) {
  color: #333;
  font-weight: 700;
  display: inline-block;
  margin: 4px 0;
}

.message-bubble :deep(.bullet-point-title)::before {
  content: "• ";
  color: #666;
  font-weight: normal;
  margin-right: 4px;
}

/* 关键词标签样式（**关键词**：格式）- 与项目符号同行的版本 */
.message-bubble :deep(strong.keyword-label-inline) {
  color: #02090b;
  font-weight: 700;
  display: inline-block;
  padding: 2px 4px;
  background: #ffffff;
  border-radius: 4px;
  margin-right: 4px;
  vertical-align: baseline;
}

/* 带有项目符号的关键词标签容器 */
.message-bubble :deep(.keyword-with-bullet) {
  display: inline-flex;
  align-items: center;
  margin: 4px 0;
}

.message-bubble :deep(.keyword-with-bullet)::before {
  content: "• ";
  color: #666;
  font-weight: normal;
  margin-right: 4px;
}

.message-bubble :deep(.list-content) {
  flex: 1;
}

/* 代码块样式 */
.message-bubble :deep(.code-block) {
  position: relative;
  margin: 12px 0;
  border-radius: 8px;
  overflow: hidden;
  background: #f8f9fa;
  border: 1px solid #e1e4e8;
}

.message-bubble :deep(.code-block .code-lang) {
  display: none;
}

.message-bubble :deep(.code-block pre) {
  margin: 0;
  padding: 16px;
  overflow-x: auto;
  background: transparent;
}

.message-bubble :deep(.code-block code) {
  font-family: 'SFMono-Regular', 'Consolas', 'Liberation Mono', 'Menlo', monospace;
  font-size: 13px;
  line-height: 1.6;
  color: #24292e;
  display: block;
  white-space: pre;
  word-wrap: normal;
  tab-size: 4;
  font-weight: normal;
}

/* 行内代码样式 */
.message-bubble :deep(.inline-code) {
  background: #f5f5f5;
  color: #e83e8c;
  padding: 2px 6px;
  border-radius: 4px;
  font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
  font-size: 13px;
}

/* 代码语法高亮样式 */
.message-bubble :deep(.hl-keyword) {
  color: #af00db;
  font-weight: normal;
}

.message-bubble :deep(.hl-class) {
  color: #267f99;
  font-weight: normal;
}

.message-bubble :deep(.hl-method) {
  color: #795e26;
  font-weight: normal;
}

.message-bubble :deep(.hl-string) {
  color: #a31515;
  font-weight: normal;
}

.message-bubble :deep(.hl-comment) {
  color: #008000;
  font-style: italic;
  font-weight: normal;
}

.message-bubble :deep(.hl-number) {
  color: #098658;
  font-weight: normal;
}

.message-bubble :deep(.hl-annotation) {
  color: #808000;
  font-weight: normal;
}

/* 引用样式 */
.message-bubble :deep(.md-quote) {
  border-left: 4px solid #7b68ee;
  padding: 8px 16px;
  margin: 12px 0;
  background: #f9f9ff;
  color: #555;
  font-style: italic;
}

/* 分隔线样式 */
.message-bubble :deep(.md-hr) {
  border: none;
  border-top: 1px solid #e8e8e8;
  margin: 16px 0;
}

/* 网页搜索内容样式 */
.message-bubble {
  text-align: left;
}

.message-bubble :deep(br) {
  display: block;
  content: "";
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
