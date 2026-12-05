const item = (route, label, icon) => ({ route, label, icon })

export const NAV = {
  Admin: [
    {
      label: 'ภาพรวมและวิเคราะห์',
      items: [
        item('analytics.home', 'Dashboard ภาระงาน', 'bar-chart'),
        item('analytics.sla', 'วิเคราะห์ SLA', 'clock'),
        item('analytics.search', 'วิเคราะห์การค้นหา', 'search'),
        item('analytics.issues', 'วิเคราะห์ปัญหาที่พบบ่อย', 'alert-circle')
      ]
    },
    {
      label: 'รายงานและการปรับปรุง',
      items: [
        item('analytics.export', 'ส่งออกรายงาน', 'file-text'),
        item('analytics.history', 'ประวัติการส่งออก', 'history'),
        item('analytics.template', 'ตั้งค่าแม่แบบรายงาน', 'sliders'),
        item('analytics.improvements', 'รายการปรับปรุงเนื้อหา', 'list-checks')
      ]
    }
  ],
  Verifier: [
    {
      label: 'งานตรวจสอบและรายงาน',
      items: [
        item('analytics.home', 'Dashboard ภาระงาน', 'bar-chart'),
        item('analytics.priority', 'คำขอที่ควรตรวจก่อน', 'list-checks'),
        item('analytics.sla', 'วิเคราะห์ SLA', 'clock'),
        item('analytics.export', 'ส่งออกรายงาน', 'file-text'),
        item('analytics.history', 'ประวัติการส่งออก', 'history')
      ]
    }
  ],
  Farmer: [
    {
      label: 'ข้อมูลของฉัน',
      items: [
        item('analytics.farmer', 'ส่งออกข้อมูลของฉัน', 'download')
      ]
    }
  ]
}

export const PARENT_ROUTE = {}
