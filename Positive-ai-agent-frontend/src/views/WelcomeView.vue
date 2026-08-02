<template>
  <div class="welcome-container">
    <!-- 视频背景 -->
    <div class="video-wrapper">
      <video 
        class="bg-video" 
        autoplay 
        muted 
        loop
        playsinline
      >
        <source src="@/assets/20260102_143536.mp4" type="video/mp4">
      </video>
      <div class="video-overlay"></div>
    </div>
    
    <!-- 主内容 -->
    <div class="welcome-content">
      <h1 class="title">
        <span class="title-text">Positive AI Agent</span>
      </h1>
      <p class="slogan">探索人工智能的无限可能，让科技为人类创造更美好的未来</p>
      <button class="explore-btn" @click="goToHome">开始探索</button>
    </div>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()

const goToHome = () => {
  router.push('/home')
}

const handleVideoError = (e) => {
  console.error('视频加载失败:', e)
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
.welcome-container {
  width: 100%;
  height: 100vh;
  position: fixed;
  top: 0;
  left: 0;
  overflow: hidden;
  background: #0a0e1a;
  font-family: 'PingFang SC', 'Microsoft YaHei', sans-serif;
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

.welcome-content {
  position: relative;
  z-index: 10;
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 20px;
  box-sizing: border-box;
}

.title {
  position: relative;
  font-size: 80px;
  font-weight: 700;
  letter-spacing: 4px;
  margin: 0 0 30px 0;
  overflow: visible;
  animation: pulse-scale 3s ease-in-out infinite;
  background: transparent;
}

.title-text {
  background: linear-gradient(90deg, #4a90d9, #7b68ee, #9370db, #7b68ee, #4a90d9);
  background-size: 200% 100%;
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  animation: gradient-shift 3s ease-in-out infinite,
             text-glow 2s ease-in-out infinite alternate;
}

@keyframes pulse-scale {
  0%, 100% { transform: scale(1); }
  50% { transform: scale(1.05); }
}

@keyframes gradient-shift {
  0%, 100% { background-position: 0% 50%; }
  50% { background-position: 100% 50%; }
}

@keyframes text-glow {
  from {
    filter: drop-shadow(0 0 10px rgba(123, 104, 238, 0.6))
            drop-shadow(0 0 20px rgba(74, 144, 217, 0.4));
  }
  to {
    filter: drop-shadow(0 0 20px rgba(123, 104, 238, 1))
            drop-shadow(0 0 40px rgba(74, 144, 217, 0.8))
            drop-shadow(0 0 60px rgba(147, 112, 219, 0.6));
  }
}

.slogan {
  font-size: 20px;
  color: rgba(255, 255, 255, 0.8);
  margin: 0 0 50px 0;
  letter-spacing: 2px;
  text-shadow: 0 2px 10px rgba(0, 0, 0, 0.5);
}

.explore-btn {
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

.explore-btn:hover {
  transform: translateY(-3px);
  border-color: rgba(255, 255, 255, 0.8);
  background: rgba(255, 255, 255, 0.1);
}

@media (max-width: 768px) {
  .title {
    font-size: 48px;
  }
  
  .slogan {
    font-size: 16px;
    text-align: center;
    padding: 0 20px;
  }
}
</style>
