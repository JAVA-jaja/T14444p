export const permissions = {
  'users.profile': 'ดูและแก้ไขข้อมูลบัญชีของตนเอง',
  'users.manage': 'สร้าง แก้ไข และระงับบัญชีผู้ใช้',
  'users.roles.manage': 'กำหนดสิทธิ์การเข้าถึงตามบทบาท',
  'users.audit.view': 'ตรวจสอบประวัติการใช้งานของผู้ใช้'
}

export const rolePermissions = {
  Admin: ['users.profile', 'users.manage', 'users.roles.manage', 'users.audit.view'],
  Verifier: ['users.profile'],
  Farmer: ['users.profile'],
  Public: ['users.profile']
}
