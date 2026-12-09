export const PARENT_ROUTE = Object.fromEntries([
  ['users.home', 'users.home'], ['users.support', 'users.home'], ['users.roles', 'users.home'], ['users.audit', 'users.home'], ['users.profile', 'users.home']
])

const adminItems = [
  { route: 'users.home', label: 'บัญชีผู้ใช้', icon: 'users' },
  { route: 'users.support', label: 'รายการแจ้งปัญหา', icon: 'inbox' },
  { route: 'users.roles', label: 'บทบาทและสิทธิ์', icon: 'shield-check' },
  { route: 'users.audit', label: 'ประวัติการใช้งาน', icon: 'history' },
  { route: 'users.profile', label: 'ข้อมูลบัญชีของฉัน', icon: 'user' }
]
const profile = [{ label: 'บัญชีของฉัน', items: [{ route: 'users.profile', label: 'ข้อมูลบัญชีของฉัน', icon: 'user' }] }]

export const NAV = {
  Admin: [{ label: 'จัดการบัญชีและสิทธิ์', items: adminItems }],
  Verifier: profile,
  Farmer: profile,
  Public: profile
}
