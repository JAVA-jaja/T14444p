export const NOTIFICATIONS_SUBSYSTEM = 0

const m = permission => ({ subsystem: NOTIFICATIONS_SUBSYSTEM, permission })

export const routes = [
  {
    path: '/notifications/settings',
    name: 'notifications.settings',
    component: () => import('./UI/NotificationSettingsView.vue'),
    meta: m('notifications.settings')
  },
  {
    path: '/notifications/delivery-logs',
    name: 'notifications.logs',
    component: () => import('./UI/DeliveryLogsView.vue'),
    meta: m('notifications.admin')
  },
  {
    path: '/notifications/templates',
    name: 'notifications.templates',
    component: () => import('./UI/EmailTemplatesView.vue'),
    meta: m('notifications.admin')
  }
]
