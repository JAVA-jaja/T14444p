/* Routes of ระบบคลังกฎหมายและมาตรฐาน (all under /law).
   Route names are used by the sidebar (navigation.js); meta.permission is checked by the route guard
   (src/shared/auth/guard.js) against src/shared/auth/permissions.js. */

import { LAW_USE_MOCK } from './services/lawRepositoryApi'

export const LAW_BASE = '/law'
export const LAW_SUBSYSTEM = 9 // index in src/shared/config/platform.js
/* realData: the pages use the backend, so the header and sidebar do not call them demo data. */
const m = permission => ({ subsystem: LAW_SUBSYSTEM, permission, realData: !LAW_USE_MOCK })

/* Every page is a child of LawDataGate, which loads the law data once before the first page shows.
   Child paths are relative to /law; meta (subsystem + permission) is merged from parent and child. */
const pages = [
  { path: '', name: 'home', component: () => import('./views/HomeView.vue'), meta: m('law.access') },
  { path: 'search', name: 'search', component: () => import('./views/SearchView.vue'), meta: m('law.access') },
  { path: 'search/results', name: 'results', component: () => import('./views/SearchResultsView.vue'), meta: m('law.access') },
  { path: 'laws/:id', name: 'law', component: () => import('./views/LawDetailView.vue'), meta: m('law.access') },
  { path: 'summary', name: 'summary', component: () => import('./views/SummaryView.vue'), meta: m('law.summary.read') },

  { path: 'admin/laws', name: 'laws', component: () => import('./views/admin/LawListView.vue'), meta: m('law.manage') },
  { path: 'admin/laws/form/:id?', name: 'law-form', component: () => import('./views/admin/LawFormView.vue'), meta: m('law.manage') },
  { path: 'admin/import', name: 'import', component: () => import('./views/admin/ImportOcsView.vue'), meta: m('law.manage') },
  { path: 'admin/content', name: 'content', component: () => import('./views/admin/LawContentView.vue'), meta: m('law.manage') },
  { path: 'admin/summaries', name: 'summaries', component: () => import('./views/admin/SummaryEditView.vue'), meta: m('law.manage') },
  { path: 'admin/versions', name: 'versions', component: () => import('./views/admin/VersionsView.vue'), meta: m('law.manage') },
  { path: 'admin/edits', name: 'edits', component: () => import('./views/admin/EditHistoryView.vue'), meta: m('law.editHistory.view') },
  { path: 'admin/topics', name: 'topics', component: () => import('./views/admin/TopicsView.vue'), meta: m('law.manage') },
  { path: 'admin/plants', name: 'plants', component: () => import('./views/admin/PlantLinksView.vue'), meta: m('law.manage') },

  { path: 'verification/worklist', name: 'worklist', component: () => import('./views/verification/WorklistView.vue'), meta: m('law.verify') },
  { path: 'verification/verify', name: 'verify', component: () => import('./views/verification/VerifyView.vue'), meta: m('law.verify') },
  { path: 'verification/latest', name: 'latest', component: () => import('./views/verification/LatestVerificationView.vue'), meta: m('law.latest.view') },
  { path: 'verification/history', name: 'vhistory', component: () => import('./views/verification/VerificationHistoryView.vue'), meta: m('law.verificationHistory.view') }
]

export const lawRoutes = [
  { path: LAW_BASE, component: () => import('./LawDataGate.vue'), meta: { subsystem: LAW_SUBSYSTEM }, children: pages }
]

/* Links made before the /law prefix keep working. */
const keep = to => ({ query: to.query, hash: to.hash })
export const lawLegacyRedirects = [
  { path: '/search/:rest(.*)?', redirect: to => ({ path: `${LAW_BASE}/search${to.params.rest ? '/' + to.params.rest : ''}`, ...keep(to) }) },
  { path: '/laws/:id', redirect: to => ({ path: `${LAW_BASE}/laws/${to.params.id}`, ...keep(to) }) },
  { path: '/summary', redirect: to => ({ path: `${LAW_BASE}/summary`, ...keep(to) }) },
  { path: '/admin/:rest(.*)', redirect: to => ({ path: `${LAW_BASE}/admin/${to.params.rest}`, ...keep(to) }) },
  { path: '/verification/:rest(.*)', redirect: to => ({ path: `${LAW_BASE}/verification/${to.params.rest}`, ...keep(to) }) }
]
