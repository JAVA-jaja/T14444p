/* Permissions of ระบบยื่นคำขอรับรองและขึ้นทะเบียน (Index 1).
   Registered in src/subsystems/index.js. */
export const permissions = {
  'application.view': 'ดูรายการและรายละเอียดคำขอรับรองและขึ้นทะเบียน',
  'application.create': 'สร้างและยื่นคำขอรับรองและขึ้นทะเบียนใหม่',
  'application.edit': 'แก้ไขและยกเลิกคำขอของตนเอง'
}

export const rolePermissions = {
  Admin: ['application.view', 'application.create', 'application.edit'],
  Farmer: ['application.view', 'application.create', 'application.edit'],
  Verifier: ['application.view']
}
