export const permissions = {
  'checklist.access': 'เปิดระบบเช็กลิสต์และเอกสาร',
  'checklist.use': 'สร้างและจัดการเช็กลิสต์ของตนเอง',
  'checklist.manage': 'จัดการแม่แบบเช็กลิสต์และไฟล์ตัวอย่าง'
}
export const rolePermissions = {
  Admin: ['checklist.access', 'checklist.manage'],
  Farmer: ['checklist.access', 'checklist.use']
}
