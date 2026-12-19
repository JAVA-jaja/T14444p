export const permissions = {
  'cert.access': 'เข้าใช้งานระบบใบรับรองและต่ออายุ',
  'cert.my.view': 'ดูใบรับรองของตนเอง ดาวน์โหลด และขอต่ออายุ',
  'cert.manage': 'จัดการใบรับรอง พิจารณาต่ออายุ และระงับ/เพิกถอน'
}

export const rolePermissions = {
  Admin: ['cert.access'],
  Verifier: ['cert.access', 'cert.manage'],
  Farmer: ['cert.access', 'cert.my.view'],
  Public: ['cert.access']
}
