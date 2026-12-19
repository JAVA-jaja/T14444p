/* Platform-level navigation shared by all 10 subsystems (Sidebar Kit).
   Subsystems built in this app are registered in src/subsystems/index.js (home page + menus). */
export const PLATFORM_NAME = 'แพลตฟอร์มสารสนเทศสิทธิพันธุ์พืช'

export const SUBSYSTEMS = [
  { icon: 'bell', name: 'ระบบแจ้งเตือนและติดตามสถานะพันธุ์พืช' },
  { icon: 'file-plus', name: 'ระบบยื่นคำขอรับรองและขึ้นทะเบียน' },
  { icon: 'users', name: 'ระบบจัดการผู้ใช้งานและสิทธิ์เข้าถึง' },
  { icon: 'leaf', name: 'ระบบทะเบียนพันธุ์พืช' },
  { icon: 'list-checks', name: 'ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม' },
  { icon: 'bar-chart', name: 'ระบบรายงานและสถิติ' },
  { icon: 'check-square', name: 'ระบบตรวจสอบและอนุมัติคำขอ' },
  { icon: 'clipboard-check', name: 'ระบบเช็กลิสต์และเอกสาร' },
  { icon: 'award', name: 'ระบบใบรับรองและต่ออายุ' },
  { icon: 'scale', name: 'ระบบคลังกฎหมายและมาตรฐาน' }
]

export const PLATFORM_SUB = `ระบบงาน ${SUBSYSTEMS.length} ระบบในแพลตฟอร์มเดียว` // same wording as the team's login page

/** Index of this subsystem (ระบบคลังกฎหมายและมาตรฐาน). */
export const CURRENT_SUBSYSTEM = 9

/** Index of the user-management subsystem, which owns identity and roles. */
export const USER_MANAGEMENT_SUBSYSTEM = 2
