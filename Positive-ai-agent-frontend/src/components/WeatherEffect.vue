<template>
  <div class="weather-effect">
    <!-- 雨滴效果 -->
    <div v-if="effect === 'rain'" class="rain-container">
      <div v-for="i in 50" :key="'rain-' + i" class="rain-drop" :style="getRainStyle(i)"></div>
    </div>
    
    <!-- 雪花效果 -->
    <div v-if="effect === 'snow'" class="snow-container">
      <div v-for="i in 50" :key="'snow-' + i" class="snowflake" :style="getSnowStyle(i)">❄</div>
    </div>
  </div>
</template>

<script>
export default {
  name: 'WeatherEffect',
  props: {
    effect: {
      type: String,
      default: 'snow', // 'rain', 'snow', 'none'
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
      const opacity = 0.5 + Math.random() * 0.5;
      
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
.weather-effect {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
  z-index: 9999;
  overflow: hidden;
}

/* 雨滴效果 */
.rain-container {
  position: absolute;
  width: 100%;
  height: 100%;
}

.rain-drop {
  position: absolute;
  top: -50px;
  width: 2px;
  height: 50px;
  background: linear-gradient(to bottom, transparent, rgba(174, 194, 224, 0.8));
  animation: rain-fall linear infinite;
}

@keyframes rain-fall {
  0% {
    top: -50px;
  }
  100% {
    top: 100vh;
  }
}

/* 雪花效果 */
.snow-container {
  position: absolute;
  width: 100%;
  height: 100%;
}

.snowflake {
  position: absolute;
  top: -20px;
  color: #fff;
  text-shadow: 0 0 5px rgba(255, 255, 255, 0.8);
  animation: snow-fall linear infinite, snow-sway ease-in-out infinite;
  user-select: none;
}

@keyframes snow-fall {
  0% {
    top: -20px;
  }
  100% {
    top: 100vh;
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
