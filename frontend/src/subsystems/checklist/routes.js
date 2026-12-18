export const CHECKLIST_SUBSYSTEM = 7
const meta = (permission, title) => ({ subsystem: CHECKLIST_SUBSYSTEM, permission, title })

export const routes = [
  { path: '/checklists', name: 'checklist.home', component: () => import('./views/ChecklistHomeView.vue'), meta: meta('checklist.access', 'ระบบเช็กลิสต์และเอกสาร') },
  { path: '/checklists/templates/:id?', name: 'checklist.template', component: () => import('./views/TemplateEditorView.vue'), meta: meta('checklist.manage', 'จัดการแม่แบบ') },
  { path: '/checklists/:id', name: 'checklist.detail', component: () => import('./views/ChecklistDetailView.vue'), meta: meta('checklist.use', 'รายการเอกสาร') }
]
