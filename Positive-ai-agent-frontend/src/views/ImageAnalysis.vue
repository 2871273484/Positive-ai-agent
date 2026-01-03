<template>
  <div class="image-analysis-container">
    <!-- Header -->
    <div class="header">
      <div class="header-left" @click="goBack">
        <ArrowLeftOutlined class="back-icon" />
        <span class="back-text">返回首页</span>
      </div>
      <div class="header-center">
        <span class="app-icon">🖼️</span>
        <h1 class="app-title">图片分析</h1>
      </div>
      <div class="header-right">
        <a-button type="primary" @click="resetAnalysis" :disabled="analyzing">
          <ReloadOutlined /> 重新分析
        </a-button>
      </div>
    </div>

    <!-- Main Content -->
    <div class="main-content">
      <!-- Upload Area -->
      <div class="upload-section" v-if="!imagePreview">
        <a-upload-dragger name="image" :multiple="false" :before-upload="beforeUpload" :show-upload-list="false"
                          accept="image/jpeg,image/jpg,image/png,image/gif,image/webp">
          <p class="ant-upload-drag-icon">
            <InboxOutlined style="color: #4cc3ff" />
          </p>
          <p class="ant-upload-text">点击或拖拽图片到此处上传</p>
          <p class="ant-upload-hint">
            支持 JPG、PNG、GIF、WEBP 格式，文件大小不超过 10MB
          </p>
        </a-upload-dragger>
      </div>

      <!-- Image Preview and Analysis Area -->
      <div class="analysis-section" v-else>
        <div class="content-wrapper">
          <!-- Image Preview -->
          <div class="image-preview-panel">
            <div class="preview-header">
              <span class="preview-title">上传的图片</span>
              <a-button size="small" @click="removeImage" :disabled="analyzing">
                <DeleteOutlined /> 删除图片
              </a-button>
            </div>
            <div class="preview-image-wrapper">
              <img :src="imagePreview" alt="上传的图片" class="preview-image" />
            </div>
            <div class="image-info">
              <span>文件名: {{ imageName }}</span>
              <span>大小: {{ formatFileSize(imageSize) }}</span>
            </div>
          </div>

          <!-- Analysis Result -->
          <div class="analysis-result-panel">
            <div class="result-header">
              <span class="result-title">分析结果</span>
              <a-tag v-if="analyzing" color="processing">
                <SyncOutlined spin /> 识别中...
              </a-tag>
              <a-tag v-else-if="analysisResult" color="success">
                <CheckCircleOutlined /> 识别完成
              </a-tag>
            </div>

           <!-- Prompt Input -->
            <div class="prompt-section" v-if="!analyzing && !analysisResult">
              <a-textarea v-model:value="userPrompt" placeholder="输入你的问题或分析需求（可选，默认为：请详细分析这张图片的内容）"
                          :rows="3" class="prompt-input" />
              <a-button type="primary" size="large" @click="startAnalysis" :loading="analyzing"
                        class="analyze-button">
                <ChatLayout @send="handleSend"> <ThunderboltOutlined /> 开始分析</ChatLayout>
              </a-button>
            </div>

            <!-- Analysis Result Display using ChatLayout's formatMessage function -->
            <div class="result-content" v-if="analysisResult || analyzing">
              <div class="message-bubble" v-html="formattedResult"></div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
  />
</template>

<script setup>
import { ref, computed, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { message, Modal } from 'ant-design-vue'
import {
  ArrowLeftOutlined,
  InboxOutlined,
  DeleteOutlined,
  SyncOutlined,
  CheckCircleOutlined,
  ThunderboltOutlined,
  ReloadOutlined
} from '@ant-design/icons-vue'
import {chatWithLoveApp} from "@/api/index.js";
import * as sseConnection from "element-plus/es/components/notification/src/notify";

const router = useRouter()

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
};
// State variables
const imageFile = ref(null)
const imagePreview = ref('')
const imageName = ref('')
const imageSize = ref(0)
const userPrompt = ref('')
const analyzing = ref(false)
const analysisResult = ref('')
let fetchController = null
// 新增：连接状态（可选，用于扩展）
const connectionStatus = ref('normal')

// 封装错误处理回调（复用你提供的onError逻辑）
const handleRequestError = (error) => {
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
      content: error.message || '图片分析请求失败，请稍后重试'
    })
  }
}

// Function to format message content (from ChatLayout component)
const formatMessage = (content) => {
  if (!content) return ''

  let result = content

  // 处理标题
  result = result.replace(/^#### (.+)$/gm, '<h4 class="md-h4">$1</h4>')
  result = result.replace(/^### (.+)$/gm, '<h3 class="md-h3">$1</h3>')
  result = result.replace(/^## (.+)$/gm, '<h2 class="md-h2">$1</h2>')
  result = result.replace(/^# (.+)$/gm, '<h1 class="md-h1">$1</h1>')

  // 处理列表
  result = result.replace(/^•\s*([^：:\n]+?)\s*[：:]\s*(.+)$/gm, '<div class="list-item keyword-item"><span class="list-bullet">•</span><span class="keyword-label">$1</span><span class="keyword-colon">：</span><span class="list-content">$2</span></div>')
  result = result.replace(/^[-*]\s+(.+)$/gm, '<div class="list-item unordered"><span class="list-bullet">•</span><span class="list-content">$1</span></div>')

  // 处理粗体和斜体
  result = result.replace(/\*\*([^*:]*)\*\*：/g, '<strong class="keyword-label">$1</strong>：')
  result = result.replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>')
  result = result.replace(/\*([^*]+)\*/g, '<em>$1</em>')

  // 处理分隔线和引用
  result = result.replace(/^---$/gm, '<hr class="md-hr">')
  result = result.replace(/^>\s*(.+)$/gm, '<blockquote class="md-quote">$1</blockquote>')

  // 换行处理
  result = result.replace(/\n/g, '<br>')

  return result
}

// Computed formatted result
const formattedResult = computed(() => {
  if (!analysisResult.value && !analyzing.value) return ''

  const content = analysisResult.value || '正在分析中，请稍候...'
  return formatMessage(content)
})

// Go back to home
const goBack = () => {
  router.push('/home')
}

// Format file size
const formatFileSize = (bytes) => {
  if (bytes === 0) return '0 Bytes'
  const k = 1024
  const sizes = ['Bytes', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return Math.round(bytes / Math.pow(k, i) * 100) / 100 + ' ' + sizes[i]
}

// Before upload handler
const beforeUpload = (file) => {
  // Validate file size
  const isLt10M = file.size / 1024 / 1024 < 10
  if (!isLt10M) {
    message.error('图片文件大小不能超过 10MB!')
    return false
  }

  // Validate file type
  const isImage = file.type.startsWith('image/')
  if (!isImage) {
    message.error('只能上传图片文件!')
    return false
  }

  // Store file and create preview
  imageFile.value = file
  imageName.value = file.name
  imageSize.value = file.size

  // Create image preview
  const reader = new FileReader()
  reader.onload = (e) => {
    imagePreview.value = e.target.result
  }
  reader.readAsDataURL(file)

  // Prevent auto upload
  return false
}

// Remove uploaded image
const removeImage = () => {
  imageFile.value = null
  imagePreview.value = ''
  imageName.value = ''
  imageSize.value = 0
  analysisResult.value = ''
  userPrompt.value = ''
  // 重置连接状态
  connectionStatus.value = 'normal'
}

// Reset analysis
const resetAnalysis = () => {
  if (analyzing.value && fetchController) {
    fetchController.abort()
    analyzing.value = false
  }
  analysisResult.value = ''
  userPrompt.value = ''
  // 重置连接状态
  connectionStatus.value = 'normal'
}

// Start image analysis with SSE
const startAnalysis = async () => {
  if (!imageFile.value) {
    message.warning('请先上传图片')
    return
  }

  analyzing.value = true
  analysisResult.value = ''
  connectionStatus.value = 'connecting' // 重置连接状态

  // Create FormData
  const formData = new FormData()
  formData.append('image', imageFile.value)
  formData.append('prompt', userPrompt.value || '请详细分析这张图片的内容')

  // Create AbortController for cancellation
  fetchController = new AbortController()

  try {
    const response = await fetch('http://localhost:8080/api/ai/image-analysis/analyze/sse', {
      method: 'POST',
      body: formData,
      credentials: 'include',
      signal: fetchController.signal
    })

    if (!response.ok) {
      let errorMsg = ''
      if (response.status === 401 || response.status === 403) {
        errorMsg = response.status === 401 ? '未登录，请先登录' : '身份已过期，请重新登录'
      } else {
        errorMsg = `请求失败: ${response.status} - ${response.statusText}`
      }
      // 抛出错误，触发下方的错误处理
      throw new Error(errorMsg)
    }

    // Read SSE stream
    const reader = response.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''

    while (true) {
      const { done, value } = await reader.read()

      if (done) {
        analyzing.value = false
        connectionStatus.value = 'normal'
        message.success('图片分析完成')
        break
      }

      // Decode the chunk
      buffer += decoder.decode(value, { stream: true })

      // Split by newlines to process complete SSE messages
      const lines = buffer.split('\n')
      // Keep the last incomplete line in buffer
      buffer = lines.pop() || ''

      // Process each complete line
      for (const line of lines) {
        // SSE data lines start with 'data:'
        if (line.startsWith('data:')) {
          const data = line.slice(5).trim() // Remove 'data:' prefix
          if (data && data !== '[DONE]') {
            analysisResult.value += data
          }
        }
      }
    }

  } catch (error) {
    analyzing.value = false
    // 调用封装的错误处理逻辑（核心：未登录/过期弹窗）
    handleRequestError(error)

    if (error.name === 'AbortError') {
      connectionStatus.value = 'normal'
      message.info('分析已取消')
      return
    }
  }
}

// Cleanup on unmount
onBeforeUnmount(() => {
  if (fetchController) {
    fetchController.abort()
  }
})
</script>

<style scoped>
.image-analysis-container {
  width: 100%;
  min-height: 100vh;
  background: linear-gradient(135deg, #0a0e1a 0%, #1a1f35 100%);
  display: flex;
  flex-direction: column;
  box-sizing: border-box; /* 新增：避免padding导致整体溢出 */
}

/* Header */
.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px 40px;
  background: rgba(255, 255, 255, 0.05);
  backdrop-filter: blur(10px);
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
  box-sizing: border-box; /* 新增：padding不溢出 */
}

.header-left {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  color: rgba(255, 255, 255, 0.8);
  transition: all 0.3s;
}

.header-left:hover {
  color: #4cc3ff;
}

.back-icon {
  font-size: 18px;
}

.back-text {
  font-size: 14px;
}

.header-center {
  display: flex;
  align-items: center;
  gap: 12px;
}

.app-icon {
  font-size: 32px;
}

.app-title {
  color: #fff;
  font-size: 24px;
  font-weight: 600;
  margin: 0;
}

.header-right {
  min-width: 120px;
}

/* Main Content */
.main-content {
  flex: 1;
  padding: 40px;
  overflow-y: auto;
  box-sizing: border-box; /* 新增：padding不溢出 */
}

/* Upload Section */
.upload-section {
  max-width: 600px;
  margin: 100px auto;
}

:deep(.ant-upload-dragger) {
  background: rgba(255, 255, 255, 0.05) !important;
  border: 2px dashed rgba(76, 195, 255, 0.5) !important;
  border-radius: 12px;
  padding: 60px 20px;
  box-sizing: border-box;
}

:deep(.ant-upload-dragger:hover) {
  border-color: #4cc3ff !important;
  background: rgba(76, 195, 255, 0.1) !important;
}

:deep(.ant-upload-text) {
  color: #fff !important;
  font-size: 16px;
  margin-top: 16px;
}

:deep(.ant-upload-hint) {
  color: rgba(255, 255, 255, 0.6) !important;
  font-size: 14px;
}

/* Analysis Section */
.analysis-section {
  max-width: 1400px;
  margin: 0 auto;
  width: 100%; /* 新增：占满容器宽度 */
  box-sizing: border-box;
}

.content-wrapper {
  display: grid;
  /* 修复：自适应比例布局，窄屏自动堆叠 */
  grid-template-columns: minmax(400px, 35%) 1fr;
  gap: 20px;
  min-height: 600px;
  width: 100%; /* 新增：占满容器 */
  box-sizing: border-box;
}

/* Image Preview Panel */
.image-preview-panel {
  background: rgba(255, 255, 255, 0.05);
  border-radius: 12px;
  padding: 20px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  box-sizing: border-box;
  /* 修复：最大高度限制+滚动 */
  max-height: calc(100vh - 200px);
  overflow-y: auto;
}

.preview-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.preview-title {
  color: #fff;
  font-size: 16px;
  font-weight: 600;
}

.preview-image-wrapper {
  width: 100%;
  /* 修复：自适应比例，替代固定高度 */
  aspect-ratio: 4/3;
  background: rgba(0, 0, 0, 0.3);
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  margin-bottom: 16px;
}

.preview-image {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
}

.image-info {
  display: flex;
  flex-direction: column;
  gap: 8px;
  color: rgba(255, 255, 255, 0.7);
  font-size: 14px;
}

/* Analysis Result Panel */
.analysis-result-panel {
  background: rgba(255, 255, 255, 0.05);
  border-radius: 12px;
  padding: 20px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  display: flex;
  flex-direction: column;
  box-sizing: border-box;
  /* 修复：最大高度限制+滚动 */
  max-height: calc(100vh - 200px);
  overflow-y: auto;
}

.result-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.result-title {
  color: #fff;
  font-size: 16px;
  font-weight: 600;
}

/* Prompt Section */
.prompt-section {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.prompt-input {
  background: rgba(255, 255, 255, 0.1) !important;
  border: 1px solid rgba(255, 255, 255, 0.2) !important;
  color: #fff !important;
  border-radius: 8px;
  box-sizing: border-box;
}

.prompt-input::placeholder {
  color: rgba(255, 255, 255, 0.4);
}

.analyze-button {
  background: linear-gradient(135deg, #4cc3ff 0%, #3a9fd9 100%);
  border: none;
  height: 48px;
  font-size: 16px;
  font-weight: 600;
  border-radius: 8px;
}

.analyze-button:hover {
  background: linear-gradient(135deg, #5cd0ff 0%, #4ab0e9 100%);
}

/* Result Content */
.result-content {
  flex: 1;
  /* 修复：基于视口高度的自适应最大高度 */
  max-height: calc(100vh - 280px);
  overflow-y: auto;
  overflow-x: hidden;
  padding: 20px;
  background: rgba(0, 0, 0, 0.2);
  border-radius: 8px;
  min-height: 300px;
  scroll-behavior: smooth;
  box-sizing: border-box;
}

.message-bubble {
  padding: 12px 16px;
  border-radius: 12px;
  line-height: 1.6;
  word-break: break-word;
  background: #fff;
  color: #333;
  border-bottom-left-radius: 4px;
  border: 1px solid #e8e8e8;
  font-family: "Microsoft YaHei", "SimHei", "Heiti SC", sans-serif;
  font-weight: normal;
  /* 修复：强制文本不溢出 */
  overflow-wrap: anywhere;
  width: 100%;
  box-sizing: border-box;
}

/* Headings */
.message-bubble :deep(h1) {
  font-size: 24px;
  font-weight: 700;
  color: #1a1a1a;
  margin: 20px 0 12px 0;
  padding-bottom: 8px;
  border-bottom: 2px solid #e8e8e8;
}

.message-bubble :deep(h2) {
  font-size: 20px;
  font-weight: 600;
  color: #1a1a1a;
  margin: 18px 0 10px 0;
}

.message-bubble :deep(h3) {
  font-size: 17px;
  font-weight: 600;
  color: #333;
  margin: 16px 0 8px 0;
}

.message-bubble :deep(h4) {
  font-size: 15px;
  font-weight: 600;
  color: #444;
  margin: 14px 0 6px 0;
}

/* Paragraphs */
.message-bubble :deep(p) {
  margin-bottom: 16px;
  line-height: 1.6;
}

/* Lists */
.message-bubble :deep(ul),
.message-bubble :deep(ol) {
  padding-left: 28px;
  margin-bottom: 16px;
}

.message-bubble :deep(li) {
  margin-bottom: 8px;
  line-height: 1.7;
}

.message-bubble :deep(li > p) {
  margin-bottom: 4px;
}

/* Strong and emphasis */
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

.message-bubble :deep(em) {
  font-style: italic;
  color: #555;
  display: inline;
  font-weight: normal;
}

/* Blockquotes */
.message-bubble :deep(blockquote) {
  border-left: 4px solid #7b68ee;
  padding: 8px 16px;
  margin: 12px 0;
  background: #f9f9ff;
  color: #555;
  font-style: italic;
}

/* Horizontal rules */
.message-bubble :deep(hr) {
  border: none;
  border-top: 1px solid #e8e8e8;
  margin: 16px 0;
}

/* Links */
.message-bubble :deep(a) {
  color: #1890ff;
  text-decoration: none;
  border-bottom: 1px solid transparent;
  transition: all 0.3s;
}

.message-bubble :deep(a:hover) {
  color: #40a9ff;
  border-bottom-color: #1890ff;
}

/* Inline code */
.message-bubble :deep(code) {
  background: #f5f5f5;
  color: #e83e8c;
  padding: 2px 6px;
  border-radius: 4px;
  font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
  font-size: 13px;
}

/* Code blocks */
.message-bubble :deep(pre) {
  position: relative;
  margin: 12px 0;
  border-radius: 8px;
  overflow: hidden;
  background: #f8f9fa;
  border: 1px solid #e1e4e8;
}

.message-bubble :deep(pre code) {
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

/* Tables */
.message-bubble :deep(table) {
  width: 100%;
  border-collapse: collapse;
  margin: 16px 0;
  font-size: 14px;
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 1px 3px rgba(0,0,0,0.1);
}

.message-bubble :deep(th) {
  background: linear-gradient(135deg, #667eea, #764ba2);
  color: white;
  padding: 12px 16px;
  text-align: left;
  font-weight: 600;
}

.message-bubble :deep(td) {
  padding: 10px 16px;
  border-bottom: 1px solid #f0f0f0;
  background: #fff;
}

.message-bubble :deep(tr:last-child td) {
  border-bottom: none;
}

.message-bubble :deep(tr:hover td) {
  background: #f9f9ff;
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

/* 普通文本样式 */
.message-bubble :deep(span),
.message-bubble :deep(div:not(.code-block):not(.image-gallery):not(.saved-paths):not(.list-item):not(.emoji-title)) {
  font-weight: normal;
}

/* Scrollbar Styling */
.result-content::-webkit-scrollbar {
  width: 10px;
}

.result-content::-webkit-scrollbar-track {
  background: rgba(255, 255, 255, 0.05);
  border-radius: 5px;
  margin: 4px;
}

.result-content::-webkit-scrollbar-thumb {
  background: rgba(76, 195, 255, 0.4);
  border-radius: 5px;
  transition: background 0.3s;
}

.result-content::-webkit-scrollbar-thumb:hover {
  background: rgba(76, 195, 255, 0.6);
}

.result-content::-webkit-scrollbar-thumb:active {
  background: rgba(76, 195, 255, 0.8);
}

/* Firefox scrollbar */
.result-content {
  scrollbar-width: thin;
  scrollbar-color: rgba(76, 195, 255, 0.4) rgba(255, 255, 255, 0.05);
}

/* 响应式适配 - 平板及以下 */
@media (max-width: 992px) {
  .content-wrapper {
    grid-template-columns: 1fr;
  }
}

/* 响应式适配 - 手机 */
@media (max-width: 768px) {
  .header {
    padding: 15px 20px;
  }

  .app-title {
    font-size: 20px;
  }

  .main-content {
    padding: 20px;
  }

  .content-wrapper {
    gap: 20px;
  }

  .preview-image-wrapper {
    aspect-ratio: 3/4; /* 手机端竖屏比例 */
  }

  .result-content {
    max-height: calc(100vh - 400px);
  }

  .image-preview-panel,
  .analysis-result-panel {
    max-height: calc(100vh - 180px);
  }
}
</style>