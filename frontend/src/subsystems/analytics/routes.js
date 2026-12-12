export const ANALYTICS_SUBSYSTEM = 5

const m = permission => ({ subsystem: ANALYTICS_SUBSYSTEM, permission })

export const routes = [
  {
    path: '/analytics',
    name: 'analytics.home',
    component: () => import('./UI/DashboardView.vue'),
    meta: m('analytics.view')
  },
  {
    path: '/analytics/priority',
    name: 'analytics.priority',
    component: () => import('./UI/PriorityQueueView.vue'),
    meta: m('analytics.view')
  },
  {
    path: '/analytics/sla',
    name: 'analytics.sla',
    component: () => import('./UI/SlaAnalysisView.vue'),
    meta: m('analytics.view')
  },
  {
    path: '/analytics/search',
    name: 'analytics.search',
    component: () => import('./UI/SearchAnalyticsView.vue'),
    meta: m('analytics.search')
  },
  {
    path: '/analytics/export',
    name: 'analytics.export',
    component: () => import('./UI/ExportReportView.vue'),
    meta: m('analytics.export')
  },
  {
    path: '/analytics/history',
    name: 'analytics.history',
    component: () => import('./UI/ExportHistoryView.vue'),
    meta: m('analytics.export')
  },
  {
    path: '/analytics/template',
    name: 'analytics.template',
    component: () => import('./UI/TemplateSettingsView.vue'),
    meta: m('analytics.template')
  },
  {
    path: '/analytics/farmer-export',
    name: 'analytics.farmer',
    component: () => import('./UI/FarmerExportView.vue'),
    meta: m('analytics.farmer')
  },
  {
    path: '/analytics/issues',
    name: 'analytics.issues',
    component: () => import('./UI/CommonIssuesView.vue'),
    meta: m('analytics.issues')
  },
  {
    path: '/analytics/improvements',
    name: 'analytics.improvements',
    component: () => import('./UI/ContentImprovementView.vue'),
    meta: m('analytics.issues')
  }
]
