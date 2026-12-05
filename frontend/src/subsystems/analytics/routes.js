export const ANALYTICS_SUBSYSTEM = 5

const m = permission => ({ subsystem: ANALYTICS_SUBSYSTEM, permission })

export const routes = [
  {
    path: '/analytics',
    name: 'analytics.home',
    component: () => import('./views/DashboardView.vue'),
    meta: m('analytics.view')
  },
  {
    path: '/analytics/priority',
    name: 'analytics.priority',
    component: () => import('./views/PriorityQueueView.vue'),
    meta: m('analytics.view')
  },
  {
    path: '/analytics/sla',
    name: 'analytics.sla',
    component: () => import('./views/SlaAnalysisView.vue'),
    meta: m('analytics.view')
  },
  {
    path: '/analytics/search',
    name: 'analytics.search',
    component: () => import('./views/SearchAnalyticsView.vue'),
    meta: m('analytics.search')
  },
  {
    path: '/analytics/export',
    name: 'analytics.export',
    component: () => import('./views/ExportReportView.vue'),
    meta: m('analytics.export')
  },
  {
    path: '/analytics/history',
    name: 'analytics.history',
    component: () => import('./views/ExportHistoryView.vue'),
    meta: m('analytics.export')
  },
  {
    path: '/analytics/template',
    name: 'analytics.template',
    component: () => import('./views/TemplateSettingsView.vue'),
    meta: m('analytics.template')
  },
  {
    path: '/analytics/farmer-export',
    name: 'analytics.farmer',
    component: () => import('./views/FarmerExportView.vue'),
    meta: m('analytics.farmer')
  },
  {
    path: '/analytics/issues',
    name: 'analytics.issues',
    component: () => import('./views/CommonIssuesView.vue'),
    meta: m('analytics.issues')
  },
  {
    path: '/analytics/improvements',
    name: 'analytics.improvements',
    component: () => import('./views/ContentImprovementView.vue'),
    meta: m('analytics.issues')
  }
]
