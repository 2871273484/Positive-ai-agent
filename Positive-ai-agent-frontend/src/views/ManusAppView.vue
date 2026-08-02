<template>
  <div class="manus-app" :class="{ 'dark-mode': isDarkMode }">
    <!-- 侧边栏天气效果 -->
    <sidebar-weather-effect :effect="weatherEffect" />
    
    <!-- 顶部导航栏 -->
    <app-top-nav 
      app-name="Positive AI Agent"
      emoji="🤖"
      theme="manus"
      @theme-change="handleThemeChange"
    />
    
    <!-- 左侧固定欢迎卡片 -->
    <div class="sidebar-welcome">
      <div class="welcome-card">
        <div class="welcome-image-grid">
          <img src="@/assets/70269b16ba00cd7d7235bb9f65447066.jpg" alt="AI助手" />
          <img src="@/assets/8de99e83a1883b97b94bf7b94e5ba4a4.jpg" alt="AI助手" />
          <img src="@/assets/a7a44c4bdbbad4e79da99f4a9cc296e7.jpg" alt="AI助手" />
          <img src="@/assets/0b3aa73d09063cb6fe356a1b0cda038d.jpg" alt="AI助手" />
        </div>
      </div>
    </div>
    
    <!-- 中间聊天区域 -->
    <div class="chat-wrapper">
      <div class="chat-container">
      <div class="chat-header">
        <div class="chat-title">
          <span class="chat-icon">🤖</span>
          <h1>Positive AI Agent</h1>
        </div>
        
        <!-- 问候语和天气 -->
        <div class="header-center">
          <div class="greeting" v-if="checkLogin()">{{ greeting }}, {{ userName }}</div>
          <div class="weather-info" @click="openMSNWeather" title="点击查看详细天气">
            <span class="city-name">{{ cityName }}</span>
            <span class="weather-icon">{{ weatherIcon }}</span>
            <span class="temperature">{{ temperature }}°</span>
          </div>
        </div>
        
        <el-button class="clear-btn" plain @click="clearMessages">
          <icon-delete style="margin-right: 6px;" />
          清除对话历史
        </el-button>
      </div>
      
      <!-- 快捷提示按钮 -->
      <div class="quick-prompts" v-if="showQuickPrompts">
        <h2 class="prompts-title">有什么我能帮你的吗？</h2>
        <div class="prompt-row">
          <button class="prompt-btn" @click="sendMessage('帮我搜索一下故宫图片')">帮我搜索一下故宫图片</button>
          <button class="prompt-btn" @click="sendMessage('1231*4651')">1231*4651</button>
          <button class="prompt-btn" @click="sendMessage('下载一个小狗图片')">下载一个小狗图片</button>
        </div>
        <div class="prompt-row offset-row">
          <button class="prompt-btn" @click="sendMessage('搜一下上海适合约会的地方，并搜索一些图片，把这些以PDF给我')">搜一下上海适合约会的地方，并搜索一些图片，把这些以PDF给我</button>
          <button class="prompt-btn" @click="sendMessage('搜一下南京天气')">搜一下南京天气</button>
          <button class="prompt-btn" @click="sendMessage('搜索一下JAVA学习路线，PDF给我')">搜索一下JAVA学习路线</button>
        </div>
        <div class="prompt-row">
          <button class="prompt-btn" @click="sendMessage('帮我搜索一下小猫图片')">帮我搜索一下小猫图片</button>
          <button class="prompt-btn" @click="sendMessage('帮我规划一下南京三日游，并搜索一些南京景点图片，然后全部以PDF返回给我')">帮我规划一下南京三日游，并搜索一些南京景点图片，然后全部以PDF返回给我</button>
          <button class="prompt-btn" @click="sendMessage('奔驰S级梅赛德斯')">奔驰S级梅赛德斯</button>
        </div>
      </div>
      
      <div class="chat-content">
        <chat-message
          v-for="(message, index) in messages"
          :key="index"
          :text="message.content"
          :is-user="message.isUser"
          :sender-name="message.isUser ? userName : 'Positive AI Agent'"
          :timestamp="message.timestamp"
          :ai-emoji="'🤖'"
          :user-avatar="userAvatar"
          :show-actions="true"
          :message-index="index"
          @regenerate="handleRegenerate"
          @delete="handleDeleteMessage"
          @edit="handleEditMessage"
        />
        
        <div v-if="isLoading" class="typing-indicator">
          <a-spin dot />
          <span>{{ loadingHint || 'Positive AI Agent正在回复...' }}</span>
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
    
    <!-- 右侧固定卡片 -->
    <div class="sidebar-right">
      <div class="welcome-card">
        <div class="welcome-image-grid">
          <img src="@/assets/7efd1cd5065fd92baee203d1d2bc12e4.jpg" alt="AI助手" />
          <img src="@/assets/ee049ae933a43b843cfe0b2bb5e3a990.jpg" alt="AI助手" />
          <img src="@/assets/01eb7b9924ef7ae68bd911fb6a71bde9.jpg" alt="AI助手" />
          <img src="@/assets/4a24a0667ffa7b534b720670bb271fe1.jpg" alt="AI助手" />
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { onBeforeUnmount, ref, watch, nextTick } from 'vue';
import { useRouter } from 'vue-router';
import ChatMessage from '@/components/ChatMessage.vue';
import AppTopNav from '@/components/AppTopNav.vue';
import SidebarWeatherEffect from '@/components/SidebarWeatherEffect.vue';
import { connectToManusChat, assertSession } from '@/api/api.js';
import { getOrCreateChatId } from '@/utils/uuid';
import { createChatHistoryStore } from '@/utils/chatHistoryStore';
import { IconRobot, IconDelete } from '@arco-design/web-vue/es/icon';
import { Modal } from '@arco-design/web-vue';

export default {
  name: 'ManusAppView',
  components: {
    ChatMessage,
    AppTopNav,
    SidebarWeatherEffect,
    IconRobot,
    IconDelete
  },
  setup() {
    const router = useRouter();
    const chatId = ref('');
    const currentEventSource = ref(null);
    const inputValue = ref('');
    const isLoading = ref(false);
    const loadingHint = ref('');
    const messages = ref([]);
    const currentSteps = ref([]);
    const showQuickPrompts = ref(true);
    const weatherEffect = ref('snow');
    const isDarkMode = ref(true); // 默认夜间模式
    
    // 处理主题变化
    const handleThemeChange = (darkMode) => {
      isDarkMode.value = darkMode;
    };
    
    // 根据当前月份自动设置天气效果
    const setWeatherEffect = () => {
      const month = new Date().getMonth() + 1;
      if (month === 12 || month === 1 || month === 2) {
        weatherEffect.value = 'snow';
      } else if (month >= 6 && month <= 9) {
        weatherEffect.value = 'rain';
      } else {
        weatherEffect.value = 'none';
      }
    };
    
    setWeatherEffect();
    
    // 检查登录状态
    const checkLogin = () => {
      const userInfo = localStorage.getItem('userInfo');
      // 只要有用户信息就认为已登录
      return !!userInfo;
    };
    
    // 获取用户名和头像
    const userName = ref('我');
    const userAvatar = ref('');
    const userInfo = localStorage.getItem('userInfo');
    if (userInfo) {
      try {
        const parsed = JSON.parse(userInfo);
        userName.value = parsed.userName || '我';
        userAvatar.value = parsed.userAvatar || '';
      } catch (e) {
        console.error('解析用户信息失败:', e);
      }
    }
    
    // 问候语和天气
    const greeting = ref('');
    const cityName = ref('南京市');
    const weatherIcon = ref('☁️');
    const temperature = ref('12');
    
    const getGreeting = () => {
      const hour = new Date().getHours();
      if (hour < 6) return '凌晨好';
      else if (hour < 9) return '早上好';
      else if (hour < 12) return '上午好';
      else if (hour < 14) return '中午好';
      else if (hour < 18) return '下午好';
      else if (hour < 22) return '晚上好';
      else return '夜深了';
    };
    
    const openMSNWeather = () => {
      window.open('https://www.msn.cn/zh-cn/weather', '_blank');
    };
    
    greeting.value = getGreeting();
    setInterval(() => {
      greeting.value = getGreeting();
    }, 60000);
    
    chatId.value = getOrCreateChatId('manus_app_chat_id');

    const historyStore = createChatHistoryStore({
      chatIdRef: chatId,
      messagesRef: messages,
      appType: 'manus'
    });

    const loadMessages = () => {
      historyStore.loadMessages();
      if (messages.value.length > 0) {
        showQuickPrompts.value = false;
      }
    };

    const saveMessages = () => {
      historyStore.saveMessages();
    };

    loadMessages();

    const clearMessages = () => {
      if (window.confirm('确定清除页面上的聊天记录吗？仅清空当前页面展示，数据库中的历史不会删除。')) {
        historyStore.clearMessagesLocalOnly();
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
    
    const parseSteps = (text) => {
      // 按 Step N: 工具[...] 拆分；多行结构化正文留在该步内
      if (!text || !text.trim()) return [];
      const parts = text.split(/(?=Step \d+:\s*工具\[)/);
      return parts.map(p => p.trim()).filter(Boolean);
    };
    
    const sendMessage = async (message, options = {}) => {
      const { skipAddUser = false } = options;

      if (!checkLogin()) {
        Modal.confirm({
          title: '登录提示',
          content: '您还未登录，登录后即可使用AI助手功能。立即登录，开启智能对话体验！',
          okText: '去登录',
          cancelText: '取消',
          onOk: () => {
            nextTick(() => {
              router.push('/login');
            });
          }
        });
        return;
      }
      
      const messageToSend = (message && message.trim()) ? message : inputValue.value;
      if (!messageToSend || !messageToSend.trim() || isLoading.value) return;
      
      showQuickPrompts.value = false;
      inputValue.value = '';
      
      let userMessage;
      if (skipAddUser) {
        userMessage = [...messages.value].reverse().find(msg => msg.isUser && msg.content === messageToSend)
          || { content: messageToSend, isUser: true, timestamp: Date.now() - 1 };
      } else {
        userMessage = {
          content: messageToSend,
          isUser: true,
          timestamp: Date.now()
        };
        messages.value.push(userMessage);
        saveMessages();
      }
      
      isLoading.value = true;
      loadingHint.value = '任务已开始，正在等待结果返回…';
      
      if (currentEventSource.value) {
        currentEventSource.value.close();
      }
      
      currentSteps.value = [];
      let accumulatedResponse = '';
      
      const eventSource = await connectToManusChat(
        messageToSend,
        (data) => {
          if (data === '__HEARTBEAT__') {
            return;
          }
          if (typeof data === 'string' && data.startsWith('__PROGRESS__')) {
            loadingHint.value = data.replace('__PROGRESS__', '');
            return;
          }

          accumulatedResponse += (accumulatedResponse ? '\n\n' : '') + data;
          const steps = parseSteps(accumulatedResponse);
          
          if (steps.length > currentSteps.value.length) {
            for (let i = currentSteps.value.length; i < steps.length; i++) {
              const stepMessage = {
                content: steps[i],
                isUser: false,
                timestamp: Date.now() + i
              };
              messages.value.push(stepMessage);
            }
            currentSteps.value = steps;
            loadingHint.value = '已收到部分结果，继续等待后续步骤…';
          } else if (steps.length > 0) {
            const lastStepIndex = messages.value.findIndex(
              msg => !msg.isUser && msg.content.includes(currentSteps.value[currentSteps.value.length - 1].substring(0, 20))
            );
            if (lastStepIndex !== -1) {
              messages.value[lastStepIndex].content = steps[steps.length - 1];
            }
            currentSteps.value = steps;
          }
          saveMessages();
        },
        (error) => {
          // 正常结束：后端 complete 后 EventSource 也会回调 onerror
          if (error && error.normal) {
            isLoading.value = false;
            loadingHint.value = '';
            return;
          }
          console.error('SSE连接错误:', error);
          isLoading.value = false;
          loadingHint.value = '';
        },
        chatId.value
      );

      if (!eventSource) {
        isLoading.value = false;
        loadingHint.value = '';
        return;
      }
      
      eventSource.addEventListener('done', () => {
        isLoading.value = false;
        loadingHint.value = '';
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
    
    // 重新生成消息
    const handleRegenerate = async (index) => {
      let userMessageIndex = -1;
      for (let i = index - 1; i >= 0; i--) {
        if (messages.value[i].isUser) {
          userMessageIndex = i;
          break;
        }
      }
      
      if (userMessageIndex !== -1) {
        if (!(await assertSession())) {
          return;
        }
        const userMessage = messages.value[userMessageIndex].content;
        messages.value.splice(userMessageIndex + 1);
        saveMessages();
        await sendMessage(userMessage, { skipAddUser: true });
      }
    };
    
    // 删除消息
    const handleDeleteMessage = (index) => {
      if (window.confirm('确定要删除这条消息吗？')) {
        messages.value.splice(index, 1);
        saveMessages();
      }
    };
    
    // 编辑消息
    const handleEditMessage = (index, newText) => {
      // 删除原消息及之后的所有消息
      messages.value.splice(index);
      saveMessages();
      
      // 重新发送编辑后的消息
      sendMessage(newText);
    };
    
    return {
      chatId,
      inputValue,
      isLoading,
      loadingHint,
      messages,
      showQuickPrompts,
      userName,
      userAvatar,
      sendMessage,
      clearMessages,
      handleKeydown,
      IconRobot,
      handleRegenerate,
      handleDeleteMessage,
      handleEditMessage,
      greeting,
      cityName,
      weatherIcon,
      temperature,
      openMSNWeather,
      checkLogin,
      weatherEffect,
      isDarkMode,
      handleThemeChange
    };
  }
};
</script>

<style scoped>
.manus-app {
  height: 100%;
  display: flex;
  flex-direction: column;
  background-color: var(--color-off-white);
  position: relative;
  overflow: hidden;
  transition: background-color 0.5s ease;
}

/* 左右边框装饰 */
.manus-app::before {
  content: '';
  position: fixed;
  top: 0;
  left: 0;
  width: 8px;
  height: 100%;
  background: linear-gradient(180deg, 
    rgba(150, 100, 255, 0.3) 0%, 
    rgba(150, 100, 255, 0.5) 50%, 
    rgba(150, 100, 255, 0.3) 100%);
  z-index: 9999;
  pointer-events: none;
  box-shadow: 2px 0 10px rgba(150, 100, 255, 0.3);
}

/* 夜间模式 */
.manus-app.dark-mode {
  background-color: #1a1a2e;
}

.manus-app.dark-mode::before {
  background-image: 
    radial-gradient(circle at 10% 10%, rgba(150, 100, 255, 0.05) 0%, transparent 50%),
    radial-gradient(circle at 90% 90%, rgba(150, 100, 255, 0.06) 0%, transparent 50%);
}

.manus-app::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background-image: 
    radial-gradient(circle at 10% 10%, rgba(150, 100, 255, 0.03) 0%, transparent 50%),
    radial-gradient(circle at 90% 90%, rgba(150, 100, 255, 0.04) 0%, transparent 50%);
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
  background-color: #e8dff5;
  border-radius: 18px;
  padding: 36px 40px;
  border: 1px solid rgba(150, 100, 255, 0.12);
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
  box-shadow: 0 12px 40px rgba(150, 100, 255, 0.2);
  border-color: rgba(150, 100, 255, 0.25);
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
    rgba(150, 100, 255, 0.2) 30%, 
    rgba(150, 100, 255, 0.2) 70%, 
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

.welcome-image-grid {
  flex: 1;
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
  margin-top: 24px;
  overflow: hidden;
}

.welcome-image-grid img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: 12px;
  opacity: 0.9;
  transition: all 0.3s ease;
}

.welcome-image-grid img:hover {
  opacity: 1;
  transform: scale(1.05);
  box-shadow: 0 4px 12px rgba(150, 100, 255, 0.2);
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
  background-color: #e8dff5;
  border-radius: 18px;
  padding: 36px 40px;
  border: 1px solid rgba(150, 100, 255, 0.12);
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
  box-shadow: 0 12px 40px rgba(150, 100, 255, 0.2);
  border-color: rgba(150, 100, 255, 0.25);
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
    rgba(150, 100, 255, 0.2) 30%, 
    rgba(150, 100, 255, 0.2) 70%, 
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
  position: relative;
}

.header-center {
  display: flex;
  align-items: center;
  gap: 20px;
  flex: 1;
  justify-content: center;
}

.greeting {
  font-size: 18px;
  font-weight: 500;
  color: #333;
}

.weather-info {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.8);
  border: 1px solid rgba(150, 100, 255, 0.2);
  cursor: pointer;
  transition: all 0.3s ease;
}

.weather-info:hover {
  background: rgba(150, 100, 255, 0.1);
  border-color: rgba(150, 100, 255, 0.4);
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(150, 100, 255, 0.2);
}

.city-name {
  font-size: 14px;
  font-weight: 500;
  color: #666;
}

.weather-icon {
  font-size: 20px;
}

.temperature {
  font-size: 16px;
  font-weight: 600;
  color: #9664ff;
}

.chat-header::after {
  content: '';
  position: absolute;
  bottom: 0;
  left: 0;
  width: 100%;
  height: 1px;
  background: #e5e5e5;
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
  background: rgba(150, 100, 255, 0.1);
  border-color: rgba(150, 100, 255, 0.3);
  color: rgb(150, 100, 255);
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(150, 100, 255, 0.15);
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
  background-color: rgba(150, 100, 255, 0.1);
  border-color: rgb(150, 100, 255);
  color: rgb(150, 100, 255);
  border-radius: 20px;
  padding: 8px 20px;
  transition: all 0.3s ease;
}

.chat-header .clear-btn:hover {
  background-color: rgba(150, 100, 255, 0.2);
  border-color: rgb(150, 100, 255);
  color: rgb(150, 100, 255);
  box-shadow: 0 4px 12px rgba(150, 100, 255, 0.3);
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
  color: rgba(150, 100, 255, 0.8);
}

/* 白天模式 - 聊天容器白色背景 */
.manus-app:not(.dark-mode) .chat-container {
  background: rgba(255, 255, 255, 0.95);
  border-radius: 20px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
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
