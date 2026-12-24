const item = (route, label, icon) => ({ route, label, icon })

export const NAV = {
  Admin: [
    {
      label: 'ระบบแจ้งเตือน',
      items: [
        item('notifications.settings', 'ตั้งค่าช่องทางแจ้งเตือน', 'sliders'),
        item('notifications.logs', 'สถานะการส่งอีเมล', 'mail'),
        item('notifications.templates', 'เทมเพลตอีเมล', 'file-text')
      ]
    }
  ],
  Verifier: [
    {
      label: 'ระบบแจ้งเตือน',
      items: [
        item('notifications.settings', 'ตั้งค่าช่องทางแจ้งเตือน', 'sliders')
      ]
    }
  ],
  Farmer: [
    {
      label: 'ระบบแจ้งเตือน',
      items: [
        item('notifications.settings', 'ตั้งค่าช่องทางแจ้งเตือน', 'sliders')
      ]
    }
  ]
}

export const PARENT_ROUTE = {}
