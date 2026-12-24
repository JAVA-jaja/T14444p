/* Metadata, constants, status labels, and document checklist for ระบบยื่นคำขอรับรองและขึ้นทะเบียน. */

export const APPLICATION_SUBSYSTEM = 1

export const APPLICATION_TYPES = [
  {
    value: 'ขึ้นทะเบียนพันธุ์พืชใหม่',
    label: 'ขึ้นทะเบียนพันธุ์พืชใหม่ (พ.พ. 1)',
    description: 'สำหรับพันธุ์พืชใหม่ที่มีความแตกต่าง ความสม่ำเสมอ และความคงตัว (DUS)',
    icon: 'leaf'
  },
  {
    value: 'ขอรับรองพันธุ์พืชพื้นเมืองเฉพาะถิ่น',
    label: 'ขอรับรองพันธุ์พืชพื้นเมืองเฉพาะถิ่น',
    description: 'สำหรับพันธุ์พืชพื้นเมืองที่พบเฉพาะในท้องถิ่นหรือชุมชน',
    icon: 'award'
  },
  {
    value: 'ขอรับรองพันธุ์พืชป่า',
    label: 'ขอรับรองพันธุ์พืชป่า',
    description: 'สำหรับพันธุ์พืชป่าหรือพันธุ์ไม้ป่าเพื่อการอนุรักษ์และใช้ประโยชน์',
    icon: 'shield-check'
  },
  {
    value: 'ขอต่ออายุใบสำคัญการขึ้นทะเบียน',
    label: 'ขอต่ออายุใบสำคัญการขึ้นทะเบียน',
    description: 'ยื่นต่ออายุสิทธิคุ้มครองพันธุ์พืชก่อนครบกำหนด',
    icon: 'refresh'
  }
]

export const CROP_TYPES = [
  'ข้าว',
  'ข้าวโพด',
  'อ้อย',
  'มันสำปะหลัง',
  'ยางพารา',
  'ไม้ผล / พืชสวน',
  'พืชผัก',
  'พืชสมุนไพร',
  'อื่นๆ'
]

export const APPLICATION_STATUS_META = {
  DRAFT: { label: 'แบบร่าง', badgeClass: 'b-neu', icon: 'pencil' },
  SUBMITTED: { label: 'ยื่นคำขอแล้ว', badgeClass: 'b-olive', icon: 'clock' },
  UNDER_REVIEW: { label: 'กำลังตรวจสอบ', badgeClass: 'b-warn', icon: 'search' },
  NEED_REVISION: { label: 'ส่งกลับแก้ไข', badgeClass: 'b-err', icon: 'alert-circle' },
  RESUBMITTED: { label: 'ยื่นแก้ไขแล้ว', badgeClass: 'b-olive', icon: 'refresh' },
  PENDING_APPROVAL: { label: 'รออนุมัติ', badgeClass: 'b-warn', icon: 'clock' },
  APPROVED: { label: 'อนุมัติแล้ว', badgeClass: 'b-ok', icon: 'check-circle' },
  REJECTED: { label: 'ไม่อนุมัติ', badgeClass: 'b-err', icon: 'x-circle' },
  CANCELLED: { label: 'ยกเลิกคำขอ', badgeClass: 'b-neu', icon: 'minus-circle' }
}

export const DOCUMENT_VERIFY_META = {
  PENDING: { label: 'รอตรวจสอบ', vsClass: 'pending', icon: 'clock' },
  VERIFIED: { label: 'ตรวจสอบแล้ว', vsClass: 'pass', icon: 'check-circle' },
  PASSED: { label: 'ผ่านการตรวจสอบ', vsClass: 'pass', icon: 'check-circle' },
  REJECTED: { label: 'ไม่ผ่านการตรวจสอบ', vsClass: 'fail', icon: 'x-circle' },
  NONE: { label: 'ยังไม่ได้ตรวจสอบ', vsClass: 'none', icon: 'minus-circle' }
}

export const REQUIRED_DOCUMENT_TYPES = [
  {
    type: 'แบบคำขอรับรอง/ขึ้นทะเบียน (พ.พ. 1)',
    required: true,
    hint: 'ไฟล์ PDF หรือรูปภาพคำขอที่ลงนามรับรองแล้ว'
  },
  {
    type: 'สำเนาบัตรประจำตัวประชาชนผู้ยื่นคำขอ',
    required: true,
    hint: 'รับรองสำเนาถูกต้อง ไฟล์ PDF/JPG/PNG'
  },
  {
    type: 'เอกสารแสดงลักษณะประจำพันธุ์ (DUS / ภาพถ่ายพันธุ์พืช)',
    required: true,
    hint: 'คำอธิบายลักษณะทางพฤกษศาสตร์และภาพถ่ายประกอบ'
  },
  {
    type: 'หนังสือรับรองแหล่งที่มา/หนังสือยินยอม (ถ้ามี)',
    required: false,
    hint: 'กรณีขอรับรองพันธุ์พืชพื้นเมืองหรือมีผู้ร่วมพัฒนา'
  }
]

export const EDITABLE_STATUSES = ['DRAFT', 'NEED_REVISION']
export const CANCELLABLE_STATUSES = ['DRAFT', 'SUBMITTED', 'UNDER_REVIEW', 'NEED_REVISION', 'RESUBMITTED']
