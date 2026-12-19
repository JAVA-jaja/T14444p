const item = (route, label, icon) => ({ route, label, icon })

export const NAV = {
  Admin: [
    {
      label: 'ใบรับรองมาตรฐาน',
      items: [item('cert.verify', 'ตรวจสอบใบรับรองสาธารณะ', 'shield-check')]
    }
  ],
  Public: [
    {
      label: 'ใบรับรองมาตรฐาน',
      items: [item('cert.verify', 'ตรวจสอบใบรับรองสาธารณะ', 'shield-check')]
    }
  ],
  Farmer: [
    {
      label: 'ใบรับรองของฉัน',
      items: [
        item('cert.my', 'คลังใบรับรองของฉัน', 'award'),
        item('cert.verify', 'ตรวจสอบใบรับรองสาธารณะ', 'shield-check')
      ]
    }
  ],
  Verifier: [
    {
      label: 'กำกับดูแลใบรับรอง',
      items: [
        item('cert.admin', 'แดชบอร์ดจัดการใบรับรอง', 'clipboard-check'),
        item('cert.verify', 'ตรวจสอบใบรับรองสาธารณะ', 'shield-check')
      ]
    }
  ]
}

export const PARENT_ROUTE = {
  'cert.renew': 'cert.my'
}
