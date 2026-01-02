import { createApp } from 'vue'
import { createPinia } from 'pinia'
import Antd from 'ant-design-vue'
import 'ant-design-vue/dist/reset.css'
import * as AntdIcons from '@ant-design/icons-vue'
import App from './App.vue'
import router from './router'
import { createHead } from '@vueuse/head'
import './style.css'
import activityMonitor from './utils/activityMonitor'

const app = createApp(App)
const pinia = createPinia()
const head = createHead()

// 注册所有 Ant Design 图标
for (const [key, component] of Object.entries(AntdIcons)) {
  app.component(key, component)
}

app.use(pinia)
app.use(router)
app.use(head)
app.use(Antd)
app.mount('#app')

// 启动用户活动监测（1分钟无操作自动退出）
activityMonitor.checkAndStart()
