export const permissions = {
  'analytics.view': 'ดูแดชบอร์ดและสถิติคำขอ (U10-01, U10-02, U10-03)',
  'analytics.search': 'วิเคราะห์การค้นหา (U10-04)',
  'analytics.export': 'ส่งออกและสร้างรายงานซ้ำ (U10-05, U10-06)',
  'analytics.template': 'ตั้งค่าแม่แบบรายงาน (U10-07)',
  'analytics.farmer': 'ส่งออกข้อมูลส่วนบุคคลของเกษตรกร (U10-08)',
  'analytics.issues': 'วิเคราะห์ปัญหาและจัดการรายการปรับปรุงเนื้อหา (U10-09, U10-10)'
}

export const rolePermissions = {
  Admin: [
    'analytics.view',
    'analytics.search',
    'analytics.export',
    'analytics.template',
    'analytics.issues'
  ],
  Verifier: [
    'analytics.view',
    'analytics.export'
  ],
  Farmer: [
    'analytics.farmer'
  ]
}
