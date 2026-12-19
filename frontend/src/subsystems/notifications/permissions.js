export const permissions = {
  'notifications.settings': 'ตั้งค่าช่องทางแจ้งเตือน (U9)',
  'notifications.admin': 'จัดการสถานะการส่งอีเมลและเทมเพลต (U9)'
}

export const rolePermissions = {
  Admin: [
    'notifications.settings',
    'notifications.admin'
  ],
  Verifier: [
    'notifications.settings'
  ],
  Farmer: [
    'notifications.settings'
  ]
}
