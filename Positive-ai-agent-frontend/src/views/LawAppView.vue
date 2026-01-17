<template>
  <div class="love-app">
    <app-top-nav 
      app-name="AI 法律顾问"
      emoji="⚖️"
      theme="law" 
    />
    
    <div class="sidebar-welcome">
      <div class="welcome-card">
        <div class="welcome-content">
          <h3>你好呀，我是你的法律贴心助手😊</h3>
          <ul style="list-style: none; padding-left: 0; margin: 0; margin-top: 20px;">
            <li style="margin-bottom: 16px; display: flex; align-items: flex-start;">
              <span style="margin-right: 14px; font-size: 22px;">💬</span>
              <span style="color: #404045; font-size: 15px; line-height: 1.6;">遇到了麻烦不知道怎么办？别慌，我来陪你一起梳理。</span>
            </li>
            <li style="margin-bottom: 16px; display: flex; align-items: flex-start;">
              <span style="margin-right: 14px; font-size: 22px;">🛡️</span>
              <span style="color: #404045; font-size: 15px; line-height: 1.6;">被公司无故辞退？租房遇到黑中介？我帮你找到最适合的解决办法。</span>
            </li>
            <li style="margin-bottom: 16px; display: flex; align-items: flex-start;">
              <span style="margin-right: 14px; font-size: 22px;">📜</span>
              <span style="color: #404045; font-size: 15px; line-height: 1.6;">看不懂合同里的弯弯绕绕？我用大白话讲给你听。</span>
            </li>
            <li style="margin-bottom: 16px; display: flex; align-items: flex-start;">
              <span style="margin-right: 14px; font-size: 22px;">🤝</span>
              <span style="color: #404045; font-size: 15px; line-height: 1.6;">想给家人一份法律保障？我也能帮你出谋划策。</span>
            </li>
          </ul>
          <p style="margin-top: 20px; color: #777780; font-size: 15px; line-height: 1.6;">不用怕复杂的法律术语，也不用独自面对难题，我在这里，做你身边靠谱的法律伙伴。</p>
        </div>
        <div class="welcome-image">
          <img src="@/assets/ccc0eefa23d8357d78cc8638f95495da.jpg" alt="AI助手" />
        </div>
      </div>
    </div>
    
    <div class="chat-wrapper">
      <div class="chat-container">
      <div class="chat-header">
        <div class="chat-title">
          <span class="chat-icon">⚖️</span>
          <h1>AI 法律顾问</h1>
        </div>
        <el-button class="clear-btn" plain @click="clearMessages">
          <icon-delete style="margin-right: 6px;" />
          清除记录
        </el-button>
      </div>
      
      <div class="quick-prompts" v-if="showQuickPrompts">
        <h2 class="prompts-title">有什么法律问题能帮你吗？</h2>
        <div class="prompt-row">
          <button class="prompt-btn" @click="sendMessage('合同纠纷如何处理？')">合同纠纷如何处理？</button>
          <button class="prompt-btn" @click="sendMessage('劳动仲裁流程是什么？')">劳动仲裁流程是什么？</button>
          <button class="prompt-btn" @click="sendMessage('租房合同需要注意什么？')">租房合同需要注意什么？</button>
        </div>
        <div class="prompt-row">
          <button class="prompt-btn" @click="sendMessage('如何写借条才合法？')">如何写借条才合法？</button>
          <button class="prompt-btn" @click="sendMessage('被侵权了怎么维权？')">被侵权了怎么维权？</button>
          <button class="prompt-btn" @click="sendMessage('法律咨询需要准备哪些材料？')">法律咨询需要准备哪些材料？</button>
        </div>
        <div class="prompt-row">
          <button class="prompt-btn" @click="sendMessage('帮我解读法律条文')">帮我解读法律条文</button>
          <button class="prompt-btn" @click="sendMessage('公司注册有哪些法律要求？')">公司注册有哪些法律要求？</button>
        </div>
      </div>
      
      <div class="chat-content">
        <chat-message
          v-for="(message, index) in messages"
          :key="index"
          :text="message.content"
          :is-user="message.isUser"
          :sender-name="message.isUser ? '我' : '法律顾问'"
          :timestamp="message.timestamp"
        />
        
        <div v-if="isLoading" class="typing-indicator">
          <a-spin dot />
          <span>法律顾问正在回复...</span>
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
          <h3>⚖️ 此刻安心站</h3>
          <ul style="list-style: none; padding-left: 0; margin: 0; margin-top: 20px;">
            <li style="margin-bottom: 16px; display: flex; align-items: flex-start;">
              <span style="margin-right: 14px; font-size: 22px;">📜</span>
              <span style="color: #404045; font-size: 15px; line-height: 1.6;">查一条相关的法律条文</span>
            </li>
            <li style="margin-bottom: 16px; display: flex; align-items: flex-start;">
              <span style="margin-right: 14px; font-size: 22px;">💡</span>
              <span style="color: #404045; font-size: 15px; line-height: 1.6;">看一个相似的案例解析</span>
            </li>
            <li style="margin-bottom: 16px; display: flex; align-items: flex-start;">
              <span style="margin-right: 14px; font-size: 22px;">📝</span>
              <span style="color: #404045; font-size: 15px; line-height: 1.6;">记一个实用的维权提示</span>
            </li>
          </ul>
          <p style="margin-top: 20px; color: #777780; font-size: 15px; line-height: 1.6;">我们一起，把难题拆解清楚</p>
        </div>
        <div class="welcome-image">
          <img src="@/assets/7b540ef8abf149de4b3f1eed5d9e5824.jpg" alt="AI助手" />
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { onBeforeUnmount, ref, watch, nextTick } from 'vue';
import ChatMessage from '@/components/ChatMessage.vue';
import AppTopNav from '@/components/AppTopNav.vue';
import { connectToLawChat } from '@/api/api.js';
import { getOrCreateChatId } from '@/utils/uuid';
import { IconHeart, IconDelete } from '@arco-design/web-vue/es/icon';

export default {
  name: 'LawAppView',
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
    
    chatId.value = getOrCreateChatId('law_app_chat_id');
    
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
      
      const eventSource = connectToLawChat(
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
    radial-gradient(circle at 10% 10%, rgba(33, 150, 243, 0.03) 0%, transparent 50%),
    radial-gradient(circle at 90% 90%, rgba(100, 181, 246, 0.04) 0%, transparent 50%);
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
  background-color: #e3f2fd;
  border-radius: 18px;
  padding: 36px 40px;
  border: 1px solid rgba(33, 150, 243, 0.12);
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
  box-shadow: 0 12px 40px rgba(33, 150, 243, 0.2);
  border-color: rgba(33, 150, 243, 0.25);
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
    rgba(33, 150, 243, 0.2) 30%, 
    rgba(33, 150, 243, 0.2) 70%, 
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
  background-color: #e3f2fd;
  border-radius: 18px;
  padding: 36px 40px;
  border: 1px solid rgba(33, 150, 243, 0.12);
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
  box-shadow: 0 12px 40px rgba(33, 150, 243, 0.2);
  border-color: rgba(33, 150, 243, 0.25);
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
    rgba(33, 150, 243, 0.2) 30%, 
    rgba(33, 150, 243, 0.2) 70%, 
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
  background: linear-gradient(90deg, rgb(33, 150, 243), transparent);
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
  background: #e3f2fd;
  border-color: rgba(33, 150, 243, 0.3);
  color: #2196f3;
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(33, 150, 243, 0.15);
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
  background: linear-gradient(90deg, rgba(33, 150, 243, 0.5), transparent);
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
  background-color: #e3f2fd;
  border-color: rgb(33, 150, 243);
  color: rgb(33, 150, 243);
  border-radius: 20px;
  padding: 8px 20px;
  transition: all 0.3s ease;
}

.chat-header .clear-btn:hover {
  background-color: rgba(33, 150, 243, 0.2);
  border-color: rgb(33, 150, 243);
  color: rgb(33, 150, 243);
  box-shadow: 0 4px 12px rgba(33, 150, 243, 0.3);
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
  color: rgba(33, 150, 243, 0.8);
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
