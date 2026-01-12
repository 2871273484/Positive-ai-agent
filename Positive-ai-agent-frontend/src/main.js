import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import { createPinia } from 'pinia'
import { createHead } from '@vueuse/head'

// Arco Design Vue
import ArcoVue from '@arco-design/web-vue'
import '@arco-design/web-vue/dist/arco.css'
import { Message as ArcoMessage } from '@arco-design/web-vue'

// Ant Design Vue
import Antd from 'ant-design-vue'
import 'ant-design-vue/dist/reset.css'
import * as AntdIcons from '@ant-design/icons-vue'

// Element Plus
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'

import './assets/global-styles.css'
import activityMonitor from './utils/activityMonitor'

const app = createApp(App)
const pinia = createPinia()
const head = createHead()

// 注册所有 Ant Design 图标
for (const [key, component] of Object.entries(AntdIcons)) {
  app.component(key, component)
}

// 注册 Element Plus 图标
for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}

app.use(router)
app.use(pinia)
app.use(head)
app.use(ArcoVue)
app.use(Antd)
app.use(ElementPlus)
app.config.globalProperties.$message = ArcoMessage

app.mount('#app')

// 启动用户活动监测（30分钟无操作自动退出）
activityMonitor.checkAndStart()
