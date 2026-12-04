const item = (route, label, icon) => ({ route, label, icon })

const viewMenu = [{ label: 'ทะเบียนพันธุ์พืช', items: [item('plant.catalog', 'แคตตาล็อกพันธุ์พืช', 'leaf')] }]

const verifierMenu = [
  {
    label: 'ทะเบียนพันธุ์พืช',
    items: [
      item('plant.catalog', 'แคตตาล็อกพันธุ์พืช', 'leaf'),
      item('plant.manage', 'จัดการทะเบียนพันธุ์พืช', 'pencil')
    ]
  }
]

export const NAV = {
  Admin: viewMenu,
  Verifier: verifierMenu,
  Farmer: viewMenu,
  Public: viewMenu
}

export const PARENT_ROUTE = {
  'plant.detail': 'plant.catalog'
}
