import { USER_MANAGEMENT_SUBSYSTEM } from '@/shared/config/platform'

export { USER_MANAGEMENT_SUBSYSTEM }

const component = () => import('./views/UserManagementView.vue')
const meta = (permission, title) => ({ permission, title, subsystem: USER_MANAGEMENT_SUBSYSTEM })

export const routes = [
  { path: '/register', name: 'users.register', component: () => import('@/shared/views/RegisterView.vue'), meta: { public: true, layout: 'blank', title: 'สมัครบัญชีผู้ใช้' } },
  { path: '/users', name: 'users.home', component, meta: meta('users.manage', 'จัดการผู้ใช้งาน') },
  { path: '/users/support', name: 'users.support', component: () => import('./views/SupportRequestsView.vue'), meta: meta('users.manage', 'รายการแจ้งปัญหา') },
  { path: '/users/roles', name: 'users.roles', component: () => import('./views/RolePermissionsView.vue'), meta: meta('users.roles.manage', 'บทบาทและสิทธิ์') },
  { path: '/users/audit', name: 'users.audit', component: () => import('./views/UserAuditView.vue'), meta: meta('users.audit.view', 'ประวัติการใช้งาน') },
  { path: '/users/profile', name: 'users.profile', component: () => import('./views/ProfileView.vue'), meta: meta('users.profile', 'ข้อมูลบัญชีของฉัน') }
]
