/* ข้อมูลสาธิตสำหรับระบบใบรับรองและต่ออายุ (ใช้เมื่อ VITE_USE_MOCK=true) */

const isoDateOffset = days => {
  const d = new Date()
  d.setHours(0, 0, 0, 0)
  d.setDate(d.getDate() + days)
  const yyyy = d.getFullYear()
  const mm = String(d.getMonth() + 1).padStart(2, '0')
  const dd = String(d.getDate()).padStart(2, '0')
  return `${yyyy}-${mm}-${dd}`
}

const isoTsOffset = days => {
  const d = new Date()
  d.setDate(d.getDate() + days)
  return d.toISOString()
}

export const DEMO_FARMER_ID = 'FARMER-001'

export const initialCertificates = [
  {
    id: 'cert-001',
    certificateNumber: 'CERT-2569-00124',
    certificateType: 'รับรองพันธุ์พืชปลูก',
    applicationId: 'APP-2569-0088',
    farmerId: 'FARMER-001',
    farmerName: 'นายสมชาย ใจดี',
    varietyId: 'pv-001',
    varietyName: 'ข้าวหอมมะลิ 105',
    plantingArea: '15 ไร่ อ.เมือง จ.นครราชสีมา',
    status: 'ACTIVE',
    issueDate: isoDateOffset(-60),
    validFrom: isoDateOffset(-60),
    expiryDate: isoDateOffset(300),
    previousCertificateId: null,
    revokeReason: null,
    evidenceFileId: null,
    updatedAt: isoTsOffset(-60),
    version: 1
  },
  {
    id: 'cert-002',
    certificateNumber: 'CERT-2569-00125',
    certificateType: 'รับรองพันธุ์พืชปลูก',
    applicationId: 'APP-2569-0091',
    farmerId: 'FARMER-001',
    farmerName: 'นายสมชาย ใจดี',
    varietyId: 'pv-002',
    varietyName: 'ข้าวโพดหวานไฮบริกซ์ 3',
    plantingArea: '8 ไร่ อ.ปากช่อง จ.นครราชสีมา',
    status: 'ACTIVE',
    issueDate: isoDateOffset(-350),
    validFrom: isoDateOffset(-350),
    expiryDate: isoDateOffset(15), // ใกล้หมดอายุ (<= 30 วัน)
    previousCertificateId: null,
    revokeReason: null,
    evidenceFileId: null,
    updatedAt: isoTsOffset(-15),
    version: 1
  },
  {
    id: 'cert-003',
    certificateNumber: 'CERT-2568-00089',
    certificateType: 'รับรองพันธุ์พืชปลูก',
    applicationId: 'APP-2568-0045',
    farmerId: 'FARMER-001',
    farmerName: 'นายสมชาย ใจดี',
    varietyId: 'pv-003',
    varietyName: 'มันสำปะหลัง เกษตรศาสตร์ 50',
    plantingArea: '20 ไร่ อ.สีคิ้ว จ.นครราชสีมา',
    status: 'ACTIVE',
    issueDate: isoDateOffset(-380),
    validFrom: isoDateOffset(-380),
    expiryDate: isoDateOffset(-15), // หมดอายุแล้ว
    previousCertificateId: null,
    revokeReason: null,
    evidenceFileId: null,
    updatedAt: isoTsOffset(-30),
    version: 1
  },
  {
    id: 'cert-004',
    certificateNumber: 'CERT-2569-00130',
    certificateType: 'รับรองพันธุ์ควบคุม',
    applicationId: 'APP-2569-0102',
    farmerId: 'FARMER-001',
    farmerName: 'นายสมชาย ใจดี',
    varietyId: 'pv-004',
    varietyName: 'ทุเรียนหมอนทองคัดพิเศษ',
    plantingArea: '12 ไร่ อ.เมือง จ.จันทบุรี',
    status: 'SUSPENDED',
    issueDate: isoDateOffset(-45),
    validFrom: isoDateOffset(-45),
    expiryDate: isoDateOffset(320),
    previousCertificateId: null,
    revokeReason: 'ตรวจพบการขยายกิ่งพันธุ์โดยไม่แสดงเอกสารแหล่งที่มาตามเกณฑ์ควบคุม',
    evidenceFileId: 'file-ev-130',
    updatedAt: isoTsOffset(-5),
    version: 2
  },
  {
    id: 'cert-005',
    certificateNumber: 'CERT-2569-00140',
    certificateType: 'รับรองพันธุ์พืชปลูก',
    applicationId: 'APP-2569-0115',
    farmerId: 'FARMER-002',
    farmerName: 'นางมาลี รักษ์ดิน',
    varietyId: 'pv-001',
    varietyName: 'ข้าวหอมมะลิ 105',
    plantingArea: '10 ไร่ อ.พิมาย จ.นครราชสีมา',
    status: 'ACTIVE',
    issueDate: isoDateOffset(-90),
    validFrom: isoDateOffset(-90),
    expiryDate: isoDateOffset(275),
    previousCertificateId: null,
    revokeReason: null,
    evidenceFileId: null,
    updatedAt: isoTsOffset(-90),
    version: 1
  },
  {
    id: 'cert-006',
    certificateNumber: 'CERT-2569-00141',
    certificateType: 'รับรองพันธุ์พืชปลูก',
    applicationId: 'APP-2569-0118',
    farmerId: 'FARMER-002',
    farmerName: 'นางมาลี รักษ์ดิน',
    varietyId: 'pv-003',
    varietyName: 'มันสำปะหลัง เกษตรศาสตร์ 50',
    plantingArea: '18 ไร่ อ.โนนสูง จ.นครราชสีมา',
    status: 'ACTIVE',
    issueDate: isoDateOffset(-345),
    validFrom: isoDateOffset(-345),
    expiryDate: isoDateOffset(20),
    previousCertificateId: null,
    revokeReason: null,
    evidenceFileId: null,
    updatedAt: isoTsOffset(-20),
    version: 1
  }
]

export const initialRenewals = [
  {
    id: 'ren-001',
    previousCertificateId: 'cert-006',
    previousCertificateNumber: 'CERT-2569-00141',
    farmerId: 'FARMER-002',
    farmerName: 'นางมาลี รักษ์ดิน',
    varietyId: 'pv-003',
    varietyName: 'มันสำปะหลัง เกษตรศาสตร์ 50',
    plantingArea: '18 ไร่ อ.โนนสูง จ.นครราชสีมา',
    notes: 'ขอต่ออายุรอบปีถัดไป พื้นที่เพาะปลูกเดิมและผลผลิตผ่านเกณฑ์',
    attachmentFileIds: ['file-att-001'],
    attachmentNames: ['แบบคำขอต่ออายุ_2569.pdf'],
    status: 'PENDING_REVIEW',
    submittedAt: isoTsOffset(-2),
    reviewedBy: null,
    reviewedAt: null,
    reviewReason: null,
    newCertificateId: null
  }
]

export const initialAuditLogs = {
  'cert-001': [
    {
      id: 'log-101',
      certificateId: 'cert-001',
      officerId: 'SYSTEM-7',
      officerName: 'ระบบอนุมัติคำขอ',
      action: 'ISSUE',
      reason: 'ออกใบรับรองจากการอนุมัติคำขอ APP-2569-0088',
      evidenceFileId: null,
      timestamp: isoTsOffset(-60)
    }
  ],
  'cert-004': [
    {
      id: 'log-402',
      certificateId: 'cert-004',
      officerId: 'VERIFIER-001',
      officerName: 'วิภา ตรวจดี',
      action: 'SUSPEND',
      reason: 'ตรวจพบการขยายกิ่งพันธุ์โดยไม่แสดงเอกสารแหล่งที่มาตามเกณฑ์ควบคุม',
      evidenceFileId: 'file-ev-130',
      timestamp: isoTsOffset(-5)
    }
  ]
}
