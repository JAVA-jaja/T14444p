export const permissions = {
  'plant-registry.view': 'ค้นหาและดูข้อมูลพันธุ์พืช',
  'plant-registry.manage': 'เพิ่ม แก้ไข และดูประวัติการแก้ไขพันธุ์พืช'
}

export const rolePermissions = {
  Admin: ['plant-registry.view'],
  Verifier: ['plant-registry.view', 'plant-registry.manage'],
  Farmer: ['plant-registry.view'],
  Public: ['plant-registry.view']
}
