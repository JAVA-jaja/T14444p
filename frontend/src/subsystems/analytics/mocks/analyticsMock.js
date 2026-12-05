export const FILTER_OPTIONS = {
  periods: [
    { value: '7d', label: '7 วันที่ผ่านมา' },
    { value: '30d', label: '30 วันที่ผ่านมา' },
    { value: '90d', label: '90 วันที่ผ่านมา' },
    { value: 'empty', label: 'ช่วงเวลาที่ไม่มีข้อมูล (ทดสอบ Empty State)' }
  ],
  areas: [
    { value: 'all', label: 'ทุกพื้นที่' },
    { value: 'north', label: 'ภาคเหนือ' },
    { value: 'northeast', label: 'ภาคตะวันออกเฉียงเหนือ' },
    { value: 'central', label: 'ภาคกลาง' },
    { value: 'south', label: 'ภาคใต้' }
  ],
  certTypes: [
    { value: 'all', label: 'ทุกประเภทใบรับรอง' },
    { value: 'gap', label: 'มาตรฐาน GAP' },
    { value: 'pvp', label: 'คุ้มครองพันธุ์พืชใหม่ (PVP)' },
    { value: 'organic', label: 'เกษตรอินทรีย์' }
  ]
}

// U10-01 Dashboard ภาระงานคำขอ
export const DASHBOARD_DATA = {
  '30d': {
    summary: {
      incoming: 248,
      incomingPrev: 215,
      pending: 42,
      pendingPrev: 49,
      approved: 184,
      decided: 206, // ตัวหารสำหรับอัตราการอนุมัติ
      decidedPrev: 180,
      approvedPrev: 156
    },
    weeklyRequests: [
      { label: 'สัปดาห์ 1', incoming: 54, approved: 42 },
      { label: 'สัปดาห์ 2', incoming: 61, approved: 48 },
      { label: 'สัปดาห์ 3', incoming: 68, approved: 45 },
      { label: 'สัปดาห์ 4', incoming: 65, approved: 49 }
    ],
    pendingByAge: [
      { label: '0–3 วัน', count: 18 },
      { label: '4–7 วัน', count: 14 },
      { label: '8–14 วัน', count: 7 },
      { label: 'มากกว่า 14 วัน', count: 3 }
    ],
    officerWorkload: [
      { name: 'สมหญิง ตรวจดี', assigned: 18, completed: 42, avgDays: 2.8 },
      { name: 'วิชัย พิจารณา', assigned: 14, completed: 38, avgDays: 3.1 },
      { name: 'กมลวรรณ รักพืช', assigned: 10, completed: 35, avgDays: 2.5 }
    ]
  },
  '7d': {
    summary: {
      incoming: 65,
      incomingPrev: 68,
      pending: 19,
      pendingPrev: 22,
      approved: 42,
      decided: 46,
      decidedPrev: 50,
      approvedPrev: 44
    },
    weeklyRequests: [
      { label: 'จ.', incoming: 12, approved: 9 },
      { label: 'อ.', incoming: 10, approved: 8 },
      { label: 'พ.', incoming: 14, approved: 10 },
      { label: 'พฤ.', incoming: 11, approved: 7 },
      { label: 'ศ.', incoming: 18, approved: 8 }
    ],
    pendingByAge: [
      { label: '0–3 วัน', count: 12 },
      { label: '4–7 วัน', count: 5 },
      { label: '8–14 วัน', count: 2 },
      { label: 'มากกว่า 14 วัน', count: 0 }
    ],
    officerWorkload: [
      { name: 'สมหญิง ตรวจดี', assigned: 8, completed: 15, avgDays: 2.4 },
      { name: 'วิชัย พิจารณา', assigned: 6, completed: 14, avgDays: 2.9 },
      { name: 'กมลวรรณ รักพืช', assigned: 5, completed: 13, avgDays: 2.2 }
    ]
  },
  '90d': {
    summary: {
      incoming: 712,
      incomingPrev: 640,
      pending: 42,
      pendingPrev: 58,
      approved: 590,
      decided: 670,
      decidedPrev: 582,
      approvedPrev: 501
    },
    weeklyRequests: [
      { label: 'เดือน 1', incoming: 215, approved: 180 },
      { label: 'เดือน 2', incoming: 249, approved: 205 },
      { label: 'เดือน 3', incoming: 248, approved: 205 }
    ],
    pendingByAge: [
      { label: '0–3 วัน', count: 18 },
      { label: '4–7 วัน', count: 14 },
      { label: '8–14 วัน', count: 7 },
      { label: 'มากกว่า 14 วัน', count: 3 }
    ],
    officerWorkload: [
      { name: 'สมหญิง ตรวจดี', assigned: 18, completed: 145, avgDays: 2.7 },
      { name: 'วิชัย พิจารณา', assigned: 14, completed: 132, avgDays: 3.0 },
      { name: 'กมลวรรณ รักพืช', assigned: 10, completed: 118, avgDays: 2.6 }
    ]
  }
}

// U10-02 คำขอที่ควรตรวจก่อน
export const PRIORITY_QUEUE_MOCK = [
  {
    id: 'REQ-2569-0142',
    applicant: 'นายประยูร ทำนาดี',
    plant: 'ข้าวหอมมะลิ 105',
    certType: 'มาตรฐาน GAP',
    area: 'ภาคตะวันออกเฉียงเหนือ',
    submittedDaysAgo: 16,
    score: 96,
    reasons: [
      'ค้างตรวจเกินเกณฑ์ SLA (16 วัน)',
      'ใกล้ครบกำหนดรอบเก็บเกี่ยวตามฤดูกาล',
      'เอกสารประกอบครบถ้วนพร้อมพิจารณา'
    ]
  },
  {
    id: 'REQ-2569-0158',
    applicant: 'วิสาหกิจชุมชนสวนลำไย',
    plant: 'ลำไยอีดอ',
    certType: 'มาตรฐาน GAP',
    area: 'ภาคเหนือ',
    submittedDaysAgo: 12,
    score: 88,
    reasons: [
      'คำขอต่ออายุใบรับรองที่จะหมดอายุใน 10 วัน',
      'ค้างตรวจ 12 วัน'
    ]
  },
  {
    id: 'REQ-2569-0163',
    applicant: 'บริษัท เมล็ดพันธุ์ไทย จำกัด',
    plant: 'ข้าวโพดหวานลูกผสม',
    certType: 'คุ้มครองพันธุ์พืชใหม่ (PVP)',
    area: 'ภาคกลาง',
    submittedDaysAgo: 9,
    score: 79,
    reasons: [
      'พันธุ์พืชใหม่ที่มีผลกระทบเชิงพาณิชย์สูง',
      'ผ่านการตรวจสอบเบื้องต้นแล้ว'
    ]
  },
  {
    id: 'REQ-2569-0171',
    applicant: 'นางสาวมาลี ปลูกผัก',
    plant: 'ผักสลัดอินทรีย์',
    certType: 'เกษตรอินทรีย์',
    area: 'ภาคกลาง',
    submittedDaysAgo: 5,
    score: 64,
    reasons: [
      'ยื่นคำขอซ้ำหลังแก้ไขเอกสารครบถ้วน'
    ]
  }
]

// U10-03 วิเคราะห์ SLA
export const SLA_DATA_MOCK = {
  '30d': {
    sufficient: true,
    steps: [
      { step: 'รับคำขอและตรวจเอกสารเบื้องต้น', targetDays: 2, medianDays: 1.5, overTargetPct: 12 },
      { step: 'ตรวจสอบข้อกำหนดตามพืชและพื้นที่', targetDays: 5, medianDays: 4.2, overTargetPct: 24 },
      { step: 'ตรวจประเมินภาคสนาม', targetDays: 7, medianDays: 8.1, overTargetPct: 41 },
      { step: 'พิจารณาอนุมัติและออกใบรับรอง', targetDays: 3, medianDays: 2.0, overTargetPct: 8 }
    ]
  },
  '7d': {
    sufficient: true,
    steps: [
      { step: 'รับคำขอและตรวจเอกสารเบื้องต้น', targetDays: 2, medianDays: 1.2, overTargetPct: 8 },
      { step: 'ตรวจสอบข้อกำหนดตามพืชและพื้นที่', targetDays: 5, medianDays: 3.8, overTargetPct: 18 },
      { step: 'ตรวจประเมินภาคสนาม', targetDays: 7, medianDays: 6.5, overTargetPct: 29 },
      { step: 'พิจารณาอนุมัติและออกใบรับรอง', targetDays: 3, medianDays: 1.8, overTargetPct: 5 }
    ]
  },
  'empty': {
    sufficient: false,
    steps: []
  }
}

// U10-04 วิเคราะห์การค้นหา
export const SEARCH_ANALYTICS_MOCK = {
  '30d': {
    sufficient: true,
    topPlants: [
      { name: 'ข้าวหอมมะลิ 105', count: 412 },
      { name: 'ทุเรียนหมอนทอง', count: 328 },
      { name: 'ลำไยอีดอ', count: 245 },
      { name: 'มันสำปะหลัง', count: 189 },
      { name: 'อ้อยโรงงาน', count: 142 }
    ],
    topLaws: [
      { name: 'พระราชบัญญัติคุ้มครองพันธุ์พืช พ.ศ. 2542', count: 520 },
      { name: 'มาตรฐาน GAP สำหรับข้าว (มกษ. 4400)', count: 384 },
      { name: 'กฎกระทรวงว่าด้วยการจดทะเบียนพันธุ์พืชใหม่', count: 276 },
      { name: 'ประกาศกรมวิชาการเกษตร เรื่อง เกษตรอินทรีย์', count: 195 }
    ],
    trend: [
      { label: 'สัปดาห์ 1', searches: 410 },
      { label: 'สัปดาห์ 2', searches: 485 },
      { label: 'สัปดาห์ 3', searches: 530 },
      { label: 'สัปดาห์ 4', searches: 612 }
    ],
    zeroResultQueries: [
      { id: 'zq-1', query: 'กัญชงอุตสาหกรรม GAP', count: 48, lastSearched: '04/12/2569' },
      { id: 'zq-2', query: 'ต่ออายุ PVP ออนไลน์', count: 35, lastSearched: '05/12/2569' },
      { id: 'zq-3', query: 'ทุเรียนนอกฤดู ใบรับรอง', count: 27, lastSearched: '03/12/2569' },
      { id: 'zq-4', query: 'ค่าธรรมเนียมตรวจแปลงอินทรีย์', count: 19, lastSearched: '02/12/2569' }
    ]
  },
  'empty': {
    sufficient: false,
    topPlants: [],
    topLaws: [],
    trend: [],
    zeroResultQueries: []
  }
}

// U10-05 & U10-06 ประวัติการส่งออกรายงาน
export const EXPORT_HISTORY_MOCK = [
  {
    id: 'EXP-2569-103',
    createdAt: '04/12/2569 14:20',
    createdBy: 'สมชาย ใจดี (ผู้ดูแลระบบ)',
    format: 'PDF',
    filters: { period: '30d', area: 'all', certType: 'gap' },
    filterSummary: '30 วันที่ผ่านมา · ทุกพื้นที่ · มาตรฐาน GAP',
    sections: ['สรุปคำขอ', 'วิเคราะห์ SLA']
  },
  {
    id: 'EXP-2569-102',
    createdAt: '01/12/2569 09:45',
    createdBy: 'สมหญิง ตรวจดี (เจ้าหน้าที่)',
    format: 'Excel',
    filters: { period: '90d', area: 'northeast', certType: 'all' },
    filterSummary: '90 วันที่ผ่านมา · ภาคตะวันออกเฉียงเหนือ · ทุกประเภทใบรับรอง',
    sections: ['สรุปคำขอ', 'ภาระงานเจ้าหน้าที่']
  }
]

// U10-07 ตั้งค่าแม่แบบรายงาน
export const TEMPLATE_SETTINGS_MOCK = {
  agencyName: 'กรมวิชาการเกษตร — ศูนย์สารสนเทศสิทธิพันธุ์พืช',
  logoName: 'doa-logo.png',
  logoPreviewUrl: '',
  footerText: 'เอกสารนี้สร้างโดยระบบสารสนเทศสิทธิพันธุ์พืช เพื่อใช้ในการอ้างอิงภายในหน่วยงานเท่านั้น'
}

// U10-08 ข้อมูลเกษตรกรสำหรับส่งออก
export const FARMER_EXPORT_MOCK = {
  farmerName: 'ประยูร ทำนาดี',
  hasCalendarEvents: true,
  requestsCount: 3,
  docsReadyPct: 92,
  certificatesCount: 2
}

// U10-09 วิเคราะห์ปัญหาที่พบบ่อย
export const COMMON_ISSUES_MOCK = {
  sufficient: true,
  failedChecklistItems: [
    { id: 'iss-1', item: 'ไม่มีบันทึกการใช้สารเคมีและปุ๋ยย้อนหลัง 6 เดือน', plant: 'ข้าวหอมมะลิ 105', certType: 'gap', count: 64 },
    { id: 'iss-2', item: 'แผนผังแปลงปลูกไม่ระบุพิกัด GPS ชัดเจน', plant: 'ลำไยอีดอ', certType: 'gap', count: 49 },
    { id: 'iss-3', item: 'เอกสารรับรองแหล่งที่มาของเมล็ดพันธุ์ไม่ครบถ้วน', plant: 'ข้าวโพดหวานลูกผสม', certType: 'pvp', count: 31 }
  ],
  rejectionReasons: [
    { id: 'rej-1', reason: 'ไม่ผ่านเกณฑ์ระยะห่างพื้นที่กันชน (Buffer Zone)', count: 42 },
    { id: 'rej-2', reason: 'ผู้ยื่นคำขอไม่แก้ไขเอกสารภายใน 15 วัน', count: 38 },
    { id: 'rej-3', reason: 'ตัวอย่างพันธุ์พืชไม่ตรงกับเอกสารที่ยื่นจดทะเบียน', count: 21 }
  ]
}

// U10-10 รายการปรับปรุงเนื้อหา
export const CONTENT_IMPROVEMENTS_MOCK = [
  {
    id: 'IMP-001',
    sourceType: 'U10-09',
    sourceKey: 'iss-1',
    title: 'เพิ่มตัวอย่างแบบฟอร์มบันทึกการใช้สารเคมี 6 เดือนในหน้าคำแนะนำ GAP',
    targetLink: '/platform/7',
    targetLabel: 'ระบบเช็กลิสต์และเอกสาร',
    status: 'กำลังทำ',
    updatedAt: '03/12/2569',
    history: [
      { status: 'ใหม่', at: '01/12/2569 10:00', by: 'สมชาย ใจดี' },
      { status: 'กำลังทำ', at: '03/12/2569 14:15', by: 'สมชาย ใจดี' }
    ]
  },
  {
    id: 'IMP-002',
    sourceType: 'U10-04',
    sourceKey: 'zq-2',
    title: 'เพิ่มคำสำคัญและบทความเรื่อง "ต่ออายุ PVP ออนไลน์"',
    targetLink: '/platform/9',
    targetLabel: 'ระบบคลังกฎหมายและมาตรฐาน',
    status: 'ใหม่',
    updatedAt: '05/12/2569',
    history: [
      { status: 'ใหม่', at: '05/12/2569 09:30', by: 'สมชาย ใจดี' }
    ]
  }
]
