import { createRouter, createWebHistory } from 'vue-router'
import { subsystemRoutes, SUBSYSTEM_MODULES, DEFAULT_SUBSYSTEM } from '@/subsystems'
import { installGuard, FORBIDDEN } from '@/shared/auth/guard'

/* Platform pages + the routes of every registered subsystem (src/subsystems/index.js).
   Every page declares meta.permission (or meta.public); installGuard() sends signed-out users
   to /login and users without the permission to the 403 page, also when the URL is typed directly. */
const defaultHome = DEFAULT_SUBSYSTEM !== null ? SUBSYSTEM_MODULES[DEFAULT_SUBSYSTEM].home : null

const routes = [
  { path: '/', redirect: defaultHome ? { name: defaultHome } : { name: 'platform-home' } },
  { path: '/login', name: 'login', component: () => import('@/shared/views/LoginView.vue'), meta: { public: true, layout: 'blank' } },
  { path: '/support', name: 'support.request', component: () => import('@/shared/views/SupportRequestView.vue'), meta: { public: true, layout: 'blank' } },
  { path: '/auth/google/callback', name: 'google-callback', component: () => import('@/shared/views/GoogleCallbackView.vue'), meta: { public: true, layout: 'blank' } },
  { path: '/platform', name: 'platform-home', component: () => import('@/shared/views/PlatformHomeView.vue'), meta: { permission: 'platform.view' } },
  ...subsystemRoutes,
  { path: '/403', name: FORBIDDEN, component: () => import('@/shared/views/ForbiddenView.vue') },
  { path: '/design-system', name: 'design-system', component: () => import('@/shared/views/DesignSystemView.vue'), meta: { permission: 'platform.view' } },
  { path: '/platform/:index(\\d+)', name: 'subsystem', component: () => import('@/shared/views/SubsystemPlaceholderView.vue'), meta: { permission: 'platform.view' } },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes
})
installGuard(router)

export default router
