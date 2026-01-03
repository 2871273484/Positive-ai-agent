<template>
  <div class="home-container">
    <!-- 右上角用户信息 -->
    <div class="user-corner" v-if="userInfo">
      <a-dropdown>
        <div class="user-avatar-box">
          <a-avatar :src="userInfo.userAvatar" size="small">
            {{ userInfo.userName?.charAt(0) || 'U' }}
          </a-avatar>
          <span class="user-name">{{ userInfo.userName || '用户' }}</span>
        </div>
        <template #overlay>
          <a-menu>
            <a-menu-item @click="showProfile = true">
              <UserOutlined /> 个人信息
            </a-menu-item>
            <a-menu-item v-if="userInfo.userRole === 'admin'" @click="navigateTo('/user-manage')">
              <TeamOutlined /> 用户管理
            </a-menu-item>
            <a-menu-divider />
            <a-menu-item @click="handleLogout">
              <LogoutOutlined /> 退出登录
            </a-menu-item>
          </a-menu>
        </template>
      </a-dropdown>
    </div>

    <!-- 视频背景 -->
    <div class="video-wrapper">
      <video ref="videoRef" class="bg-video" autoplay muted loop playsinline>
        <source src="@/assets/20260102_143536.mp4" type="video/mp4">
      </video>
      <div class="video-overlay"></div>
    </div>

    <!-- 主内容区域 -->
    <div class="main-content">
      <!-- 超级智能体在上方 -->
      <div class="main-agent" @click="navigateTo('/super-agent')">
        <div class="app-card main-card">
          <div class="icon-wrapper main">
            <span class="icon">🤖</span>
            <div class="pulse-ring main-ring"></div>
            <div class="pulse-ring main-ring delay"></div>
          </div>
          <h3>Positive超级智能体</h3>
          <p>专注于解决复杂任务</p>
        </div>
      </div>

      <!-- 四个功能卡片在下方 -->
      <div class="apps-grid">
        <!-- 情感顾问 -->
        <div class="card-item" @click="navigateTo('/love-master')">
          <div class="news-card">
            <div class="card-image">
              <div class="icon-wrapper love">
                <span class="card-emoji">❤️</span>
                <div class="pulse-ring love-ring"></div>
                <div class="pulse-ring love-ring delay"></div>
              </div>
            </div>
            <div class="card-info">
              <div class="card-tag love-tag">情感顾问</div>
            </div>
          </div>
        </div>

        <!-- 美食专家 -->
        <div class="card-item" @click="navigateTo('/food-assistant')">
          <div class="news-card">
            <div class="card-image">
              <div class="icon-wrapper food">
                <span class="card-emoji">🍜</span>
                <div class="pulse-ring food-ring"></div>
                <div class="pulse-ring food-ring delay"></div>
              </div>
            </div>
            <div class="card-info">
              <div class="card-tag food-tag">美食专家</div>
            </div>
          </div>
        </div>

        <!-- 旅行规划 -->
        <div class="card-item" @click="navigateTo('/travel-planner')">
          <div class="news-card">
            <div class="card-image">
              <div class="icon-wrapper travel">
                <span class="card-emoji">✈️</span>
                <div class="pulse-ring travel-ring"></div>
                <div class="pulse-ring travel-ring delay"></div>
              </div>
            </div>
            <div class="card-info">
              <div class="card-tag travel-tag">旅行规划</div>
            </div>
          </div>
        </div>


        <!-- 图片分析 -->
        <div class="card-item" @click="navigateTo('/image-analysis')">
          <div class="news-card">
            <div class="card-image">
              <div class="icon-wrapper image-analysis">
                <span class="card-emoji">🖼️</span>
                <div class="pulse-ring image-analysis-ring"></div>
                <div class="pulse-ring image-analysis-ring delay"></div>
              </div>
            </div>
            <div class="card-info">
              <div class="card-tag image-analysis-tag">图片分析</div>
            </div>
          </div>
        </div>
      </div>

      <!-- 开始使用按钮 - 未登录时显示 -->
      <div class="action-buttons" v-if="!userInfo">
        <button class="start-btn" @click="handleStartUse">开始使用</button>
      </div>

      <!-- 社交媒体图标 -->
      <div class="social-links">
        <a href="https://github.com/2871273484/Positive-ai-agent.git" target="_blank" class="social-icon"
          title="GitHub">
          <i class="fab fa-github"></i>
        </a>

      </div>
    </div>

    <!-- 页脚 -->
    <div class="footer-bar">
      <span class="footer-logo">⚡ Positive AI</span>
      <div class="footer-slogan">Positive AI 提供多种强大的人工智能功能，满足您的各种需求</div>
      <span class="copyright">© 2025 Positive AI</span>
    </div>

    <!-- 个人信息弹窗 -->
    <a-modal v-model:open="showProfile" title="个人信息" @ok="handleUpdateProfile" okText="保存" cancelText="取消">
      <a-form layout="vertical" v-if="userInfo">
        <a-form-item label="账号">
          <a-input :value="userInfo.userAccount" disabled />
        </a-form-item>
        <a-form-item label="用户名">
          <a-input v-model:value="editForm.userName" placeholder="请输入用户名" />
        </a-form-item>
        <a-form-item label="头像链接">
          <a-input v-model:value="editForm.userAvatar" placeholder="请输入头像URL" />
        </a-form-item>
        <a-form-item label="角色">
          <a-tag :color="userInfo.userRole === 'admin' ? 'blue' : 'green'">
            {{ userInfo.userRole === 'admin' ? '管理员' : '普通用户' }}
          </a-tag>
        </a-form-item>
        <a-divider>修改密码（选填）</a-divider>
        <a-form-item label="新密码">
          <a-input-password v-model:value="editForm.newPassword" placeholder="不修改请留空" />
        </a-form-item>
        <a-form-item label="确认新密码">
          <a-input-password v-model:value="editForm.confirmPassword" placeholder="请再次输入新密码" />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { UserOutlined, TeamOutlined, LogoutOutlined } from '@ant-design/icons-vue'
import { userLogout, getCurrentUser, updateUser } from '@/api/user'
import activityMonitor from '@/utils/activityMonitor'

const router = useRouter()
const userInfo = ref(null)
const showProfile = ref(false)
const editForm = reactive({
  userName: '',
  userAvatar: '',
  newPassword: '',
  confirmPassword: ''
})

const navigateTo = (path) => {
  router.push(path)
}

const handleStartUse = () => {
  if (userInfo.value) {
    router.push('/super-agent')
  } else {
    router.push('/login')
  }
}

const handleLogout = async () => {
  try {
    await userLogout()
    localStorage.removeItem('userInfo')
    userInfo.value = null
    showProfile.value = false
    // 停止活动监测
    activityMonitor.stop()
    message.success('已成功退出登录')
  } catch (error) {
    // 即使后端退出失败，也清除本地登录状态
    localStorage.removeItem('userInfo')
    userInfo.value = null
    showProfile.value = false
    activityMonitor.stop()
    message.success('已成功退出登录')
  }
}

const handleUpdateProfile = async () => {
  // 密码校验
  if (editForm.newPassword || editForm.confirmPassword) {
    if (editForm.newPassword !== editForm.confirmPassword) {
      message.error('两次输入的密码不一致')
      return
    }
    if (editForm.newPassword.length < 8) {
      message.error('密码至少8个字符')
      return
    }
  }

  try {
    const updateData = {
      id: userInfo.value.id,
      userName: editForm.userName,
      userAvatar: editForm.userAvatar
    }
    // 如果填写了新密码则更新密码
    if (editForm.newPassword) {
      updateData.userPassword = editForm.newPassword
    }

    await updateUser(updateData)
    userInfo.value.userName = editForm.userName
    userInfo.value.userAvatar = editForm.userAvatar
    localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
    message.success('个人信息更新成功')
    showProfile.value = false
  } catch (error) {
    message.error(error.message || '更新失败')
  }
}

watch(showProfile, (val) => {
  if (val && userInfo.value) {
    editForm.userName = userInfo.value.userName || ''
    editForm.userAvatar = userInfo.value.userAvatar || ''
    editForm.newPassword = ''
    editForm.confirmPassword = ''
  }
})

const checkLogin = () => {
  const stored = localStorage.getItem('userInfo')
  if (stored) {
    userInfo.value = JSON.parse(stored)
  }
}

onMounted(() => {
  checkLogin()
})

const openLink = (type) => {
  const links = {
    privacy: '/privacy',
    terms: '/terms',
    help: '/help',
    careers: '/careers'
  }
  router.push(links[type])
}
</script>

<style scoped>
.home-container {
  width: 100%;
  height: 100vh;
  position: fixed;
  top: 0;
  left: 0;
  overflow: hidden;
  background: #0a0e1a;
  font-family: 'PingFang SC', 'Microsoft YaHei', sans-serif;
  display: flex;
  flex-direction: column;
}

/* 右上角用户信息 */
.user-corner {
  position: absolute;
  top: 15px;
  right: 20px;
  z-index: 100;
}

.user-avatar-box {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 20px;
  cursor: pointer;
  transition: all 0.3s;
}

.user-avatar-box:hover {
  background: rgba(255, 255, 255, 0.2);
}

.user-name {
  color: #fff;
  font-size: 14px;
}

.video-wrapper {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  z-index: 0;
}

.bg-video {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.video-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0, 0, 0, 0.3);
  pointer-events: none;
}

.main-content {
  position: relative;
  z-index: 10;
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 10px 20px;
  box-sizing: border-box;
}

/* 超级智能体在上方 */
.main-agent {
  margin-bottom: 20px;
  cursor: pointer;
}

.apps-grid {
  display: grid;
  grid-template-columns: repeat(4, 200px);
  gap: 15px;
  justify-content: center;
  align-items: center;
  margin-bottom: 20px;
}

.card-item {
  display: flex;
  justify-content: center;
  align-items: center;
}

/* 新闻卡片样式 - 透明背景 */
.news-card {
  width: 200px;
  height: 180px;
  background: transparent;
  border-radius: 12px;
  overflow: visible;
  cursor: pointer;
  transition: all 0.3s ease;
  display: flex;
  flex-direction: column;
}

.news-card:hover {
  transform: translateY(-5px);
}

.card-image {
  height: 130px;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
}

.card-image .icon-wrapper {
  width: 80px;
  height: 80px;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
}

.card-emoji {
  font-size: 50px;
  position: relative;
  z-index: 2;
  display: flex;
  align-items: center;
  justify-content: center;
  line-height: 1;
}

/* 波纹效果 - 正圆形 */
.pulse-ring {
  position: absolute;
  top: 0;
  left: 0;
  width: 80px;
  height: 80px;
  border-radius: 50%;
  animation: pulse 2.5s ease-out infinite;
  pointer-events: none;
}

.pulse-ring.delay {
  animation-delay: 1.25s;
}

.love-ring {
  border: 2px solid rgba(255, 107, 139, 0.6);
}

.food-ring {
  border: 2px solid rgba(255, 180, 50, 0.6);
}

.travel-ring {
  border: 2px solid rgba(0, 200, 255, 0.6);
}

.code-ring {
  border: 2px solid rgba(100, 150, 255, 0.6);
}

.image-analysis-ring {
  border: 2px solid rgba(76, 195, 255, 0.6);
}

.main-ring {
  border: 2px solid rgba(150, 100, 255, 0.6);
}

@keyframes pulse {
  0% {
    transform: scale(1);
    opacity: 0.8;
  }

  100% {
    transform: scale(2);
    opacity: 0;
  }
}

.card-info {
  padding: 8px 12px;
  flex: 1;
  text-align: center;
}

.card-tag {
  display: inline-block;
  font-size: 10px;
  padding: 2px 8px;
  border-radius: 4px;
  margin-bottom: 4px;
  background: rgba(255, 255, 255, 0.2);
}

.love-tag {
  color: #ff6b8a;
}

.food-tag {
  color: #ffb347;
}

.travel-tag {
  color: #00d4ff;
}

.code-tag {
  color: #a78bfa;
}

.image-analysis-tag {
  color: #4cc3ff;
}

.card-info h4 {
  font-size: 16px;
  color: #fff;
  margin: 0 0 4px 0;
  font-weight: 600;
  text-shadow: 0 2px 10px rgba(0, 0, 0, 0.5);
}

.card-info p {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.7);
  margin: 0;
  line-height: 1.3;
}

/* 超级智能体样式 */
.app-card {
  width: 180px;
  height: 180px;
  border-radius: 16px;
  padding: 15px;
  text-align: center;
  cursor: pointer;
  transition: all 0.3s ease;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  background: transparent;
}

.app-card:hover {
  transform: translateY(-5px) scale(1.05);
}

.main-card {
  width: 280px;
  height: 180px;
}

.icon-wrapper {
  width: 60px;
  height: 60px;
  margin-bottom: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
}

.icon {
  font-size: 42px;
  position: relative;
  z-index: 2;
}

.icon-wrapper.main {
  width: 80px;
  height: 80px;
}

.icon-wrapper.main .icon {
  font-size: 56px;
}

.pulse-ring {
  position: absolute;
  top: 50%;
  left: 50%;
  width: 100%;
  height: 100%;
  border-radius: 50%;
  transform: translate(-50%, -50%);
  animation: pulse 2.5s ease-out infinite;
  pointer-events: none;
}

.pulse-ring.delay {
  animation-delay: 1.25s;
}

.love-ring {
  border: 2px solid rgba(255, 107, 139, 0.6);
}

.food-ring {
  border: 2px solid rgba(255, 180, 50, 0.6);
}

.travel-ring {
  border: 2px solid rgba(0, 200, 255, 0.6);
}

.code-ring {
  border: 2px solid rgba(100, 150, 255, 0.6);
}

.main-ring {
  border: 2px solid rgba(150, 100, 255, 0.6);
}

@keyframes pulse {
  0% {
    transform: translate(-50%, -50%) scale(1);
    opacity: 0.8;
  }

  100% {
    transform: translate(-50%, -50%) scale(2);
    opacity: 0;
  }
}

.app-card h3 {
  font-size: 22px;
  font-weight: 700;
  margin: 0 0 8px 0;
  background: linear-gradient(90deg, #4a90d9, #7b68ee, #9370db);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  white-space: nowrap;
}

.app-card p {
  color: rgba(255, 255, 255, 0.7);
  font-size: 14px;
  margin: 0;
}

/* 社交媒体图标 */
.social-links {
  display: flex;
  justify-content: center;
  gap: 24px;
  margin-top: 15px;
}

/* 开始使用按钮 */
.action-buttons {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 15px;
  margin-top: 20px;
}

.start-btn {
  padding: 15px 50px;
  font-size: 18px;
  font-weight: 600;
  color: #fff;
  background: transparent;
  border: 2px solid rgba(255, 255, 255, 0.5);
  border-radius: 30px;
  cursor: pointer;
  transition: all 0.3s;
}


.start-btn:hover {
  transform: translateY(-3px);
  border-color: rgba(255, 255, 255, 0.8);
  background: rgba(255, 255, 255, 0.1) !important;
}

.github-btn {
  width: 45px;
  height: 45px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.3);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 20px;
  text-decoration: none;
  transition: all 0.3s;
}

.github-btn:hover {
  transform: translateY(-3px);
  background: rgba(255, 255, 255, 0.2);
}

.social-icon {
  width: 50px;
  height: 50px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.2);
  display: flex;
  align-items: center;
  justify-content: center;
  text-decoration: none;
  transition: all 0.3s;
  color: #fff;
  font-size: 22px;
}

.social-icon:hover {
  background: rgba(100, 100, 255, 0.2);
  border-color: rgba(100, 100, 255, 0.5);
  transform: translateY(-3px);
}

.footer-bar {
  position: relative;
  z-index: 10;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 30px;
  background: rgba(8, 11, 20, 0.9);
  border-top: 1px solid rgba(255, 255, 255, 0.1);
}

.footer-logo {
  color: #fff;
  font-size: 14px;
  font-weight: 600;
}

.footer-slogan {
  color: rgba(255, 255, 255, 0.6);
  font-size: 13px;
  letter-spacing: 1px;
}

.copyright {
  color: rgba(255, 255, 255, 0.4);
  font-size: 11px;
}
</style>
