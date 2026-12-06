/* Permissions of ระบบคลังกฎหมายและมาตรฐาน (agreed table, FR/UC references in brackets).
   Registered in src/subsystems/index.js. */
export const permissions = {
  'law.access': 'เข้าใช้ระบบคลังกฎหมาย, ค้นหาและดูรายละเอียดกฎหมาย (FR5, FR7–8, U8)',
  'law.summary.read': 'อ่านสรุปกฎหมาย (FR9–10, U9)',
  'law.editHistory.view': 'ดูประวัติการแก้ไข (FR6, U4)',
  'law.manage': 'จัดการข้อมูล นำเข้ากฎหมายจากกฤษฎีกา เนื้อหา สรุป เวอร์ชัน หัวข้อ และการเชื่อมโยงพืช (FR1–4, FR15–16, U1–U3, U6–U7)',
  'law.verify': 'ตรวจสอบความถูกต้องและบันทึกผล (FR11–12, U5)',
  'law.latest.view': 'ดูวันที่ตรวจสอบความถูกต้องล่าสุด (FR13, U10)',
  'law.verificationHistory.view': 'ดูประวัติการตรวจสอบ (FR14, U11)'
}

const ALL = ['law.access', 'law.latest.view', 'law.verificationHistory.view']

export const rolePermissions = {
  Admin: [...ALL, 'law.summary.read', 'law.editHistory.view', 'law.manage', 'law.verify'],
  Verifier: [...ALL, 'law.summary.read', 'law.verify'],
  Farmer: [...ALL, 'law.summary.read'],
  Public: [...ALL]
}
