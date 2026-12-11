import { APPLICATION_SUBSYSTEM } from './constants/applicationMeta'

const meta = permission => ({ subsystem: APPLICATION_SUBSYSTEM, permission })

export const routes = [
  {
    path: '/application',
    name: 'application.list',
    component: () => import('./views/ApplicationListView.vue'),
    meta: meta('application.view')
  },
  {
    path: '/application/new',
    name: 'application.new',
    component: () => import('./views/ApplicationFormView.vue'),
    meta: meta('application.create')
  },
  {
    path: '/application/:id(\\d+)',
    name: 'application.detail',
    component: () => import('./views/ApplicationDetailView.vue'),
    meta: meta('application.view')
  },
  {
    path: '/application/:id(\\d+)/edit',
    name: 'application.edit',
    component: () => import('./views/ApplicationFormView.vue'),
    meta: meta('application.edit')
  }
]
