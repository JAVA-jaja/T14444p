/* Fixed option lists from the scope document. */
export const LAW_TYPES = ['พระราชบัญญัติ', 'กฎกระทรวง', 'ประกาศ', 'มาตรฐาน GAP']
export const LAW_STATUSES = ['ใช้บังคับ', 'ยังไม่มีผลใช้บังคับ', 'ยกเลิกแล้ว']
export const PLANT_RELATIONS = ['ใช้บังคับกับพันธุ์พืชนี้', 'เกี่ยวกับการขึ้นทะเบียนพันธุ์', 'มาตรฐานการผลิตพืชนี้', 'อ้างอิงทั่วไป']

/** What a verification record checks. */
export const TARGET_LABEL = { main: 'ข้อมูลหลักของกฎหมาย', version: 'เนื้อหาเวอร์ชัน', summary: 'สรุปกฎหมาย' }

/** Verification status → icon + label. */
export const VERIFICATION_STATUS = {
  pass: { icon: 'check-circle', label: 'ตรวจสอบแล้ว' },
  pending: { icon: 'clock', label: 'รอตรวจสอบ' },
  fail: { icon: 'x-circle', label: 'ไม่ผ่านการตรวจสอบ' },
  none: { icon: 'minus-circle', label: 'ยังไม่ได้ตรวจสอบ' }
}

export const SUMMARY_SECTION_TITLES = ['กฎหมายนี้เกี่ยวกับอะไร', 'ใครต้องปฏิบัติตาม', 'เกษตรกรทำอะไรได้บ้าง / ต้องระวังอะไร', 'เปลี่ยนจากฉบับก่อนอย่างไร']
