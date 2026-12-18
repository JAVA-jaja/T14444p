export const permissions = {
  'plant.view': 'ค้นหาและดูข้อมูลพันธุ์พืช',
  'plant.manage': 'เพิ่ม แก้ไข และดูประวัติการแก้ไขพันธุ์พืช'
}

export const rolePermissions = {
  Admin: ['plant.view'],
  Verifier: ['plant.view', 'plant.manage'],
  Farmer: ['plant.view'],
  Public: ['plant.view']
}
