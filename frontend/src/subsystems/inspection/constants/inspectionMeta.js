/* ข้อมูลอ้างอิงเฉพาะของระบบที่ 4: ระบบตรวจสอบและอนุมัติคำขอ */
import {
  APPLICATION_TYPES,
  APPLICATION_STATUS_META,
  DOCUMENT_VERIFY_META
} from '@/subsystems/application/constants/applicationMeta'

export { APPLICATION_TYPES }

export const APPLICATION_TYPE_MAP = Object.fromEntries(
  APPLICATION_TYPES.map(t => [t.value, { ...t, shortLabel: t.value }])
)

export const APPLICATION_STATUSES = APPLICATION_STATUS_META

export const DOCUMENT_VERIFY_STATUSES = {
  PENDING: { label: DOCUMENT_VERIFY_META.PENDING?.label || 'รอตรวจสอบ', cls: 'pending', icon: 'clock' },
  VERIFIED: { label: DOCUMENT_VERIFY_META.VERIFIED?.label || 'ตรวจสอบแล้ว', cls: 'pass', icon: 'check-circle' },
  PASSED: { label: 'ผ่านการตรวจสอบ', cls: 'pass', icon: 'check-circle' },
  REJECTED: { label: DOCUMENT_VERIFY_META.REJECTED?.label || 'ไม่ผ่านการตรวจสอบ', cls: 'fail', icon: 'x-circle' }
}

export const PRIORITY_LEVELS = {
  HIGH: { label: 'ด่วนมาก', badge: 'b-err' },
  NORMAL: { label: 'ปกติ', badge: 'b-olive' },
  LOW: { label: 'ทั่วไป', badge: 'b-neu' }
}

export const ASSIGNMENT_STATUSES = {
  UNASSIGNED: { label: 'ยังไม่มอบหมาย', badge: 'b-neu' },
  ASSIGNED: { label: 'มอบหมายแล้ว', badge: 'b-warn' },
  ACCEPTED: { label: 'รับเรื่องตรวจแล้ว', badge: 'b-olive' },
  COMPLETED: { label: 'ดำเนินการเสร็จสิ้น', badge: 'b-ok' }
}

export const INSPECTION_RESULTS = {
  PASSED: { label: 'ผ่านเกณฑ์การตรวจสอบ', badge: 'b-ok' },
  NEED_REVISION: { label: 'ต้องส่งกลับให้ผู้ยื่นแก้ไข', badge: 'b-err' },
  FAILED: { label: 'ไม่ผ่านเกณฑ์', badge: 'b-err' }
}

export const APPROVAL_DECISIONS = {
  APPROVED: { label: 'อนุมัติคำขอ', badge: 'b-ok' },
  REJECTED: { label: 'ไม่อนุมัติคำขอ', badge: 'b-err' }
}

export const DOCUMENT_REJECT_TYPES = [
  { RejectionType_Id: 1, ReasonCode: 'DOC_INCOMPLETE', ReasonTitleTH: 'เอกสารไม่ครบถ้วน / ขาดหน้าสำคัญ', ReasonCategory: 'ความครบถ้วน', IsActive: true },
  { RejectionType_Id: 2, ReasonCode: 'DOC_BLURRY', ReasonTitleTH: 'ไฟล์ไม่ชัดเจน / ภาพเบลอ / อ่านข้อความไม่ได้', ReasonCategory: 'คุณภาพไฟล์', IsActive: true },
  { RejectionType_Id: 3, ReasonCode: 'DOC_EXPIRED', ReasonTitleTH: 'เอกสารหมดอายุหรือยังไม่ได้รับรองสำเนา', ReasonCategory: 'ความถูกต้อง', IsActive: true },
  { RejectionType_Id: 4, ReasonCode: 'DOC_MISMATCH', ReasonTitleTH: 'ข้อมูลในเอกสารไม่ตรงกับคำขอที่กรอก', ReasonCategory: 'ความสอดคล้อง', IsActive: true },
  { RejectionType_Id: 5, ReasonCode: 'DOC_OTHER', ReasonTitleTH: 'เหตุผลอื่นๆ (ระบุในหมายเหตุ)', ReasonCategory: 'อื่นๆ', IsActive: true }
]

export const OFFICER_ROSTER = [
  { User_Id: 2001, FullName: 'นายสมชาย ตรวจดี (เจ้าหน้าที่ตรวจพันธุ์พืช)' },
  { User_Id: 2002, FullName: 'นางสาววิภาดา พิจารณา (นักวิชาการเกษตร)' },
  { User_Id: 2003, FullName: 'ดร.ปิยะ อนุมัติสิทธิ์ (ผู้อนุมัติ)' }
]

export const isInspectableStatus = status =>
  status === 'SUBMITTED' || status === 'RESUBMITTED' || status === 'UNDER_REVIEW' || status === 'PENDING_APPROVAL'
