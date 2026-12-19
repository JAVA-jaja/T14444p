export const permissions = {
  'inspection.view': 'ดูคิวงานและรายละเอียดคำขอที่รอตรวจสอบ/อนุมัติ',
  'inspection.assign': 'มอบหมายงานตรวจสอบคำขอให้เจ้าหน้าที่',
  'inspection.review': 'ตรวจสอบเอกสาร คุณสมบัติ และส่งกลับคำขอให้แก้ไข',
  'inspection.approve': 'พิจารณาอนุมัติหรือไม่อนุมัติคำขอรับรองและขึ้นทะเบียน'
}

export const rolePermissions = {
  Admin: ['inspection.view', 'inspection.assign', 'inspection.review', 'inspection.approve'],
  Verifier: ['inspection.view', 'inspection.review', 'inspection.approve'],
  Farmer: [],
  Public: []
}
