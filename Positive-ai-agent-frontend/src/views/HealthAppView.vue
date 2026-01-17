<template>
  <div class="love-app">
    <app-top-nav 
      app-name="AI 健康助手"
      emoji="🧬"
      theme="health" 
    />
    
    <div class="sidebar-welcome">
      <div class="welcome-card">
        <div class="welcome-content">
          <h3>👩‍⚕️ 你好，我是你的 AI 健康顾问</h3>
          <ul style="list-style: none; padding-left: 0; margin: 0; margin-top: 20px;">
            <li style="margin-bottom: 16px; display: flex; align-items: flex-start;">
              <span style="margin-right: 14px; font-size: 22px;">🧘‍♀️</span>
              <div>
                <strong style="color: #404045; font-size: 15px;">【情绪舒缓】</strong>
                <span style="color: #777780; font-size: 14px; line-height: 1.6; display: block; margin-top: 4px;">提供科学的压力管理方案，帮你疏导情绪，保持身心平衡。</span>
              </div>
            </li>
            <li style="margin-bottom: 16px; display: flex; align-items: flex-start;">
              <span style="margin-right: 14px; font-size: 22px;">🧠</span>
              <div>
                <strong style="color: #404045; font-size: 15px;">【健康答疑】</strong>
                <span style="color: #777780; font-size: 14px; line-height: 1.6; display: block; margin-top: 4px;">基于循证医学视角，客观分析你的健康困惑，给出理性建议。</span>
              </div>
            </li>
            <li style="margin-bottom: 16px; display: flex; align-items: flex-start;">
              <span style="margin-right: 14px; font-size: 22px;">💡</span>
              <div>
                <strong style="color: #404045; font-size: 15px;">【健康科普】</strong>
                <span style="color: #777780; font-size: 14px; line-height: 1.6; display: block; margin-top: 4px;">分享易懂的健康知识与沟通技巧，助你更好地管理自身与家人健康。</span>
              </div>
            </li>
            <li style="margin-bottom: 16px; display: flex; align-items: flex-start;">
              <span style="margin-right: 14px; font-size: 22px;">✨</span>
              <div>
                <strong style="color: #404045; font-size: 15px;">【习惯养成】</strong>
                <span style="color: #777780; font-size: 14px; line-height: 1.6; display: block; margin-top: 4px;">陪伴你建立可持续的健康生活方式，在日常中积累身心活力。</span>
              </div>
            </li>
          </ul>
          <p style="margin-top: 20px; color: #777780; font-size: 14px; line-height: 1.6;">如果你有任何健康相关的疑问、情绪上的困扰，或是需要制定个人健康计划，都可以随时与我交流。</p>
        </div>
        <div class="welcome-image">
          <img src="@/assets/84f1bfd544146d22f888c70a4fa7d5f1.jpg" alt="AI助手" />
        </div>
      </div>
    </div>
    
    <div class="chat-wrapper">
      <div class="chat-container">
      <div class="chat-header">
        <div class="chat-title">
          <span class="chat-icon">🧬</span>
          <h1>AI 健康助手</h1>
        </div>
        <el-button class="clear-btn" plain @click="clearMessages">
          <icon-delete style="margin-right: 6px;" />
          清除记录
        </el-button>
      </div>
      
      <div class="quick-prompts" v-if="showQuickPrompts">
        <h2 class="prompts-title">有什么我能帮你的吗？</h2>
        <div class="prompt-row">
          <button class="prompt-btn" @click="sendMessage('今天有点累，健康助手能聊聊吗？')">今天有点累，健康助手能聊聊吗？</button>
          <button class="prompt-btn" @click="sendMessage('最近压力好大，怎么缓解？')">最近压力好大，怎么缓解？</button>
        </div>
        <div class="prompt-row">
          <button class="prompt-btn" @click="sendMessage('眼睛不舒服，怎么办')">眼睛不舒服，怎么办</button>
          <button class="prompt-btn" @click="sendMessage('感觉很迷茫，能给我点建议吗？')">感觉很迷茫，能给我点建议吗？</button>
          <button class="prompt-btn" @click="sendMessage('睡眠质量差，如何改善？')">睡眠质量差，如何改善？</button>
        </div>
        <div class="prompt-row">
          <button class="prompt-btn" @click="sendMessage('帮我规划一个放松的周末吧')">帮我规划一个放松的周末吧</button>
          <button class="prompt-btn" @click="sendMessage('推荐一些减压小技巧吧')">推荐一些减压小技巧吧</button>
          <button class="prompt-btn" @click="sendMessage('我想记录一下今天的心情')">我想记录一下今天的心情</button>
        </div>
        <div class="prompt-row">
          <button class="prompt-btn" @click="sendMessage('我们来玩个健康小问答！')">我们来玩个健康小问答！</button>
          <button class="prompt-btn" @click="sendMessage('帮我想一句积极语录')">帮我想一句积极语录</button>
        </div>
      </div>
      
      <div class="chat-content">
        <chat-message
          v-for="(message, index) in messages"
          :key="index"
          :text="message.content"
          :is-user="message.isUser"
          :sender-name="message.isUser ? '我' : '健康助手'"
          :timestamp="message.timestamp"
        />
        
        <div v-if="isLoading" class="typing-indicator">
          <a-spin dot />
          <span>健康助手正在回复...</span>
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
          <h3>✨ 此刻疗愈角</h3>
          <ul style="list-style: none; padding-left: 0; margin: 0; margin-top: 20px;">
            <li style="margin-bottom: 16px; display: flex; align-items: flex-start;">
              <span style="margin-right: 14px; font-size: 22px;">🍎</span>
              <span style="color: #404045; font-size: 15px; line-height: 1.6;">吃一颗清甜的水果，补充满满维 C</span>
            </li>
            <li style="margin-bottom: 16px; display: flex; align-items: flex-start;">
              <span style="margin-right: 14px; font-size: 22px;">🎧</span>
              <span style="color: #404045; font-size: 15px; line-height: 1.6;">听一首治愈的轻音乐，让思绪慢下来</span>
            </li>
            <li style="margin-bottom: 16px; display: flex; align-items: flex-start;">
              <span style="margin-right: 14px; font-size: 22px;">🛋️</span>
              <span style="color: #404045; font-size: 15px; line-height: 1.6;">靠在舒服的地方，发 5 分钟的呆</span>
            </li>
          </ul>
        </div>
        <div class="welcome-image">
          <img src="@/assets/46449ff58bcad59536ab8231e6cf4167.jpg" alt="AI助手" />
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { onBeforeUnmount, ref, watch, nextTick } from 'vue';
import ChatMessage from '@/components/ChatMessage.vue';
import AppTopNav from '@/components/AppTopNav.vue';
import { connectToHealthChat } from '@/api/api.js';
import { getOrCreateChatId } from '@/utils/uuid';
import { IconHeart, IconDelete } from '@arco-design/web-vue/es/icon';

export default {
  name: 'HealthAppView',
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
    
    chatId.value = getOrCreateChatId('health_app_chat_id');
    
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
      // 先保存消息内容（优先使用传入的message，否则使用inputValue）
      const messageToSend = (message && message.trim()) ? message : inputValue.value;
      
      if (!messageToSend || !messageToSend.trim() || isLoading.value) return;
      
      // 隐藏快捷按钮
      showQuickPrompts.value = false;
      
      // 立即清空输入框（同步操作）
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
      
      const eventSource = connectToHealthChat(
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
    radial-gradient(circle at 10% 10%, rgba(76, 175, 80, 0.03) 0%, transparent 50%),
    radial-gradient(circle at 90% 90%, rgba(129, 199, 132, 0.04) 0%, transparent 50%);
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
  background-color: #f0f9f4;
  border-radius: 18px;
  padding: 36px 40px;
  border: 1px solid rgba(76, 175, 80, 0.12);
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
  box-shadow: 0 12px 40px rgba(76, 175, 80, 0.2);
  border-color: rgba(76, 175, 80, 0.25);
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
    rgba(76, 175, 80, 0.2) 30%, 
    rgba(76, 175, 80, 0.2) 70%, 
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
  background-color: #f0f9f4;
  border-radius: 18px;
  padding: 36px 40px;
  border: 1px solid rgba(76, 175, 80, 0.12);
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
  box-shadow: 0 12px 40px rgba(76, 175, 80, 0.2);
  border-color: rgba(76, 175, 80, 0.25);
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
    rgba(76, 175, 80, 0.2) 30%, 
    rgba(76, 175, 80, 0.2) 70%, 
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
  background: linear-gradient(90deg, rgb(76, 175, 80), transparent);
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
  background: #f0f9f4;
  border-color: rgba(76, 175, 80, 0.3);
  color: #4caf50;
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(76, 175, 80, 0.15);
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
  background: linear-gradient(90deg, rgba(76, 175, 80, 0.5), transparent);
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
  background-color: #f0f9f4;
  border-color: rgb(76, 175, 80);
  color: rgb(76, 175, 80);
  border-radius: 20px;
  padding: 8px 20px;
  transition: all 0.3s ease;
}

.chat-header .clear-btn:hover {
  background-color: rgba(76, 175, 80, 0.2);
  border-color: rgb(76, 175, 80);
  color: rgb(76, 175, 80);
  box-shadow: 0 4px 12px rgba(76, 175, 80, 0.3);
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
  color: rgba(76, 175, 80, 0.8);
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
