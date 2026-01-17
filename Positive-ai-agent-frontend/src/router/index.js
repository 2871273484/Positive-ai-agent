import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/',
    name: 'welcome',
    component: () => import('../views/WelcomeView.vue')
  },
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/Login.vue')
  },
  {
    path: '/home',
    name: 'home',
    component: () => import('../views/HomeView.vue')
  },
  {
    path: '/love-app',
    name: 'loveApp',
    component: () => import('../views/LoveAppView.vue')
  },
  {
    path: '/manus-app',
    name: 'manusApp',
    component: () => import('../views/ManusAppView.vue')
  },
  {
    path: '/health-app',
    name: 'healthApp',
    component: () => import('../views/HealthAppView.vue')
  },
  {
    path: '/law-app',
    name: 'lawApp',
    component: () => import('../views/LawAppView.vue')
  },
  {
    path: '/programming-app',
    name: 'programmingApp',
    component: () => import('../views/ProgrammingAppView.vue')
  },
  {
    path: '/user-manage',
    name: 'userManage',
    component: () => import('../views/UserManage.vue'),
    meta: { requiresAuth: true, requiresAdmin: true }
  }
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes
})

export default router
