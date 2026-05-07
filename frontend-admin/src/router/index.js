import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/Login.vue'),
    meta: { public: true }
  },
  {
    path: '/',
    component: () => import('../views/Layout.vue'),
    children: [
      { path: '', redirect: '/movies' },
      { path: 'movies', component: () => import('../views/MovieList.vue') },
      { path: 'content/:movieId', component: () => import('../views/ContentEditor.vue') },
      { path: 'media/:movieId', component: () => import('../views/MediaManager.vue') },
      { path: 'upload', component: () => import('../views/UploadCenter.vue') },
      { path: 'storage', component: () => import('../views/StorageDashboard.vue') }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫
router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')
  if (!to.meta.public && !token) {
    next('/login')
  } else {
    next()
  }
})

export default router
