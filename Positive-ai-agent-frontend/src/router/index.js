import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/',
    name: 'Welcome',
    component: () => import('../views/Welcome.vue'),
    meta: { title: 'Positive AI' }
  },
  {
    path: '/home',
    name: 'Home',
    component: () => import('../views/Home.vue'),
    meta: { title: 'Positive' }
  },
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/Login.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/user-manage',
    name: 'UserManage',
    component: () => import('../views/UserManage.vue'),
    meta: { title: '用户管理', requiresAuth: true, requiresAdmin: true }
  },
  {
    path: '/love-master',
    name: 'LoveMaster',
    component: () => import('../views/LoveMaster.vue'),
    meta: { title: '情感顾问' }
  },
  {
    path: '/food-assistant',
    name: 'FoodAssistant',
    component: () => import('../views/FoodAssistant.vue'),
    meta: { title: '美食专家' }
  },
  {
    path: '/travel-planner',
    name: 'TravelPlanner',
    component: () => import('../views/TravelPlanner.vue'),
    meta: { title: '旅行规划' }
  },
  {
    path: '/programming-assistant',
    name: 'ProgrammingAssistant',
    component: () => import('../views/ProgrammingAssistant.vue'),
    meta: { title: '编程助手' }
  },
  {
    path: '/image-analysis',
    name: 'ImageAnalysis',
    component: () => import('../views/ImageAnalysis.vue'),
    meta: { title: '图片分析' }
  },
  {
    path: '/super-agent',
    name: 'SuperAgent',
    component: () => import('../views/SuperAgent.vue'),
    meta: { title: 'Positive超级智能体' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) {
      return savedPosition
    } else {
      return { top: 0 }
    }
  }
})

router.beforeEach((to, from, next) => {
  document.title = to.meta.title || 'AI智能体平台'
  next()
})

export default router
