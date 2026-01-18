<template>
  <div class="sidebar-weather-effect">
    <!-- 左侧天气效果 -->
    <div class="weather-left">
      <!-- 雨滴效果 -->
      <div v-if="effect === 'rain'" class="rain-container">
        <div v-for="i in 20" :key="'rain-left-' + i" class="rain-drop" :style="getRainStyle(i)"></div>
      </div>
      
      <!-- 雪花效果 -->
      <div v-if="effect === 'snow'" class="snow-container">
        <div v-for="i in 20" :key="'snow-left-' + i" class="snowflake" :style="getSnowStyle(i)">❄</div>
      </div>
    </div>
    
    <!-- 右侧天气效果 -->
    <div class="weather-right">
      <!-- 雨滴效果 -->
      <div v-if="effect === 'rain'" class="rain-container">
        <div v-for="i in 20" :key="'rain-right-' + i" class="rain-drop" :style="getRainStyle(i)"></div>
      </div>
      
      <!-- 雪花效果 -->
      <div v-if="effect === 'snow'" class="snow-container">
        <div v-for="i in 20" :key="'snow-right-' + i" class="snowflake" :style="getSnowStyle(i)">❄</div>
      </div>
    </div>
  </div>
</template>

<script>
export default {
  name: 'SidebarWeatherEffect',
  props: {
    effect: {
      type: String,
      default: 'snow',
      validator: (value) => ['rain', 'snow', 'none'].includes(value)
    }
  },
  methods: {
    getRainStyle(index) {
      const left = Math.random() * 100;
      const animationDuration = 0.5 + Math.random() * 0.5;
      const animationDelay = Math.random() * 2;
      const opacity = 0.3 + Math.random() * 0.4;
      
      return {
        left: `${left}%`,
        animationDuration: `${animationDuration}s`,
        animationDelay: `${animationDelay}s`,
        opacity: opacity
      };
    },
    getSnowStyle(index) {
      const left = Math.random() * 100;
      const animationDuration = 3 + Math.random() * 5;
      const animationDelay = Math.random() * 5;
      const fontSize = 10 + Math.random() * 10;
      const opacity = 0.4 + Math.random() * 0.4;
      
      return {
        left: `${left}%`,
        animationDuration: `${animationDuration}s`,
        animationDelay: `${animationDelay}s`,
        fontSize: `${fontSize}px`,
        opacity: opacity
      };
    }
  }
};
</script>

<style scoped>
.sidebar-weather-effect {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
  z-index: 9998;
  overflow: hidden;
}

.weather-left {
  position: absolute;
  top: 0;
  left: 0;
  width: 540px;
  height: 100%;
  overflow: hidden;
}

.weather-right {
  position: absolute;
  top: 0;
  right: 0;
  width: 540px;
  height: 100%;
  overflow: hidden;
}

.rain-container,
.snow-container {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
}

/* 雨滴效果 */
.rain-drop {
  position: absolute;
  top: -50px;
  width: 2px;
  height: 50px;
  background: linear-gradient(to bottom, transparent, rgba(100, 150, 255, 0.6));
  animation: rain-fall linear infinite;
}

@keyframes rain-fall {
  0% {
    top: -50px;
  }
  100% {
    top: 100%;
  }
}

/* 雪花效果 */
.snowflake {
  position: absolute;
  top: -20px;
  color: rgba(255, 255, 255, 0.8);
  text-shadow: 0 0 5px rgba(255, 255, 255, 0.5);
  animation: snow-fall linear infinite, snow-sway ease-in-out infinite;
  user-select: none;
}

@keyframes snow-fall {
  0% {
    top: -20px;
  }
  100% {
    top: 100%;
  }
}

@keyframes snow-sway {
  0%, 100% {
    transform: translateX(0);
  }
  50% {
    transform: translateX(20px);
  }
}
</style>
