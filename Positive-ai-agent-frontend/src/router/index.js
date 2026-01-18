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
    path: '/accompany',
    name: 'accompany',
    component: () => import('../views/AccompanyAppView.vue')
  },
  {
    path: '/positive-manus',
    name: 'positiveManus',
    component: () => import('../views/ManusAppView.vue')
  },
  {
    path: '/health',
    name: 'health',
    component: () => import('../views/HealthAppView.vue')
  },
  {
    path: '/law',
    name: 'law',
    component: () => import('../views/LawAppView.vue')
  },
  {
    path: '/programming',
    name: 'programming',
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
