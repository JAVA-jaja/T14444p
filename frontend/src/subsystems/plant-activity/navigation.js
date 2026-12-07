/* Sidebar menus of ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม (agreed in Phase 2).
   Verifier and General Public have no menu here; opening the subsystem shows 403. */

const item = (route, label, icon) => ({ route, label, icon })

export const NAV = {
  Farmer: [
    { label: 'เมนู', items: [
      item('plant.home', 'หน้าหลัก', 'home'), item('plant.check', 'ตรวจสอบข้อกำหนด', 'clipboard-check'),
      item('plant.history', 'ประวัติการตรวจสอบ', 'history')] }
  ],
  Admin: [
    { label: 'เมนูทั่วไป', items: [item('plant.home', 'หน้าหลัก', 'home')] },
    { label: 'จัดการข้อกำหนด', items: [
      item('plant.requirements', 'จัดการข้อกำหนด', 'list-checks'), item('plant.relations', 'จัดการความสัมพันธ์พืชและกิจกรรม', 'link'),
      item('plant.documents', 'จัดการเอกสารที่จำเป็น', 'file-text'), item('plant.references', 'จัดการแหล่งอ้างอิงกฎหมาย', 'scale'),
      item('plant.versions', 'จัดการเวอร์ชันและวันที่มีผลบังคับใช้', 'git-branch'), item('plant.publish', 'เผยแพร่ข้อกำหนดเวอร์ชันใหม่', 'check-square')] }
  ]
}

/** Sidebar item to highlight for pages that are not in the sidebar. */
export const PARENT_ROUTE = {
  'plant.history-detail': 'plant.history', 'plant.print': 'plant.history',
  'plant.requirement-form': 'plant.requirements', 'plant.requirement': 'plant.requirements'
}
