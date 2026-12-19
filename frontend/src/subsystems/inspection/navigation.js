const item = (route, label, icon) => ({ route, label, icon })

const STAFF_GROUPS = [
  {
    label: 'งานตรวจสอบและอนุมัติ',
    items: [
      item('inspection.queue', 'คิวคำขอรอตรวจสอบ', 'clipboard-check'),
      item('inspection.history', 'ประวัติการพิจารณา', 'check-square')
    ]
  }
]

export const NAV = {
  Admin: STAFF_GROUPS,
  Verifier: STAFF_GROUPS
}

export const PARENT_ROUTE = {
  'inspection.detail': 'inspection.queue'
}
