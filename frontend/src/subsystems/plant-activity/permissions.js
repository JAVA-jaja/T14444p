/* Permissions of ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม — only Farmer and Admin (agreed scope).
   Registered in src/subsystems/index.js. */
export const permissions = {
  'plant.access': 'เข้าใช้ระบบตรวจสอบข้อกำหนด (หน้าหลัก)',
  'plant.check': 'เลือกพืช/กิจกรรม ตรวจสอบ บันทึก ดูประวัติของตนเอง และพิมพ์ผล (U1–U7)',
  'plant.manage': 'จัดการข้อกำหนด ความสัมพันธ์ เอกสาร แหล่งอ้างอิง เวอร์ชัน และการเผยแพร่ (U8–U13)'
}

export const rolePermissions = {
  Admin: ['plant.access', 'plant.manage'],
  Farmer: ['plant.access', 'plant.check']
}
