/* Routes of ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม (all under /plant).
   Only Farmer (plant.check) and Admin (plant.manage) — see src/shared/auth/permissions.js.
   Admin pages (U8–U13) are in views/admin/ — they edit draft versions only; published versions are read-only. */

export const PLANT_BASE = '/plant'
export const PLANT_SUBSYSTEM = 4 // index in src/shared/config/platform.js
const m = (permission, title) => ({ subsystem: PLANT_SUBSYSTEM, permission, title })

export const plantRoutes = [
  { path: PLANT_BASE, name: 'plant.home', component: () => import('./views/PlantHomeView.vue'), meta: m('plant.access', 'หน้าหลัก') },

  /* Farmer (U1–U7) */
  { path: `${PLANT_BASE}/check`, name: 'plant.check', component: () => import('./views/CheckView.vue'), meta: m('plant.check', 'ตรวจสอบข้อกำหนด') },
  { path: `${PLANT_BASE}/history`, name: 'plant.history', component: () => import('./views/HistoryView.vue'), meta: m('plant.check', 'ประวัติการตรวจสอบ') },
  { path: `${PLANT_BASE}/history/:id`, name: 'plant.history-detail', component: () => import('./views/HistoryDetailView.vue'), meta: m('plant.check', 'รายละเอียดผลการตรวจสอบ') },
  { path: `${PLANT_BASE}/print/:id`, name: 'plant.print', component: () => import('./views/HistoryDetailView.vue'), props: { print: true }, meta: m('plant.check', 'พิมพ์ผลการตรวจสอบ') },

  /* Administrator (U8–U13) */
  { path: `${PLANT_BASE}/admin/requirements`, name: 'plant.requirements', component: () => import('./views/admin/RequirementListView.vue'), meta: m('plant.manage', 'จัดการข้อกำหนด') },
  { path: `${PLANT_BASE}/admin/requirements/form/:id?`, name: 'plant.requirement-form', component: () => import('./views/admin/RequirementFormView.vue'), meta: m('plant.manage', 'เพิ่ม/แก้ไขข้อกำหนด') },
  { path: `${PLANT_BASE}/admin/requirements/:id`, name: 'plant.requirement', component: () => import('./views/admin/RequirementDetailView.vue'), meta: m('plant.manage', 'รายละเอียดข้อกำหนด') },
  { path: `${PLANT_BASE}/admin/relations`, name: 'plant.relations', component: () => import('./views/admin/RelationsView.vue'), meta: m('plant.manage', 'จัดการความสัมพันธ์พืชและกิจกรรม') },
  { path: `${PLANT_BASE}/admin/documents`, name: 'plant.documents', component: () => import('./views/admin/DocumentsView.vue'), meta: m('plant.manage', 'จัดการเอกสารที่จำเป็น') },
  { path: `${PLANT_BASE}/admin/references`, name: 'plant.references', component: () => import('./views/admin/ReferencesView.vue'), meta: m('plant.manage', 'จัดการแหล่งอ้างอิงกฎหมาย') },
  { path: `${PLANT_BASE}/admin/versions`, name: 'plant.versions', component: () => import('./views/admin/VersionsView.vue'), meta: m('plant.manage', 'จัดการเวอร์ชันและวันที่มีผลบังคับใช้') },
  { path: `${PLANT_BASE}/admin/publish`, name: 'plant.publish', component: () => import('./views/admin/PublishView.vue'), meta: m('plant.manage', 'เผยแพร่ข้อกำหนดเวอร์ชันใหม่') }
]
