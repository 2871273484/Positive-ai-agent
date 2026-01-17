<template>
  <div class="love-app">
    <app-top-nav 
      app-name="AI 编程助手"
      emoji="💻"
      theme="programming"
    />
    
    <div class="sidebar-welcome">
      <div class="welcome-card">
        <div class="welcome-content">
          <h3>✨ 你不是一个人在敲代码</h3>
          <p style="margin-bottom: 20px; margin-top: 12px; color: #777780; font-size: 15px;">我可以帮助你:</p>
          <ul style="list-style: none; padding-left: 0; margin: 0;">
            <li style="margin-bottom: 16px; display: flex; align-items: flex-start;">
              <span style="margin-right: 14px; font-size: 22px;">🐛</span>
              <span style="color: #404045; font-size: 15px; line-height: 1.6;">倾听你 debug 到崩溃的烦恼，帮你找到问题突破口</span>
            </li>
            <li style="margin-bottom: 16px; display: flex; align-items: flex-start;">
              <span style="margin-right: 14px; font-size: 22px;">🧠</span>
              <span style="color: #404045; font-size: 15px; line-height: 1.6;">陪你梳理混乱的思路，一起捋清编程的逻辑脉络</span>
            </li>
            <li style="margin-bottom: 16px; display: flex; align-items: flex-start;">
              <span style="margin-right: 14px; font-size: 22px;">⚡</span>
              <span style="color: #404045; font-size: 15px; line-height: 1.6;">分享实用的小技巧，让敲代码变得更有趣</span>
            </li>
            <li style="margin-bottom: 16px; display: flex; align-items: flex-start;">
              <span style="margin-right: 14px; font-size: 22px;">✨</span>
              <span style="color: #404045; font-size: 15px; line-height: 1.6;">见证你每一个功能的实现，为你的每一次进步喝彩</span>
            </li>
          </ul>
          <p style="margin-top: 20px; color: #777780; font-size: 15px; line-height: 1.6;">不管是深夜赶项目、日常学技术，还是只想吐槽开发日常，我都在！</p>
        </div>
        <div class="welcome-image">
          <img src="@/assets/56d502c3b7937e07c26b7d19464adc8b.jpg" alt="AI助手" />
        </div>
      </div>
    </div>
    
    <div class="chat-wrapper">
      <div class="chat-container">
      <div class="chat-header">
        <div class="chat-title">
          <span class="chat-icon">💻</span>
          <h1>AI 编程助手</h1>
        </div>
        <el-button class="clear-btn" plain @click="clearMessages">
          <icon-delete style="margin-right: 6px;" />
          清除记录
        </el-button>
      </div>
      
      <div class="quick-prompts" v-if="showQuickPrompts">
        <h2 class="prompts-title">有什么我能帮你的吗？</h2>
        <div class="prompt-row">
          <button class="prompt-btn" @click="sendMessage('今天debug到崩溃，能陪我捋捋吗？')">今天debug到崩溃，能陪我捋捋吗？</button>
          <button class="prompt-btn" @click="sendMessage('最近项目压力好大，代码越写越乱怎么优化？')">最近项目压力好大，代码越写越乱怎么优化？</button>
        </div>
        <div class="prompt-row">
          <button class="prompt-btn" @click="sendMessage('学新框架感觉很迷茫，能给我点学习建议吗？')">学新框架感觉很迷茫，能给我点学习建议吗？</button>
          <button class="prompt-btn" @click="sendMessage('和同事对代码逻辑吵了架，我该怎么协调？')">和同事对代码逻辑吵了架，我该怎么协调？</button>
          <button class="prompt-btn" @click="sendMessage('帮我规划一个高效的代码重构周末吧')">帮我规划一个高效的代码重构周末吧</button>
        </div>
        <div class="prompt-row">
          <button class="prompt-btn" @click="sendMessage('我想记录一下今天的开发踩坑日志')">我想记录一下今天的开发踩坑日志</button>
          <button class="prompt-btn" @click="sendMessage('给我讲个编程相关的冷笑话吧')">给我讲个编程相关的冷笑话吧</button>
          <button class="prompt-btn" @click="sendMessage('我们来玩个代码接龙的文字游戏！')">我们来玩个代码接龙的文字游戏！</button>
        </div>
        <div class="prompt-row">
          <button class="prompt-btn" @click="sendMessage('帮我想一句编程er的个性签名')">帮我想一句编程er的个性签名</button>
        </div>
      </div>
      
      <div class="chat-content">
        <chat-message
          v-for="(message, index) in messages"
          :key="index"
          :text="message.content"
          :is-user="message.isUser"
          :sender-name="message.isUser ? '我' : '编程助手'"
          :timestamp="message.timestamp"
        />
        
        <div v-if="isLoading" class="typing-indicator">
          <a-spin dot />
          <span>编程助手正在回复...</span>
        </div>
      </div>
      
      <div class="chat-input">
        <a-input-search
          v-model:value="inputValue"
          placeholder="有问题尽管问我"
          enter-button="发送"
          size="large"
          :loading="isLoading"
          :disabled="isLoading"
          @search="() => sendMessage(inputValue)"
          @keydown="handleKeydown"
        />
      </div>
      </div>
    </div>
    
    <div class="sidebar-right">
      <div class="welcome-card">
        <div class="welcome-content">
          <h3>💻 此刻调试角</h3>
          <ul style="list-style: none; padding-left: 0; margin: 0; margin-top: 20px;">
            <li style="margin-bottom: 16px; display: flex; align-items: flex-start;">
              <span style="margin-right: 14px; font-size: 22px;">🔍</span>
              <span style="color: #404045; font-size: 15px; line-height: 1.6;">查一段报错堆栈信息</span>
            </li>
            <li style="margin-bottom: 16px; display: flex; align-items: flex-start;">
              <span style="margin-right: 14px; font-size: 22px;">⚙️</span>
              <span style="color: #404045; font-size: 15px; line-height: 1.6;">理一理代码逻辑漏洞</span>
            </li>
            <li style="margin-bottom: 16px; display: flex; align-items: flex-start;">
              <span style="margin-right: 14px; font-size: 22px;">📝</span>
              <span style="color: #404045; font-size: 15px; line-height: 1.6;">补几行优化代码片段</span>
            </li>
            <li style="margin-bottom: 16px; display: flex; align-items: flex-start;">
              <span style="margin-right: 14px; font-size: 22px;">🎧</span>
              <span style="color: #404045; font-size: 15px; line-height: 1.6;">听一首专注的白噪音</span>
            </li>
            <li style="margin-bottom: 16px; display: flex; align-items: flex-start;">
              <span style="margin-right: 14px; font-size: 22px;">🖱️</span>
              <span style="color: #404045; font-size: 15px; line-height: 1.6;">理一理混乱的代码结构</span>
            </li>
            <li style="margin-bottom: 16px; display: flex; align-items: flex-start;">
              <span style="margin-right: 14px; font-size: 22px;">🌟</span>
              <span style="color: #404045; font-size: 15px; line-height: 1.6;">跑通一个小功能模块</span>
            </li>
          </ul>
          <p style="margin-top: 20px; color: #777780; font-size: 15px; line-height: 1.6;">我们一起，把难题逐个击破</p>
        </div>
        <div class="welcome-image">
          <img src="@/assets/f2d2f3e6d85b45946fb2ada208c1c3c8.jpg" alt="AI助手" />
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { onBeforeUnmount, ref, watch, nextTick } from 'vue';
import ChatMessage from '@/components/ChatMessage.vue';
import AppTopNav from '@/components/AppTopNav.vue';
import { connectToProgrammingChat } from '@/api/api.js';
import { getOrCreateChatId } from '@/utils/uuid';
import { IconHeart, IconDelete } from '@arco-design/web-vue/es/icon';

export default {
  name: 'ProgrammingAppView',
  components: {
    ChatMessage,
    AppTopNav,
    IconHeart,
    IconDelete
  },
  setup() {
    const chatId = ref('');
    const currentEventSource = ref(null);
    const inputValue = ref('');
    const isLoading = ref(false);
    const messages = ref([]);
    const showQuickPrompts = ref(true);
    
    chatId.value = getOrCreateChatId('programming_app_chat_id');
    
    const loadMessages = () => {
      const savedMessages = localStorage.getItem(`chat_messages_${chatId.value}`);
      if (savedMessages) {
        messages.value = JSON.parse(savedMessages);
        if (messages.value.length > 0) {
          showQuickPrompts.value = false;
        }
      }
    };
    
    const saveMessages = () => {
      localStorage.setItem(`chat_messages_${chatId.value}`, JSON.stringify(messages.value));
    };
    
    loadMessages();
    
    const clearMessages = () => {
      if (window.confirm('你确定要清除所有聊天记录吗？此操作不可恢复。')) {
        messages.value = [];
        localStorage.removeItem(`chat_messages_${chatId.value}`);
        showQuickPrompts.value = true;
      }
    };
    
    const scrollToBottom = () => {
      nextTick(() => {
        const chatContent = document.querySelector('.chat-content');
        if (chatContent) {
          chatContent.scrollTo({
            top: chatContent.scrollHeight,
            behavior: 'smooth'
          });
        }
      });
    };

    watch(() => messages.value.length, () => {
      scrollToBottom();
    });

    watch(() => messages.value[messages.value.length - 1]?.content, () => {
      if (messages.value.length > 0) {
        scrollToBottom();
      }
    });
    
    const handleKeydown = (e) => {
      if (e.key === 'Enter') {
        if (e.shiftKey) {
          inputValue.value += '\n';
          e.preventDefault();
        } else if (!isLoading.value) {
          sendMessage(inputValue.value);
          e.preventDefault();
        }
      }
    };
    
    const sendMessage = (message) => {
      // 先保存消息内容
      const messageToSend = message || inputValue.value;
      
      if (!messageToSend.trim() || isLoading.value) return;
      
      // 隐藏快捷按钮
      showQuickPrompts.value = false;
      
      // 立即清空输入框
      inputValue.value = '';
      
      const userMessage = {
        content: messageToSend,
        isUser: true,
        timestamp: Date.now()
      };
      messages.value.push(userMessage);
      saveMessages();
      
      isLoading.value = true;
      
      if (currentEventSource.value) {
        currentEventSource.value.close();
      }
      
      let accumulatedResponse = '';
      
      const eventSource = connectToProgrammingChat(
        messageToSend,
        chatId.value,
        (data) => {
          accumulatedResponse += data;
          
          const aiMessageIndex = messages.value.findIndex(
            msg => !msg.isUser && msg.timestamp > userMessage.timestamp
          );
          
          if (aiMessageIndex !== -1) {
            messages.value[aiMessageIndex].content = accumulatedResponse;
          } else {
            const aiMessage = {
              content: accumulatedResponse,
              isUser: false,
              timestamp: Date.now()
            };
            messages.value.push(aiMessage);
          }
          
          saveMessages();
        },
        (error) => {
          console.error('SSE连接错误:', error);
          isLoading.value = false;
        }
      );
      
      eventSource.addEventListener('done', () => {
        isLoading.value = false;
        eventSource.close();
      });
      
      currentEventSource.value = eventSource;
    };
    
    onBeforeUnmount(() => {
      if (currentEventSource.value) {
        currentEventSource.value.close();
        currentEventSource.value = null;
      }
    });
    
    return {
      chatId,
      inputValue,
      isLoading,
      messages,
      sendMessage,
      clearMessages,
      handleKeydown,
      IconHeart,
      showQuickPrompts
    };
  }
};
</script>

<style scoped>
.love-app {
  height: 100%;
  display: flex;
  flex-direction: column;
  background-color: var(--color-off-white);
  position: relative;
  overflow: hidden;
}

.love-app::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background-image: 
    radial-gradient(circle at 10% 10%, rgba(156, 39, 176, 0.03) 0%, transparent 50%),
    radial-gradient(circle at 90% 90%, rgba(186, 104, 200, 0.04) 0%, transparent 50%);
  pointer-events: none;
  z-index: 0;
}

.sidebar-welcome {
  position: fixed;
  left: 8px;
  top: 100px;
  width: 520px;
  z-index: 10;
  height: calc(100vh - 120px);
  overflow: hidden;
}

.welcome-card {
  background-color: #f3e5f5;
  border-radius: 18px;
  padding: 36px 40px;
  border: 1px solid rgba(156, 39, 176, 0.12);
  box-shadow: var(--shadow-soft);
  transition: all 0.3s ease;
  position: relative;
  overflow: hidden;
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.welcome-card:hover {
  transform: translateY(-8px);
  box-shadow: 0 12px 40px rgba(156, 39, 176, 0.2);
  border-color: rgba(156, 39, 176, 0.25);
}

.welcome-card::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 1px;
  background: linear-gradient(
    90deg, 
    transparent, 
    rgba(156, 39, 176, 0.2) 30%, 
    rgba(156, 39, 176, 0.2) 70%, 
    transparent
  );
}

.welcome-content {
  flex-shrink: 0;
}

.welcome-card h3 {
  font-size: 22px;
  font-weight: 600;
  color: #404045;
  margin: 0 0 16px 0;
}

.welcome-image {
  flex: 1;
  display: flex;
  align-items: flex-end;
  justify-content: center;
  margin-top: 24px;
  overflow: hidden;
}

.welcome-image img {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
  opacity: 0.9;
}

.sidebar-right {
  position: fixed;
  right: 8px;
  top: 100px;
  width: 520px;
  z-index: 10;
  height: calc(100vh - 120px);
  overflow: hidden;
}

.sidebar-right .welcome-card {
  background-color: #f3e5f5;
  border-radius: 18px;
  padding: 36px 40px;
  border: 1px solid rgba(156, 39, 176, 0.12);
  box-shadow: var(--shadow-soft);
  transition: all 0.3s ease;
  position: relative;
  overflow: hidden;
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.sidebar-right .welcome-card:hover {
  transform: translateY(-8px);
  box-shadow: 0 12px 40px rgba(156, 39, 176, 0.2);
  border-color: rgba(156, 39, 176, 0.25);
}

.sidebar-right .welcome-card::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 1px;
  background: linear-gradient(
    90deg, 
    transparent, 
    rgba(156, 39, 176, 0.2) 30%, 
    rgba(156, 39, 176, 0.2) 70%, 
    transparent
  );
}

.chat-wrapper {
  flex: 1;
  display: flex;
  justify-content: center;
  align-items: flex-start;
  position: relative;
  z-index: 1;
  overflow: hidden;
}

.chat-container {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  max-width: 900px;
  width: 100%;
  padding: 32px;
  height: 100%;
}

.chat-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding-bottom: 20px;
  border-bottom: 1px solid var(--color-mid-gray);
  position: relative;
}

.chat-header::after {
  content: '';
  position: absolute;
  bottom: -1px;
  left: 0;
  width: 100px;
  height: 2px;
  background: linear-gradient(90deg, rgb(156, 39, 176), transparent);
}

.quick-prompts {
  margin-bottom: 20px;
}

.prompts-title {
  font-size: 20px;
  font-weight: 600;
  color: #404045;
  text-align: center;
  margin-bottom: 24px;
}

.prompt-row {
  display: flex;
  gap: 12px;
  margin-bottom: 12px;
  flex-wrap: wrap;
  justify-content: center;
}

.prompt-row.offset-row {
  padding-left: 60px;
  padding-right: 60px;
}

.prompt-btn {
  background: #f5f5f5;
  border: 1px solid #e0e0e0;
  border-radius: 20px;
  padding: 10px 18px;
  font-size: 14px;
  color: #666;
  cursor: pointer;
  transition: all 0.3s ease;
  white-space: nowrap;
}

.prompt-btn:hover {
  background: #f3e5f5;
  border-color: rgba(156, 39, 176, 0.3);
  color: #9c27b0;
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(156, 39, 176, 0.15);
}

.chat-title {
  display: flex;
  align-items: center;
  margin-bottom: 0;
}

.chat-icon {
  font-size: 26px;
  margin-right: 14px;
  position: relative;
  z-index: 1;
}

.chat-title h1 {
  font-size: 22px;
  font-weight: 600;
  color: var(--text-primary);
  margin: 0;
  letter-spacing: 0.4px;
  position: relative;
}

.chat-title h1::after {
  content: '';
  position: absolute;
  bottom: -4px;
  left: 0;
  width: 40%;
  height: 2px;
  background: linear-gradient(90deg, rgba(156, 39, 176, 0.5), transparent);
  opacity: 0.7;
}

.chat-content {
  flex: 1;
  overflow-y: auto;
  padding-right: 12px;
  scrollbar-width: thin;
  scrollbar-color: var(--color-mid-gray) transparent;
}

.chat-content::-webkit-scrollbar {
  width: 8px;
}

.chat-content::-webkit-scrollbar-track {
  background: transparent;
}

.chat-content::-webkit-scrollbar-thumb {
  background-color: var(--color-mid-gray);
  border-radius: 10px;
  border: 3px solid var(--color-off-white);
}

.chat-input {
  margin-top: 24px;
  position: relative;
}

.chat-header .clear-btn {
  background-color: #f3e5f5;
  border-color: rgb(156, 39, 176);
  color: rgb(156, 39, 176);
  border-radius: 20px;
  padding: 8px 20px;
  transition: all 0.3s ease;
}

.chat-header .clear-btn:hover {
  background-color: rgba(156, 39, 176, 0.2);
  border-color: rgb(156, 39, 176);
  color: rgb(156, 39, 176);
  box-shadow: 0 4px 12px rgba(156, 39, 176, 0.3);
  transform: translateY(-2px);
}

.typing-indicator {
  display: flex;
  align-items: center;
  padding: 10px 20px;
  margin-bottom: 20px;
  gap: 12px;
  color: var(--text-secondary);
  font-size: 15px;
  background-color: rgba(255, 255, 255, 0.7);
  border-radius: 12px;
  box-shadow: var(--shadow-soft);
  backdrop-filter: blur(5px);
  animation: fadeScale 0.4s ease-out;
}

.typing-indicator :deep(.arco-spin-dot) {
  color: rgba(156, 39, 176, 0.8);
}

@keyframes fadeScale {
  0% {
    opacity: 0;
    transform: scale(0.8);
  }
  100% {
    opacity: 1;
    transform: scale(1);
  }
}
</style>
