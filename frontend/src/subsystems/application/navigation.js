const item = (route, label, icon) => ({ route, label, icon })

export const NAV = {
  Admin: [
    {
      label: 'จัดการคำขอ',
      items: [
        item('application.list', 'รายการคำขอทั้งหมด', 'file-text'),
        item('application.new', 'ยื่นคำขอใหม่', 'file-plus')
      ]
    }
  ],
  Farmer: [
    {
      label: 'คำขอของฉัน',
      items: [
        item('application.list', 'รายการคำขอของฉัน', 'file-text'),
        item('application.new', 'ยื่นคำขอใหม่', 'file-plus')
      ]
    }
  ],
  Verifier: [
    {
      label: 'ตรวจสอบคำขอ',
      items: [
        item('application.list', 'รายการคำขอทั้งหมด', 'file-text')
      ]
    }
  ]
}

export const PARENT_ROUTE = {
  'application.detail': 'application.list',
  'application.edit': 'application.list'
}
