<template>
  <div class="message" :class="{ 'user-message': isUser, 'ai-message': !isUser, 'step-message': isStepMessage }">
    <div class="message-avatar" v-if="!isUser">
      <div class="emoji-avatar">{{ aiEmoji }}</div>
    </div>
    <div class="message-content" :class="{ 'structured-doc': isStructuredSearchStep }">
      <!-- 工具步骤：左上角加粗展示「第N步：调用 xxx」 -->
      <div v-if="isStepMessage" class="step-call-label">
        <strong>第{{ stepOrdinal }}步：调用 <span class="step-tool-name">{{ stepToolDisplayName }}</span></strong>
        <span class="message-time">{{ formattedTime }}</span>
      </div>
      <div v-else class="message-header">
        <span class="message-sender">{{ senderName }}</span>
        <span class="message-time">{{ formattedTime }}</span>
      </div>
      <div class="message-text">
        <div v-if="isStepMessage && !hasDocumentLink && !hasImages && formattedStepText" class="step-text" :class="{ 'step-structured': stepToolRawName === 'firecrawl_search' }" v-html="formattedStepText"></div>
        <div v-else-if="isStepMessage && !hasDocumentLink && !hasImages" class="step-text-empty"></div>
        <div v-else-if="hasDocumentLink" class="document-message">
          <div v-html="processedText"></div>
          <div class="document-action-buttons">
            <a-button type="primary" status="success" size="small" @click="openDocumentLink">
              <template #icon>
                <icon-file-pdf v-if="documentType === 'pdf'" />
                <icon-file-html v-else-if="documentType === 'html'" />
              </template>
              {{ documentButtonText }}
            </a-button>
          </div>
        </div>
        <div v-else-if="hasImages" class="image-message">
          <div v-html="processedTextWithoutImages"></div>
          <div class="image-gallery">
            <div v-for="(imageUrl, index) in imageUrls" :key="index" class="image-item">
              <img :src="imageUrl" :alt="`图片 ${index + 1}`" @click="previewImage(imageUrl)" />
            </div>
          </div>
        </div>
        <div v-else-if="!isUser" v-html="renderedMarkdown" class="markdown-content"></div>
        <template v-else>
          <div v-if="!isEditing">{{ text }}</div>
          <div v-else class="edit-mode">
            <a-textarea v-model:value="editedText" :auto-size="{ minRows: 2, maxRows: 6 }" />
            <div class="edit-actions">
              <a-button size="small" @click="cancelEdit">取消</a-button>
              <a-button type="primary" size="small" @click="saveEdit">发送</a-button>
            </div>
          </div>
        </template>
        
        <!-- AI消息的操作按钮 -->
        <div v-if="!isUser && showActions" class="message-actions">
          <button class="action-btn" @click="copyMessage" title="复制">
            <icon-copy />
          </button>
          <button class="action-btn" @click="regenerateMessage" title="重新生成">
            <icon-refresh />
          </button>
          <button class="action-btn" @click="readAloud" :class="{ active: isReading }" :title="isReading ? '停止朗读' : '朗读'">
            <icon-sound />
          </button>
          <button class="action-btn" @click="likeMessage" :class="{ active: isLiked }" title="点赞">
            <icon-thumb-up />
          </button>
          <button class="action-btn" @click="dislikeMessage" :class="{ active: isDisliked }" title="点踩">
            <icon-thumb-down />
          </button>
          <button class="action-btn" @click="shareMessage" title="分享">
            <icon-share-alt />
          </button>
          <button class="action-btn delete-btn" @click="deleteMessage" title="删除">
            <icon-delete />
          </button>
        </div>
        
        <!-- 用户消息的操作按钮 -->
        <div v-if="isUser" class="message-actions user-actions">
          <button class="action-btn" @click="deleteMessage" title="删除">
            <icon-delete />
          </button>
          <button class="action-btn" @click="startEdit" title="编辑">
            <icon-edit />
          </button>
          <button class="action-btn" @click="copyMessage" title="复制">
            <icon-copy />
          </button>
        </div>
      </div>
    </div>
    <div class="message-avatar" v-if="isUser">
      <div class="user-avatar" v-if="userAvatar">
        <img :src="userAvatar" :alt="senderName" />
      </div>
      <div class="emoji-avatar" v-else>🧠</div>
    </div>
  </div>
</template>

<script>
import { h, ref } from 'vue';
import { IconRobot, IconUser, IconFilePdf, IconCopy, IconRefresh, IconSound, IconThumbUp, IconThumbDown, IconShareAlt, IconDelete, IconEdit } from '@arco-design/web-vue/es/icon';
import { Message } from '@arco-design/web-vue';
import { marked } from 'marked';

// 创建HTML文件图标组件，使用h函数代替JSX语法
const IconFileHtml = {
  name: 'IconFileHtml',
  render() {
    return h('svg', {
      viewBox: '0 0 48 48',
      fill: 'none', 
      xmlns: 'http://www.w3.org/2000/svg',
      stroke: 'currentColor',
      class: 'arco-icon',
      'stroke-width': 4,
      'stroke-linecap': 'butt',
      'stroke-linejoin': 'miter'
    }, [
      h('path', {
        d: 'M10 4h20l8 8v32H10V4z',
        fill: 'var(--color-fill-4)'
      }),
      h('path', {
        d: 'M24 30l-4-4 4-4M32 30l4-4-4-4M30 18l-4 16',
        'stroke-linecap': 'round',
        'stroke-linejoin': 'round'
      })
    ]);
  }
};

export default {
  name: 'ChatMessage',
  components: {
    IconRobot,
    IconUser,
    IconFilePdf,
    IconFileHtml,
    IconCopy,
    IconRefresh,
    IconSound,
    IconThumbUp,
    IconThumbDown,
    IconShareAlt,
    IconDelete,
    IconEdit
  },
  props: {
    text: {
      type: String,
      required: true
    },
    isUser: {
      type: Boolean,
      default: false
    },
    senderName: {
      type: String,
      default: 'AI'
    },
    timestamp: {
      type: Number,
      default: () => Date.now()
    },
    aiEmoji: {
      type: String,
      default: '🤖'
    },
    userAvatar: {
      type: String,
      default: ''
    },
    showActions: {
      type: Boolean,
      default: false
    },
    messageIndex: {
      type: Number,
      default: 0
    }
  },
  emits: ['regenerate', 'delete', 'edit'],
  setup(props, { emit }) {
    const isLiked = ref(false);
    const isDisliked = ref(false);
    const isReading = ref(false);
    const isEditing = ref(false);
    const editedText = ref('');
    
    return {
      isLiked,
      isDisliked,
      isReading,
      isEditing,
      editedText
    };
  },
  computed: {
    formattedTime() {
      const date = new Date(this.timestamp);
      return date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' });
    },
    isStepMessage() {
      return !this.isUser && this.text && this.text.trim().match(/^Step \d+:\s*工具\[[\w-]+\]/);
    },
    stepNumber() {
      const m = (this.text || '').match(/^Step (\d+):/);
      return m ? parseInt(m[1], 10) : 0;
    },
    stepOrdinal() {
      const n = this.stepNumber;
      const cn = ['零', '一', '二', '三', '四', '五', '六', '七', '八', '九', '十'];
      if (n >= 1 && n <= 10) return cn[n];
      if (n > 10 && n < 20) return '十' + (n % 10 === 0 ? '' : cn[n % 10]);
      if (n >= 20 && n < 100) {
        const tens = Math.floor(n / 10);
        const ones = n % 10;
        return cn[tens] + '十' + (ones === 0 ? '' : cn[ones]);
      }
      return String(n || '');
    },
    stepToolRawName() {
      const m = (this.text || '').match(/工具\[([\w-]+)\]/);
      return m ? m[1] : '';
    },
    stepToolDisplayName() {
      const map = {
        firecrawl_search: 'firecrawl-mcp',
        searchWeb: 'web-search',
        searchImage: 'searchImage',
        generatePDF: 'generatePDF',
        generateHtml: 'generateHtml',
        generateHtmlWithEmbeddedPages: 'generateHtml',
        downloadResource: 'downloadResource',
        scrapeWeb: 'scrapeWeb',
        doTerminate: 'doTerminate',
        calculate: 'calculate',
        calculateFutureDate: 'calculateFutureDate'
      };
      return map[this.stepToolRawName] || this.stepToolRawName;
    },
    isStructuredSearchStep() {
      return this.isStepMessage && this.stepToolRawName === 'firecrawl_search';
    },
    formattedStepText() {
      // 正文保留结果；步骤标题已由左上角「第N步：调用 xxx」展示
      if (!this.isStepMessage) return this.text;

      // 终止：只展示左上角调用名
      if (this.stepToolRawName === 'doTerminate') {
        return '';
      }

      let body = this.text
        .replace(/^["']|["']$/g, '')
        .replace(/^Step \d+:\s*工具\[[\w-]+\]结果:\s*/i, '')
        .trim();

      if (!body) return '';

      // 搜索结构化 Markdown：用 marked 渲染，展示在工具名下方
      if (this.stepToolRawName === 'firecrawl_search') {
        try {
          return marked.parse(body);
        } catch (e) {
          return body.replace(/\n/g, '<br>');
        }
      }
      
      let formatted = body;
      
      // 先清理所有的 !() 模式（不管前后有没有\n）
      formatted = formatted.replace(/!\(\)/g, '');
      
      // 处理转义的换行符 \n
      formatted = formatted.replace(/(\\n){2,}/g, '\\n\\n');
      formatted = formatted.replace(/\\n+$/g, '');
      formatted = formatted.replace(/\\n\\n/g, '<br><br>');
      formatted = formatted.replace(/\\n/g, '<br>');
      
      // 处理真实的换行符
      formatted = formatted.replace(/\n{3,}/g, '\n\n');
      formatted = formatted.replace(/\n\n/g, '<br><br>');
      formatted = formatted.replace(/\n/g, '<br>');
      
      // 清理多余的空格和换行
      formatted = formatted.trim();
      
      // 高亮显示特殊标记（在URL转换之前）- 使用黑色加粗
      formatted = formatted.replace(/【([^】]+)】/g, '<strong style="color: #1D2129; font-size: 15px; font-weight: 700;">【$1】</strong>');
      
      // 高亮显示分隔线
      formatted = formatted.replace(/(╔═+╗|╚═+╝|┌─+┐|└─+┘|─{10,})/g, '<span style="color: #86909C;">$1</span>');
      formatted = formatted.replace(/(║|│)/g, '<span style="color: #86909C;">$1</span>');
      
      // 将URL转换为超链接（在高亮显示之前处理）
      formatted = formatted.replace(/(https?:\/\/[^\s<]+)/g, '<a href="$1" target="_blank" class="step-link">$1</a>');
      
      // 添加段落样式，让内容更易读
      formatted = formatted.replace(/(<br><br>)/g, '<div style="margin: 8px 0;"></div>');
      
      return formatted;
    },
    documentType() {
      // 判断文档类型：pdf 或 html
      if (this.hasHtmlLink) return 'html';
      if (this.hasPdfLink) return 'pdf';
      return '';
    },
    documentButtonText() {
      // 根据文档类型返回不同的按钮文本
      if (this.documentType === 'pdf') return '查看PDF文档';
      if (this.documentType === 'html') return '查看HTML页面';
      return '查看文档';
    },
    hasPdfLink() {
      // 检查消息是否包含PDF下载链接
      return !this.isUser && this.text && 
        (this.text.includes('[点击下载PDF](') || 
         this.text.includes('- 下载链接:') &&
         this.text.includes('/api/files/pdf/') ||
         this.text.match(/Step \d+: 工具\[generatePDF\]结果:/));
    },
    hasHtmlLink() {
      // 检查消息是否包含HTML链接
      return !this.isUser && this.text && 
        (this.text.includes('[点击查看HTML页面](') || 
         this.text.includes('HTML生成成功') ||
         this.text.includes('generateHtmlWithEmbeddedPages') ||
         this.text.includes('- 下载链接:') && 
         this.text.includes('/api/files/html/') ||
         this.text.match(/Step \d+: 工具\[generateHtml\]结果:/) ||
         this.text.match(/Step \d+: 工具\[generateHtmlWithEmbeddedPages\]结果:/) ||
         this.text.match(/Step \d+: 工具\[HtmlGenerationTool\]结果:/));
    },
    hasDocumentLink() {
      // 检查消息是否包含任意文档链接（PDF或HTML）
      return this.hasPdfLink || this.hasHtmlLink;
    },
    hasImages() {
      // 检查消息是否包含图片URL
      return !this.isUser && this.imageUrls.length > 0;
    },
    imageUrls() {
      // 提取消息中的所有图片URL
      if (!this.text || this.isUser) return [];
      
      const urls = [];
      // 匹配 https://images.pexels.com 开头的URL
      const regex = /https:\/\/images\.pexels\.com\/[^\s\n)]+\.jpeg?\?[^\s\n)]*/gi;
      const matches = this.text.matchAll(regex);
      
      for (const match of matches) {
        urls.push(match[0]);
      }
      
      return urls;
    },
    processedTextWithoutImages() {
      // 移除图片URL，只保留其他文本
      if (!this.hasImages) return this.text;
      
      let processed = this.text;
      
      // 移除所有图片URL
      processed = processed.replace(/https:\/\/images\.pexels\.com\/[^\s\n)]+\.jpeg?\?[^\s\n)]*/gi, '');
      
      // 移除多余的空行和括号
      processed = processed.replace(/\[\]\s*/g, '');
      processed = processed.replace(/\n\n+/g, '\n\n');
      processed = processed.trim();
      
      // 步骤标题已在左上角展示，正文只保留结果提示
      const stepMatch = processed.match(/Step \d+:\s*工具\[([\w-]+)\]结果:/);
      if (stepMatch) {
        const toolName = stepMatch[1];
        if (toolName === 'searchImage') {
          return `<strong class="success-text">图片搜索成功！</strong><br>找到以下图片：`;
        }
        const resultMatch = processed.match(/结果:\s*(.+)/s);
        return resultMatch ? resultMatch[1].trim() : '';
      }
      
      return processed;
    },
    // 转换后的文本，将各种API路径替换为localhost:8080开头的完整URL
    transformedText() {
      if (!this.text) return '';
      
      // 处理PDF链接
      let processed = this.text.replace(/\[点击下载PDF\]\((\/api\/files\/pdf\/[^)]+)\)/g, 
        (match, p1) => `[点击下载PDF](localhost:8080${p1})`);
      
      // 处理HTML链接
      processed = processed.replace(/\[点击查看HTML页面\]\((\/api\/files\/html\/[^)]+)\)/g, 
        (match, p1) => `[点击查看HTML页面](localhost:8080${p1})`);
      
      return processed;
    },
    documentLink() {
      // 提取文档下载链接（PDF或HTML）
      if (!this.hasDocumentLink) return '';
      
      // 使用转换后的文本进行匹配
      const text = this.transformedText;
      
      // 尝试匹配PDF的Markdown格式链接
      if (this.hasPdfLink) {
        let markdownLinkMatch = text.match(/\[点击下载PDF\]\((localhost:8080\/api\/files\/pdf\/[^)]+)\)/);
      if (markdownLinkMatch && markdownLinkMatch[1]) {
          return markdownLinkMatch[1]; // 返回localhost:8080/api/files/pdf/xxx.pdf格式
      }
      
        // 尝试匹配"下载链接:"后面的PDF URL格式
        let downloadLinkMatch = text.match(/下载链接:.*?(localhost:8080\/api\/files\/pdf\/[^\s\n]+)/);
      if (downloadLinkMatch && downloadLinkMatch[1]) {
        return downloadLinkMatch[1];
        }
        
        // 尝试从generatePDF工具结果中提取
        let pdfToolMatch = text.match(/工具\[generatePDF\]结果:.*?(\/api\/files\/pdf\/[^\s\n]+)/);
        if (pdfToolMatch && pdfToolMatch[1]) {
          return 'localhost:8080' + pdfToolMatch[1];
        }
      }
      
      // 尝试匹配HTML的Markdown格式链接
      if (this.hasHtmlLink) {
        // 处理常规的Markdown链接格式
        let htmlMarkdownMatch = text.match(/\[点击查看HTML页面\]\((localhost:8080\/api\/files\/html\/[^)]+)\)/);
        if (htmlMarkdownMatch && htmlMarkdownMatch[1]) {
          return htmlMarkdownMatch[1]; // 返回localhost:8080/api/files/html/xxx.html格式
        }
        
        // 尝试匹配"下载链接:"后面的HTML URL格式
        let htmlDownloadMatch = text.match(/下载链接:.*?(localhost:8080\/api\/files\/html\/[^\s\n]+)/);
        if (htmlDownloadMatch && htmlDownloadMatch[1]) {
          return htmlDownloadMatch[1];
        }
        
        // 从原始文本中尝试提取HTML路径
        let htmlPathMatch = this.text.match(/下载链接:.*?\[(.*?)\]\((\/api\/files\/html\/[^\s\n)]+)\)/);
        if (htmlPathMatch && htmlPathMatch[2]) {
          return 'localhost:8080' + htmlPathMatch[2];
        }
        
        // 尝试从工具结果中提取
        let htmlToolMatch = text.match(/工具\[(generateHtml|HtmlGenerationTool|generateHtmlWithEmbeddedPages)\]结果:.*?(\/api\/files\/html\/[^\s\n]+)/);
        if (htmlToolMatch && htmlToolMatch[2]) {
          return 'localhost:8080' + htmlToolMatch[2];
        }
        
        // 从包含generateHtmlWithEmbeddedPages的消息中提取
        let embedHtmlMatch = this.text.match(/generateHtmlWithEmbeddedPages.*?\[(.*?)\]\((\/api\/files\/html\/[^\s\n)]+)\)/);
        if (embedHtmlMatch && embedHtmlMatch[2]) {
          return 'localhost:8080' + embedHtmlMatch[2];
        }
        
        // 匹配任何包含/api/files/html/的链接
        let anyHtmlMatch = this.text.match(/(\/api\/files\/html\/[^\s\n)"']+)/);
        if (anyHtmlMatch && anyHtmlMatch[1]) {
          return 'localhost:8080' + anyHtmlMatch[1];
        }
      }
      
      return '';
    },
    processedText() {
      // 将文本转换为HTML，突出显示文档相关信息
      if (!this.hasDocumentLink) return this.text;
      
      let processed = this.transformedText;
      
      // 处理PDF相关文本
      if (this.hasPdfLink) {
        // 如果是工具结果消息，特殊处理
        if (this.text.match(/Step \d+: 工具\[generatePDF\]结果:/)) {
          return '<strong class="success-text">PDF文件已生成成功！</strong><br>点击下方按钮查看';
        }
        
        processed = processed
        .replace(/PDF生成成功！/g, '<strong class="success-text">PDF生成成功！</strong>')
        .replace(/文件名:/g, '<strong>文件名:</strong>')
        .replace(/本地路径:/g, '<strong>本地路径:</strong>')
          .replace(/下载链接:/g, '<strong>下载链接:</strong>')
          .replace(/Step \d+: 工具\[generatePDF\]结果:/g, '<strong class="success-text">PDF生成成功！</strong>');
      
      // 将Markdown链接转换为普通文本，因为我们已经有了下载按钮
      processed = processed.replace(/\[点击下载PDF\]\(.*?\)/g, '');
      }
      
      // 处理HTML相关文本
      if (this.hasHtmlLink) {
        // 如果是工具结果消息或包含generateHtmlWithEmbeddedPages，特殊处理
        if (this.text.match(/Step \d+: 工具\[(generateHtml|HtmlGenerationTool|generateHtmlWithEmbeddedPages)\]结果:/) || 
            this.text.includes('generateHtmlWithEmbeddedPages')) {
          return '<strong class="success-text">HTML生成成功！</strong><br>点击下方按钮查看';
        }
        
        processed = processed
          .replace(/HTML生成成功！/g, '<strong class="success-text">HTML生成成功！</strong>')
          .replace(/文件名:/g, '<strong>文件名:</strong>')
          .replace(/下载链接:/g, '<strong>下载链接:</strong>')
          .replace(/Step \d+: 工具\[(generateHtml|HtmlGenerationTool|generateHtmlWithEmbeddedPages)\]结果:/g, '<strong class="success-text">HTML生成成功！</strong>');
        
        // 将Markdown链接转换为普通文本，因为我们已经有了查看按钮
        processed = processed.replace(/\[点击查看HTML页面\]\(.*?\)/g, '');
      }
      
      return processed;
    },
    renderedMarkdown() {
      // 检测是否包含代码块（```...```格式）
      const hasCodeBlock = /```[\s\S]*?```/.test(this.text);
      
      if (hasCodeBlock) {
        // 提取并格式化代码块
        let processedText = this.text.replace(/```(\w+)?\n([\s\S]*?)```/g, (match, lang, code) => {
          let formattedCode = code;
          
          // 如果是Java或JavaScript代码，自动格式化
          if (lang && (lang.toLowerCase() === 'java' || lang.toLowerCase() === 'javascript' || lang.toLowerCase() === 'js')) {
            formattedCode = this.formatJavaCode(code);
          }
          
          return '```' + (lang || '') + '\n' + formattedCode + '\n```';
        });
        
        // 使用marked解析Markdown
        let html = marked.parse(processedText);
        
        // 为代码块添加语言标签和复制按钮
        html = html.replace(/<pre><code class="language-(\w+)">/g, (match, lang) => {
          const langName = this.getLanguageName(lang);
          return `<pre><code class="language-${lang}"><div class="code-header"><span class="code-language-label">${langName}</span><button class="copy-code-btn" onclick="navigator.clipboard.writeText(this.parentElement.parentElement.innerText.replace('${langName}复制', ''))">复制</button></div>`;
        });
        
        // 处理没有指定语言的代码块
        html = html.replace(/<pre><code(?![\s>]*class="language-)/g, (match) => {
          return `<pre><code><div class="code-header"><span class="code-language-label">代码</span><button class="copy-code-btn" onclick="navigator.clipboard.writeText(this.parentElement.parentElement.innerText.replace('代码复制', ''))">复制</button></div>`;
        });
        
        return html;
      } else {
        // 如果没有代码块，保持普通文本格式，只将换行符转换为<br>
        return this.text.replace(/\n/g, '<br>');
      }
    }
  },
  methods: {
    formatJavaCode(code) {
      // Java/JavaScript代码自动格式化（只处理空格，保留原有换行）
      let formatted = code.trim();
      
      // 1. 先处理package和import语句
      formatted = formatted.replace(/package\s+/g, 'package ');
      formatted = formatted.replace(/import\s+/g, 'import ');
      
      // 2. 在关键字后添加空格（如果后面不是空格、换行或括号）
      const keywords = ['package', 'import', 'public', 'private', 'protected', 'static', 'final', 
                       'class', 'interface', 'enum', 'extends', 'implements', 'if', 'else', 
                       'while', 'for', 'do', 'switch', 'case', 'return', 'new', 'throw', 'throws', 
                       'try', 'catch', 'finally', 'synchronized', 'volatile', 'transient', 
                       'native', 'strictfp', 'abstract', 'void', 'int', 'long', 'short', 'byte', 
                       'char', 'float', 'double', 'boolean', 'const', 'let', 'var', 'function'];
      
      keywords.forEach(keyword => {
        // 匹配关键字后面紧跟着字母、数字或下划线的情况
        const regex = new RegExp(`\\b${keyword}(?=[a-zA-Z0-9_])`, 'g');
        formatted = formatted.replace(regex, `${keyword} `);
      });
      
      // 3. 处理方法名和括号之间的空格（移除多余空格）
      // 移除方法调用中的空格：methodName () -> methodName()
      formatted = formatted.replace(/(\w)\s+\(/g, '$1(');
      
      // 4. 在左大括号前添加空格
      formatted = formatted.replace(/(\S)\{/g, '$1 {');
      
      // 5. 在右大括号后添加空格（如果后面不是换行）
      formatted = formatted.replace(/\}(?!\n|\s)/g, '} ');
      
      // 6. 处理运算符周围的空格
      // 赋值运算符 =
      formatted = formatted.replace(/([a-zA-Z0-9_\)])=([a-zA-Z0-9_\("])/g, '$1 = $2');
      // 比较运算符
      formatted = formatted.replace(/([a-zA-Z0-9_\)])={2}([a-zA-Z0-9_\("])/g, '$1 == $2');
      formatted = formatted.replace(/([a-zA-Z0-9_\)])!=([a-zA-Z0-9_\("])/g, '$1 != $2');
      formatted = formatted.replace(/([a-zA-Z0-9_\)])<=([a-zA-Z0-9_\("])/g, '$1 <= $2');
      formatted = formatted.replace(/([a-zA-Z0-9_\)])>=([a-zA-Z0-9_\("])/g, '$1 >= $2');
      formatted = formatted.replace(/([a-zA-Z0-9_\)])<([a-zA-Z0-9_\("])/g, '$1 < $2');
      formatted = formatted.replace(/([a-zA-Z0-9_\)])>([a-zA-Z0-9_\("])/g, '$1 > $2');
      
      // 7. 在逗号后添加空格
      formatted = formatted.replace(/,(?!\s)/g, ', ');
      
      // 8. 在分号后添加空格（如果后面不是换行或右大括号）
      formatted = formatted.replace(/;(?!\s*[\n}])/g, '; ');
      
      // 9. 处理点号周围的空格（移除点号前后的空格）
      formatted = formatted.replace(/\s*\.\s*/g, '.');
      
      // 10. 处理注解 @Bean, @EnableWebSecurity 等
      formatted = formatted.replace(/@(\w+)/g, '@$1');
      
      // 11. 修复 "throw s" -> "throws"
      formatted = formatted.replace(/throw\s+s([A-Z])/g, 'throws $1');
      
      // 12. 修复 "for m" -> "form"
      formatted = formatted.replace(/for\s+m([A-Z])/g, 'form$1');
      
      // 13. 只清理同一行内的多余空格（保留换行）
      formatted = formatted.replace(/[^\S\n]{2,}/g, ' ');
      
      return formatted.trim();
    },
    getLanguageName(lang) {
      // 将语言代码转换为显示名称
      const languageMap = {
        'java': 'Java',
        'javascript': 'JavaScript',
        'js': 'JavaScript',
        'typescript': 'TypeScript',
        'ts': 'TypeScript',
        'python': 'Python',
        'py': 'Python',
        'cpp': 'C++',
        'c': 'C',
        'csharp': 'C#',
        'cs': 'C#',
        'go': 'Go',
        'rust': 'Rust',
        'php': 'PHP',
        'ruby': 'Ruby',
        'swift': 'Swift',
        'kotlin': 'Kotlin',
        'sql': 'SQL',
        'html': 'HTML',
        'css': 'CSS',
        'scss': 'SCSS',
        'sass': 'Sass',
        'json': 'JSON',
        'xml': 'XML',
        'yaml': 'YAML',
        'yml': 'YAML',
        'markdown': 'Markdown',
        'md': 'Markdown',
        'bash': 'Bash',
        'sh': 'Shell',
        'shell': 'Shell',
        'powershell': 'PowerShell',
        'vue': 'Vue',
        'jsx': 'JSX',
        'tsx': 'TSX'
      };
      
      return languageMap[lang.toLowerCase()] || lang.toUpperCase();
    },
    openDocumentLink() {
      if (!this.documentLink) {
        Message.error(`无法找到${this.documentType.toUpperCase()}文件链接`);
        return;
      }
      
      let fullUrl = this.documentLink;
      
      // 检查链接是否已包含域名
      if (this.documentLink.startsWith('localhost:8080')) {
        // 已包含域名，添加http://前缀
        fullUrl = 'http://' + this.documentLink;
      } else if (this.documentLink.startsWith('/api')) {
        // 不包含域名，使用指定的后端地址
        fullUrl = 'http://localhost:8080' + this.documentLink;
      }
      
      // 在新标签页中打开文档
      window.open(fullUrl, '_blank');
      
      Message.success(`正在打开${this.documentType.toUpperCase()}文件...`);
    },
    previewImage(imageUrl) {
      // 在新标签页中打开图片
      window.open(imageUrl, '_blank');
    },
    copyMessage() {
      navigator.clipboard.writeText(this.text).then(() => {
        Message.success('已复制到剪贴板');
      }).catch(() => {
        Message.error('复制失败');
      });
    },
    regenerateMessage() {
      this.$emit('regenerate', this.messageIndex);
    },
    readAloud() {
      if ('speechSynthesis' in window) {
        if (this.isReading) {
          // 停止朗读
          window.speechSynthesis.cancel();
          this.isReading = false;
          Message.info('已停止朗读');
        } else {
          // 开始朗读
          const utterance = new SpeechSynthesisUtterance(this.text);
          utterance.lang = 'zh-CN';
          
          // 朗读结束时更新状态
          utterance.onend = () => {
            this.isReading = false;
          };
          
          window.speechSynthesis.speak(utterance);
          this.isReading = true;
          Message.success('开始朗读');
        }
      } else {
        Message.error('您的浏览器不支持语音朗读');
      }
    },
    stopAllSpeech() {
      // 停止所有朗读
      if ('speechSynthesis' in window) {
        window.speechSynthesis.cancel();
        this.isReading = false;
      }
    },
    likeMessage() {
      this.isLiked = !this.isLiked;
      if (this.isLiked) {
        this.isDisliked = false;
        Message.success('感谢您的反馈');
      }
    },
    dislikeMessage() {
      this.isDisliked = !this.isDisliked;
      if (this.isDisliked) {
        this.isLiked = false;
        Message.info('我们会继续改进');
      }
    },
    shareMessage() {
      if (navigator.share) {
        navigator.share({
          title: 'AI助手回复',
          text: this.text
        }).then(() => {
          Message.success('分享成功');
        }).catch(() => {
          Message.info('分享已取消');
        });
      } else {
        this.copyMessage();
        Message.info('已复制内容，您可以手动分享');
      }
    },
    deleteMessage() {
      this.$emit('delete', this.messageIndex);
    },
    startEdit() {
      this.isEditing = true;
      this.editedText = this.text;
    },
    cancelEdit() {
      this.isEditing = false;
      this.editedText = '';
    },
    saveEdit() {
      if (this.editedText.trim()) {
        this.$emit('edit', this.messageIndex, this.editedText.trim());
        this.isEditing = false;
      }
    }
  }
}
</script>

<style scoped>
/* 添加新的动画效果 */
@keyframes messageAppear {
  0% {
    opacity: 0;
    transform: translateY(10px);
  }
  100% {
    opacity: 1;
    transform: translateY(0);
  }
}

.message {
  display: flex;
  margin-bottom: 30px;
  align-items: flex-start;
  animation: messageAppear 0.4s ease-out;
  transition: all var(--transition-smooth);
}

.user-message {
  flex-direction: row;
  justify-content: flex-end;
}

.ai-message {
  flex-direction: row;
}

/* 步骤消息特殊样式 */
.ai-message.step-message {
  position: relative;
  margin-left: 20px;
  animation: fadeScale 0.25s ease-out forwards;
}

.message-avatar {
  margin: 0 16px;
  flex-shrink: 0;
  transform: scale(1);
  transition: transform var(--transition-quick);
}

.emoji-avatar {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  border-radius: 50%;
  background: linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.user-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.user-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

/* header中的头像样式 */
.header-avatar {
  flex-shrink: 0;
}

.header-avatar .user-avatar,
.header-avatar .emoji-avatar {
  width: 32px;
  height: 32px;
  font-size: 20px;
}

.message:hover .message-avatar {
  transform: scale(1.05);
}

.message-content {
  max-width: 70%;
  padding: 18px 24px;
  border-radius: 16px;
  position: relative;
  word-break: break-word;
  line-height: 1.6;
  backdrop-filter: blur(10px);
}

.user-message .message-content {
  background-color: rgba(255, 255, 255, 0.8);
  border: 1px solid var(--color-mid-gray);
  text-align: left;
  border-top-right-radius: 4px;
  box-shadow: var(--shadow-soft);
  backdrop-filter: blur(8px);
  background-image: linear-gradient(135deg, 
    rgba(255, 255, 255, 0.4) 0%, 
    rgba(118, 156, 255, 0.1) 100%);
}

.ai-message .message-content {
  background-color: #ffffff;
  border: 1px solid var(--color-light-gray);
  text-align: left;
  border-top-left-radius: 4px;
  box-shadow: var(--shadow-soft);
}

.ai-message.step-message .message-content {
  background-color: rgba(248, 248, 248, 0.9);
  border: 1px solid rgba(118, 156, 255, 0.5);
  font-family: 'SF Mono', 'Menlo', 'Monaco', 'Courier New', monospace;
  padding: 12px;
  border-radius: 8px;
  margin-top: 8px;
}

/* 结构化搜索结果：文档风无衬线字体（对标学习路线截图） */
.ai-message.step-message .message-content.structured-doc {
  background-color: #ffffff;
  border: 1px solid #E8E8E8;
  font-family: "PingFang SC", "Hiragino Sans GB", "Microsoft YaHei", "Noto Sans SC",
    -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
  padding: 16px 20px;
  color: #1a1a1a;
  -webkit-font-smoothing: antialiased;
}

.ai-message.step-message .message-content.structured-doc .step-call-label > strong {
  font-family: inherit;
  font-size: 15px;
  font-weight: 700;
  color: #111111;
}

.ai-message.step-message .message-content.structured-doc .step-tool-name {
  font-family: "SF Mono", Consolas, Monaco, monospace;
  font-weight: 700;
  font-size: 13px;
  border-bottom: 1px solid rgba(17, 17, 17, 0.35);
}

.message-content:hover {
  box-shadow: var(--shadow-medium);
  transform: translateY(-1px);
}

/* 添加折痕效果 */
.message-content::after {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  pointer-events: none;
  background-image: linear-gradient(
    transparent 0%, 
    transparent 50%, 
    rgba(255, 255, 255, 0.03) 50%, 
    transparent 100%);
  background-size: 100% 8px;
}

.message-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

/* 工具步骤左上角：第N步：调用 xxx */
.step-call-label {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 10px;
  text-align: left;
  line-height: 1.4;
}

.step-call-label > strong {
  font-size: 15px;
  font-weight: 700;
  color: #1D2129;
  letter-spacing: 0.2px;
}

.step-call-label .step-tool-name {
  font-weight: 800;
  color: #0F172A;
  border-bottom: 2px solid rgba(15, 23, 42, 0.25);
}

.ai-message.step-message .step-call-label .message-time {
  flex-shrink: 0;
  margin-left: 12px;
  font-size: 12px;
  color: var(--text-secondary, #86909C);
  font-weight: 400;
}

.message-sender {
  font-weight: 500;
  color: var(--text-primary);
  font-size: 14px;
  letter-spacing: 0.3px;
}

.message-text {
  color: var(--text-primary);
  white-space: pre-wrap;
  font-size: 14px;
  line-height: 1.7;
}

.message-text pre {
  margin: 0;
  font-family: 'SF Mono', Monaco, Consolas, monospace;
  white-space: pre-wrap;
  background: rgba(255, 255, 255, 0.5);
  padding: 10px;
  border-radius: 8px;
  box-shadow: inset 0 0 5px rgba(0, 0, 0, 0.05);
}

.step-text {
  font-family: 'SF Mono', Monaco, Consolas, monospace;
  white-space: normal;
  background: rgba(255, 255, 255, 0.5);
  padding: 16px;
  border-radius: 8px;
  box-shadow: inset 0 0 5px rgba(0, 0, 0, 0.05);
  line-height: 1.8;
  font-size: 14px;
}

/* 搜索结构化正文：文档阅读体 */
.step-text.step-structured {
  font-family: "PingFang SC", "Hiragino Sans GB", "Microsoft YaHei", "Noto Sans SC",
    -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
  background: transparent;
  box-shadow: none;
  padding: 6px 0 0;
  color: #1a1a1a;
  font-size: 15px;
  font-weight: 400;
  line-height: 1.85;
  letter-spacing: 0.02em;
  white-space: normal;
}

.step-text.step-structured :deep(p) {
  margin: 0 0 10px;
  line-height: 1.85;
  color: #1a1a1a;
}

.step-text.step-structured :deep(p:first-child),
.step-text.step-structured :deep(h1),
.step-text.step-structured :deep(h2),
.step-text.step-structured :deep(h3) {
  font-size: 16px;
  font-weight: 700;
  color: #111111;
  line-height: 1.6;
  margin: 0 0 12px;
}

.step-text.step-structured :deep(strong) {
  font-weight: 700;
  color: #111111;
}

.step-text.step-structured :deep(hr) {
  border: none;
  border-top: 1px solid #E5E5E5;
  margin: 16px 0;
}

.step-text.step-structured :deep(ol),
.step-text.step-structured :deep(ul) {
  padding-left: 1.5em;
  margin: 6px 0 14px;
  list-style-position: outside;
}

.step-text.step-structured :deep(ol) {
  list-style-type: decimal;
}

.step-text.step-structured :deep(li) {
  margin: 6px 0;
  line-height: 1.85;
  color: #1a1a1a;
  font-weight: 400;
}

.step-text.step-structured :deep(li strong) {
  font-weight: 700;
}

.step-text.step-structured :deep(code) {
  font-family: "SF Mono", Consolas, Monaco, monospace;
  font-size: 0.92em;
  background: transparent;
  padding: 0;
  color: #1a1a1a;
}

/* 优化step-text内的文本显示 */
.step-text :deep(br) {
  display: block;
  content: "";
  margin: 4px 0;
}

/* Step消息中的超链接样式 */
.step-text :deep(.step-link) {
  color: #3370FF;
  text-decoration: none;
  border-bottom: 1px solid rgba(51, 112, 255, 0.3);
  transition: all 0.2s ease;
  word-break: break-all;
  padding: 2px 4px;
  border-radius: 3px;
}

.step-text :deep(.step-link:hover) {
  color: #165DFF;
  border-bottom-color: #165DFF;
  background-color: rgba(51, 112, 255, 0.08);
}

.message-time {
  font-size: 12px;
  color: var(--text-light);
  margin-left: 8px;
  opacity: 0.7;
}

.user-message .message-header {
  flex-direction: row;
}

.user-message .message-time {
  margin-left: 8px;
  margin-right: 0;
}

/* 文档相关样式 */
.document-message {
  display: flex;
  flex-direction: column;
}

.document-action-buttons {
  margin-top: 12px;
}

.success-text {
  color: #16CA9D;
  font-weight: bold;
}

.document-message strong {
  font-weight: 600;
  color: var(--color-text-1);
  display: inline-block;
  min-width: 70px;
}

/* 允许v-html中的样式生效 */
.document-message :deep(a) {
  color: #3370FF;
  text-decoration: none;
}

.document-message :deep(a:hover) {
  text-decoration: underline;
}

/* 移除消息内容的滚动条样式（已在上方隐藏） */

/* 消息操作按钮 */
.message-actions {
  display: flex;
  gap: 8px;
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid rgba(0, 0, 0, 0.06);
}

.action-btn {
  background: transparent;
  border: 1px solid rgba(0, 0, 0, 0.1);
  border-radius: 6px;
  padding: 6px 10px;
  cursor: pointer;
  transition: all 0.2s ease;
  color: #666;
  font-size: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.action-btn:hover {
  background: rgba(0, 0, 0, 0.04);
  border-color: rgba(0, 0, 0, 0.2);
  color: #333;
}

.action-btn.active {
  background: rgba(51, 112, 255, 0.1);
  border-color: rgba(51, 112, 255, 0.3);
  color: #3370FF;
}

.action-btn.delete-btn {
  margin-left: auto;
  color: #f53f3f;
}

.action-btn.delete-btn:hover {
  background: rgba(245, 63, 63, 0.1);
  border-color: rgba(245, 63, 63, 0.3);
}

/* 用户消息操作按钮 */
.user-actions {
  justify-content: flex-end;
}

.user-actions .action-btn:first-child {
  color: #f53f3f;
}

.user-actions .action-btn:first-child:hover {
  background: rgba(245, 63, 63, 0.1);
  border-color: rgba(245, 63, 63, 0.3);
}

/* 编辑模式样式 */
.edit-mode {
  width: 100%;
}

.edit-mode :deep(.arco-textarea) {
  margin-bottom: 8px;
}

.edit-actions {
  display: flex;
  gap: 8px;
  justify-content: flex-end;
}

/* 图片消息样式 */
.image-message {
  display: flex;
  flex-direction: column;
}

.image-gallery {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 12px;
  margin-top: 12px;
}

.image-item {
  position: relative;
  overflow: hidden;
  border-radius: 8px;
  cursor: pointer;
  transition: transform 0.3s ease, box-shadow 0.3s ease;
  background: #f5f5f5;
}

.image-item:hover {
  transform: scale(1.05);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

.image-item img {
  width: 100%;
  height: 300px;
  object-fit: cover;
  display: block;
  transition: opacity 0.3s ease;
}

.image-item img:hover {
  opacity: 0.9;
}

/* 图片加载动画 */
@keyframes imageLoad {
  0% {
    opacity: 0;
    transform: scale(0.95);
  }
  100% {
    opacity: 1;
    transform: scale(1);
  }
}

.image-item img {
  animation: imageLoad 0.4s ease-out;
}

/* Markdown内容样式 */
.markdown-content :deep(pre) {
  background-color: #f6f8fa;
  border-radius: 8px;
  padding: 16px;
  overflow-x: auto;
  margin: 12px 0;
  border: 1px solid #e1e4e8;
  position: relative;
}

.markdown-content :deep(code) {
  font-family: 'SF Mono', Monaco, Consolas, 'Courier New', monospace;
  font-size: 13px;
  line-height: 1.6;
}

.markdown-content :deep(pre code) {
  background-color: transparent;
  padding: 0;
  border: none;
  color: #24292e;
  display: block;
}

/* 代码语言标签样式 */
.markdown-content :deep(.code-header) {
  position: absolute;
  top: 8px;
  right: 12px;
  display: flex;
  gap: 8px;
  align-items: center;
  z-index: 1;
}

.markdown-content :deep(.code-language-label) {
  background-color: rgba(255, 255, 255, 0.9);
  color: #586069;
  font-size: 12px;
  font-weight: 600;
  padding: 4px 10px;
  border-radius: 4px;
  border: 1px solid #e1e4e8;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Helvetica, Arial, sans-serif;
  letter-spacing: 0.5px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.08);
}

.markdown-content :deep(.copy-code-btn) {
  background-color: rgba(255, 255, 255, 0.9);
  color: #586069;
  font-size: 12px;
  font-weight: 500;
  padding: 4px 10px;
  border-radius: 4px;
  border: 1px solid #e1e4e8;
  cursor: pointer;
  transition: all 0.2s ease;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Helvetica, Arial, sans-serif;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.08);
}

.markdown-content :deep(.copy-code-btn:hover) {
  background-color: #f6f8fa;
  border-color: #0366d6;
  color: #0366d6;
  box-shadow: 0 2px 6px rgba(3, 102, 214, 0.2);
}

.markdown-content :deep(.copy-code-btn:active) {
  transform: scale(0.95);
}

.markdown-content :deep(code:not(pre code)) {
  background-color: rgba(175, 184, 193, 0.2);
  padding: 2px 6px;
  border-radius: 4px;
  color: #e83e8c;
  font-size: 90%;
}

.markdown-content :deep(h1),
.markdown-content :deep(h2),
.markdown-content :deep(h3),
.markdown-content :deep(h4),
.markdown-content :deep(h5),
.markdown-content :deep(h6) {
  margin-top: 16px;
  margin-bottom: 8px;
  font-weight: 600;
  line-height: 1.25;
}

.markdown-content :deep(h1) {
  font-size: 1.8em;
  border-bottom: 1px solid #e1e4e8;
  padding-bottom: 8px;
}

.markdown-content :deep(h2) {
  font-size: 1.5em;
  border-bottom: 1px solid #e1e4e8;
  padding-bottom: 8px;
}

.markdown-content :deep(h3) {
  font-size: 1.25em;
}

.markdown-content :deep(ul),
.markdown-content :deep(ol) {
  padding-left: 24px;
  margin: 8px 0;
}

.markdown-content :deep(li) {
  margin: 4px 0;
}

.markdown-content :deep(p) {
  margin: 8px 0;
}

.markdown-content :deep(blockquote) {
  border-left: 4px solid #dfe2e5;
  padding-left: 16px;
  color: #6a737d;
  margin: 8px 0;
}

.markdown-content :deep(a) {
  color: #0366d6;
  text-decoration: none;
}

.markdown-content :deep(a:hover) {
  text-decoration: underline;
}

.markdown-content :deep(table) {
  border-collapse: collapse;
  width: 100%;
  margin: 12px 0;
}

.markdown-content :deep(table th),
.markdown-content :deep(table td) {
  border: 1px solid #dfe2e5;
  padding: 8px 12px;
}

.markdown-content :deep(table th) {
  background-color: #f6f8fa;
  font-weight: 600;
}

.markdown-content :deep(hr) {
  border: none;
  border-top: 1px solid #e1e4e8;
  margin: 16px 0;
}
</style> 