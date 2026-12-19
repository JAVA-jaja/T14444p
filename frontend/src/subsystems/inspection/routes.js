export const INSPECTION_SUBSYSTEM = 6
const m = permission => ({ subsystem: INSPECTION_SUBSYSTEM, permission })

export const routes = [
  {
    path: '/inspection',
    name: 'inspection.queue',
    component: () => import('./views/InspectionQueueView.vue'),
    props: { mode: 'queue' },
    meta: m('inspection.view')
  },
  {
    path: '/inspection/history',
    name: 'inspection.history',
    component: () => import('./views/InspectionQueueView.vue'),
    props: { mode: 'history' },
    meta: m('inspection.view')
  },
  {
    path: '/inspection/:id',
    name: 'inspection.detail',
    component: () => import('./views/InspectionDetailView.vue'),
    meta: m('inspection.view')
  }
]
