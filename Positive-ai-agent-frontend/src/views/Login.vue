<template>
  <div class="login-container">
    <!-- 视频背景 -->
    <div class="video-wrapper">
      <video class="bg-video" autoplay muted loop playsinline>
        <source src="@/assets/20260102_143536.mp4" type="video/mp4">
      </video>
      <div class="video-overlay"></div>
    </div>
    
    <div class="login-box">
      <div class="login-header">
        <h1>Positive AI Agent</h1>
        <p>{{ isLogin ? '欢迎回来' : '创建账号' }}</p>
      </div>
      
      <a-form
        ref="formRef"
        :model="formState"
        :rules="rules"
        layout="vertical"
        @finish="handleSubmit"
      >
        <a-form-item name="userAccount" label="账号">
          <a-input 
            v-model:value="formState.userAccount" 
            placeholder="请输入账号"
            size="large"
            autocomplete="off"
            @pressEnter="handleSubmit"
          >
            <template #prefix><UserOutlined /></template>
          </a-input>
        </a-form-item>
        
        <a-form-item name="userPassword" label="密码">
          <a-input-password 
            v-model:value="formState.userPassword" 
            placeholder="请输入密码"
            size="large"
            autocomplete="new-password"
            @pressEnter="handleSubmit"
          >
            <template #prefix><LockOutlined /></template>
          </a-input-password>
        </a-form-item>
        
        <a-form-item v-if="!isLogin" name="checkPassword" label="确认密码">
          <a-input-password 
            v-model:value="formState.checkPassword" 
            placeholder="请再次输入密码"
            size="large"
            autocomplete="new-password"
          >
            <template #prefix><LockOutlined /></template>
          </a-input-password>
        </a-form-item>
        
        <a-form-item>
          <a-button 
            type="primary" 
            html-type="submit" 
            :loading="loading"
            size="large"
            block
          >
            {{ isLogin ? '登录' : '注册' }}
          </a-button>
        </a-form-item>
      </a-form>
      
      <div class="login-footer">
        <span v-if="isLogin">
          还没有账号？<a @click="toggleMode">立即注册</a>
        </span>
        <span v-else>
          已有账号？<a @click="toggleMode">立即登录</a>
        </span>
      </div>
    </div>
  </div>
</template>

<script setup>
/* eslint-disable vue/multi-word-component-names */
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { UserOutlined, LockOutlined } from '@ant-design/icons-vue'
import { userLogin, userRegister } from '@/api/user'
import activityMonitor from '@/utils/activityMonitor'

const router = useRouter()
const formRef = ref()
const loading = ref(false)
const isLogin = ref(true)
const videoRef = ref(null)

const formState = reactive({
  userAccount: '',
  userPassword: '',
  checkPassword: ''
})

const validateCheckPassword = async (rule, value) => {
  if (!isLogin.value && value !== formState.userPassword) {
    return Promise.reject('两次输入的密码不一致')
  }
  return Promise.resolve()
}

const rules = computed(() => ({
  userAccount: [
    { required: true, message: '请输入账号', trigger: 'blur' },
    { min: 4, message: '账号至少4个字符', trigger: 'blur' }
  ],
  userPassword: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 8, message: '密码至少8个字符', trigger: 'blur' }
  ],
  checkPassword: [
    { required: !isLogin.value, message: '请确认密码', trigger: 'blur' },
    { validator: validateCheckPassword, trigger: 'blur' }
  ]
}))

const toggleMode = () => {
  isLogin.value = !isLogin.value
  formRef.value?.resetFields()
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
    loading.value = true
    
    if (isLogin.value) {
      const res = await userLogin({
        userAccount: formState.userAccount,
        userPassword: formState.userPassword
      })
      localStorage.setItem('userInfo', JSON.stringify(res.data))
      // 登录成功后启动活动监测
      activityMonitor.checkAndStart()
      message.success('登录成功')
      router.push('/home')
    } else {
      const res = await userRegister({
        userAccount: formState.userAccount,
        userPassword: formState.userPassword,
        checkPassword: formState.checkPassword
      })
      message.success(`注册成功，用户ID：${res.data}`)
      isLogin.value = true
      formRef.value?.resetFields()
    }
  } catch (error) {
    message.error(error.message || '操作失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  // 确保视频播放
  const video = document.querySelector('.bg-video')
  if (video) {
    video.play().catch(err => {
      console.log('视频自动播放失败:', err)
    })
  }
})
</script>

<style scoped>
.login-container {
  width: 100%;
  height: 100vh;
  position: fixed;
  top: 0;
  left: 0;
  display: flex;
  align-items: center;
  justify-content: center;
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
  background: rgba(0, 0, 0, 0.5);
}

.login-box {
  position: relative;
  z-index: 10;
  width: 400px;
  padding: 40px;
  background: rgba(255, 255, 255, 0.95);
  border-radius: 16px;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.3);
}

.login-header {
  text-align: center;
  margin-bottom: 30px;
}

.login-header h1 {
  font-size: 28px;
  font-weight: 700;
  background: linear-gradient(90deg, #4a90d9, #7b68ee);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  margin: 0 0 8px 0;
}

.login-header p {
  color: #666;
  font-size: 14px;
  margin: 0;
}

.login-footer {
  text-align: center;
  margin-top: 20px;
  color: #666;
}

.login-footer a {
  color: #7b68ee;
  cursor: pointer;
}

.login-footer a:hover {
  text-decoration: underline;
}
</style>
