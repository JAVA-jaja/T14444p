/* Sidebar menus of ระบบคลังกฎหมายและมาตรฐาน (moved from src/config/navigation.js).
   Follows the Sidebar Kit and the scope document. Which items a user actually sees is also
   filtered by the permission of each item's route (src/shared/auth/permissions.js). */

const item = (route, label, icon) => ({ route, label, icon })

/** Sidebar groups per role (layout of the Sidebar Kit). */
export const NAV = {
  Admin: [
    { label: 'เมนูทั่วไป', items: [item('home', 'หน้าหลัก', 'home'), item('search', 'ค้นหากฎหมายและมาตรฐาน', 'search')] },
    { label: 'จัดการข้อมูลกฎหมาย', items: [
      item('laws', 'จัดการข้อมูลกฎหมาย', 'database'), item('import', 'นำเข้ากฎหมายจากกฤษฎีกา', 'file-plus'), item('content', 'จัดการเนื้อหากฎหมาย', 'file-text'), item('summaries', 'จัดการสรุปกฎหมาย', 'book-open'),
      item('versions', 'จัดการเวอร์ชันกฎหมาย', 'git-branch'), item('edits', 'ประวัติการแก้ไข', 'pencil'),
      item('topics', 'จัดการหัวข้อกฎหมาย', 'tag'), item('plants', 'เชื่อมโยงกฎหมายกับพืช', 'leaf')] },
    { label: 'การตรวจสอบ', items: [
      item('worklist', 'รายการข้อมูลที่ต้องตรวจสอบ', 'clipboard-check'), item('verify', 'ตรวจสอบข้อมูลกฎหมาย', 'shield-check'),
      item('latest', 'วันที่ตรวจสอบความถูกต้อง', 'calendar-check'), item('vhistory', 'ประวัติการตรวจสอบ', 'history')] }
  ],
  Verifier: [
    { label: 'เมนูทั่วไป', items: [item('home', 'หน้าหลัก', 'home'), item('search', 'ค้นหากฎหมายและมาตรฐาน', 'search')] },
    { label: 'การตรวจสอบ', items: [
      item('worklist', 'รายการข้อมูลที่ต้องตรวจสอบ', 'clipboard-check'), item('verify', 'ตรวจสอบข้อมูลกฎหมาย', 'shield-check'),
      item('latest', 'วันที่ตรวจสอบความถูกต้อง', 'calendar-check'), item('vhistory', 'ประวัติการตรวจสอบ', 'history')] }
  ],
  Farmer: [
    { label: 'เมนู', items: [
      item('home', 'หน้าหลัก', 'home'), item('search', 'ค้นหากฎหมายและมาตรฐาน', 'search'), item('summary', 'อ่านสรุปกฎหมาย', 'book-open'),
      item('latest', 'วันที่ตรวจสอบความถูกต้อง', 'calendar-check'), item('vhistory', 'ประวัติการตรวจสอบ', 'history')] }
  ],
  Public: [
    { label: 'เมนู', items: [
      item('home', 'หน้าหลัก', 'home'), item('search', 'ค้นหากฎหมายและมาตรฐาน', 'search'),
      item('latest', 'วันที่ตรวจสอบความถูกต้อง', 'calendar-check'), item('vhistory', 'ประวัติการตรวจสอบ', 'history')] }
  ]
}

/** Sidebar item to highlight for pages that are not in the sidebar. */
export const PARENT_ROUTE = { results: 'search', law: 'search', 'law-form': 'laws', verify: 'worklist' }

/** Shortcut cards on the home page, per role. */
export const QUICK_LINKS = {
  Admin: [
    ['search', 'ค้นหากฎหมายและมาตรฐาน', 'ค้นด้วยชื่อกฎหมาย ชื่อพืช หัวข้อ หรือเนื้อหา', 'search'],
    ['laws', 'จัดการข้อมูลกฎหมาย', 'เพิ่มหรือแก้ไขข้อมูลหลักของกฎหมาย', 'database'],
    ['versions', 'จัดการเวอร์ชันกฎหมาย', 'แก้ไขเล็กน้อย หรือสร้างเวอร์ชันใหม่', 'git-branch'],
    ['worklist', 'รายการที่ต้องตรวจสอบ', 'ข้อมูลที่ยังไม่ได้ตรวจหรือรอตรวจซ้ำ', 'clipboard-check']],
  Verifier: [
    ['worklist', 'รายการข้อมูลที่ต้องตรวจสอบ', 'ข้อมูลหลัก เวอร์ชัน และสรุปที่รอการตรวจ', 'clipboard-check'],
    ['search', 'ค้นหากฎหมายและมาตรฐาน', 'ค้นด้วยชื่อกฎหมาย ชื่อพืช หัวข้อ หรือเนื้อหา', 'search'],
    ['vhistory', 'ประวัติการตรวจสอบ', 'ดูผลและบันทึกการตรวจสอบย้อนหลัง', 'history']],
  Farmer: [
    ['search', 'ค้นหากฎหมายและมาตรฐาน', 'ค้นด้วยชื่อกฎหมาย ชื่อพืช หัวข้อ หรือเนื้อหา', 'search'],
    ['summary', 'อ่านสรุปกฎหมาย', 'สรุปภาษาง่าย เลือกอ่านฉบับเก่าได้', 'book-open'],
    ['latest', 'วันที่ตรวจสอบความถูกต้อง', 'ดูว่าข้อมูลได้รับการตรวจสอบล่าสุดเมื่อใด', 'calendar-check']],
  Public: [
    ['search', 'ค้นหากฎหมายและมาตรฐาน', 'ค้นด้วยชื่อกฎหมาย ชื่อพืช หัวข้อ หรือเนื้อหา', 'search'],
    ['latest', 'วันที่ตรวจสอบความถูกต้อง', 'ดูวันที่ปรับปรุงและวันที่ตรวจสอบล่าสุด', 'calendar-check'],
    ['vhistory', 'ประวัติการตรวจสอบ', 'ดูผลการตรวจสอบย้อนหลัง', 'history']]
}
