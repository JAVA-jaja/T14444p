/* Accounts, role table and audit: the backend, or demo records kept in this browser when USERS_USE_MOCK. */
import { reactive } from 'vue'
import { http, USE_MOCK } from '@/shared/services/http'

const usersFlag = import.meta.env.VITE_USERS_USE_MOCK
export const USERS_USE_MOCK = usersFlag === undefined || usersFlag === '' ? USE_MOCK : String(usersFlag) !== 'false'

const KEY = 'plant-rights-user-admin-demo-v1'
const seed = {
  users: [
    { id: 'U-0001', name: 'สมชาย ใจดี', email: 'admin@t14.test', phone: '081-234-5678', address: 'เชียงใหม่', role: 'Admin', status: 'active' },
    { id: 'U-0002', name: 'วิภา ตรวจดี', email: 'verifier@t14.test', phone: '089-345-6789', address: 'กรุงเทพมหานคร', role: 'Verifier', status: 'active' },
    { id: 'U-0003', name: 'ประยูร ทำนาดี', email: 'farmer@t14.test', phone: '086-456-7890', address: 'สุพรรณบุรี', role: 'Farmer', status: 'active' },
    { id: 'U-0004', name: 'มาลี เกษตรไทย', email: 'malee@example.org', phone: '092-567-8901', address: 'ขอนแก่น', role: 'Farmer', status: 'suspended' },
    { id: 'U-0005', name: 'กมลชนก แสงทอง', email: 'public@t14.test', phone: '095-678-9012', address: 'เชียงราย', role: 'Public', status: 'active' }
  ],
  audit: [
    { at: '2026-12-07 09:42', actor: 'สมชาย ใจดี', action: 'แก้ไขข้อมูลบัญชี', target: 'วิภา ตรวจดี', detail: 'ปรับปรุงเบอร์โทรศัพท์' },
    { at: '2026-12-06 15:18', actor: 'สมชาย ใจดี', action: 'ระงับบัญชี', target: 'มาลี เกษตรไทย', detail: 'รอตรวจสอบคำขอจากผู้ดูแล' },
    { at: '2026-12-05 11:03', actor: 'สมชาย ใจดี', action: 'สร้างบัญชี', target: 'กมลชนก แสงทอง', detail: 'บทบาทบุคคลทั่วไป' },
    { at: '2026-12-04 16:25', actor: 'สมชาย ใจดี', action: 'เข้าสู่ระบบ', target: 'สมชาย ใจดี', detail: 'เข้าสู่ระบบสำเร็จ' }
  ],
  access: {
    Admin: ['home', 'users', 'roles', 'audit', 'notifications', 'applications', 'plants', 'requirements', 'reports', 'approvals', 'documents', 'certificates', 'laws'],
    Verifier: ['home', 'notifications', 'applications', 'plants', 'requirements', 'reports', 'approvals', 'documents', 'certificates', 'laws'],
    Farmer: ['home', 'applications', 'plants', 'requirements', 'documents', 'certificates'],
    Public: ['home', 'plants', 'requirements', 'laws']
  }
}

function read () {
  try { return { ...seed, ...JSON.parse(localStorage.getItem(KEY) || '{}') } } catch { return seed }
}

/* With the backend the store starts empty, so demo accounts never show while loading or when a request fails. */
export const demoStore = reactive(USERS_USE_MOCK ? read() : { users: [], audit: [], access: {} })
export const ROLE_OPTIONS = [
  { value: 'Admin', label: 'ผู้ดูแลระบบ' }, { value: 'Verifier', label: 'ผู้ตรวจสอบข้อมูล' },
  { value: 'Farmer', label: 'เกษตรกร' }, { value: 'Public', label: 'ผู้ใช้ทั่วไป' }
]
export const SYSTEM_OPTIONS = [
  ['home', 'หน้าแรกแพลตฟอร์ม'], ['users', 'จัดการผู้ใช้งาน'], ['roles', 'กำหนดบทบาทและสิทธิ์'],
  ['audit', 'ประวัติการใช้งาน'], ['notifications', 'แจ้งเตือนและติดตามสถานะ'], ['applications', 'ยื่นคำขอและขึ้นทะเบียน'],
  ['plants', 'ทะเบียนพันธุ์พืช'], ['requirements', 'ตรวจสอบข้อกำหนด'], ['reports', 'รายงานและสถิติ'],
  ['approvals', 'ตรวจสอบและอนุมัติ'], ['documents', 'เช็กลิสต์และเอกสาร'], ['certificates', 'ใบรับรองและต่ออายุ'], ['laws', 'คลังกฎหมายและมาตรฐาน']
].map(([key, label]) => ({ key, label }))

function persist () { try { localStorage.setItem(KEY, JSON.stringify(demoStore)) } catch { /* storage unavailable */ } }
function record (action, target, detail = '') {
  demoStore.audit.unshift({ at: new Date().toLocaleString('th-TH', { dateStyle: 'short', timeStyle: 'short' }), actor: 'สมชาย ใจดี (ตัวอย่าง)', action, target, detail })
  persist()
}
export async function loadUsers () {
  if (USERS_USE_MOCK) return demoStore.users
  const rows = await http.get('/users')
  demoStore.users.splice(0, demoStore.users.length, ...rows)
  return demoStore.users
}
export async function saveUser (data) {
  if (!USERS_USE_MOCK) {
    const payload = { name: data.name, email: data.email, phone: data.phone || '', address: data.address || '', role: data.role, password: data.password || null }
    const saved = data.id ? await http.put(`/users/${encodeURIComponent(data.id)}`, payload) : await http.post('/users', payload)
    const index = demoStore.users.findIndex(user => user.id === saved.id)
    if (index < 0) demoStore.users.unshift(saved)
    else demoStore.users.splice(index, 1, saved)
    return saved
  }
  const existing = demoStore.users.find(u => u.id === data.id)
  if (existing) { Object.assign(existing, data); record('แก้ไขข้อมูลบัญชี', data.name, 'ปรับปรุงข้อมูลบัญชีผู้ใช้') }
  else {
    const user = { ...data, id: `U-${String(Date.now()).slice(-4)}`, status: 'active' }
    demoStore.users.unshift(user); record('สร้างบัญชี', user.name, `บทบาท${ROLE_OPTIONS.find(r => r.value === user.role)?.label}`)
  }
  persist()
}
export async function changeStatus (user, status, reason) {
  if (!USERS_USE_MOCK) {
    const saved = await http.patch(`/users/${encodeURIComponent(user.id)}/status`, { status, reason })
    Object.assign(user, saved)
    return saved
  }
  user.status = status
  user.reason = status === 'active' ? '' : reason
  record(status === 'active' ? 'ปลดระงับบัญชี' : status === 'suspended' ? 'ระงับบัญชี' : 'ปิดใช้งานบัญชี', user.name, reason)
  persist()
}
export function saveAccess (role, keys) {
  demoStore.access[role] = keys
  record('ปรับสิทธิ์บทบาท', ROLE_OPTIONS.find(r => r.value === role)?.label || role, `เปิดสิทธิ์ ${keys.length} ระบบ`)
  persist()
}
export async function loadRoleAccess () {
  if (!USERS_USE_MOCK) {
    const access = await http.get('/users/roles')
    Object.assign(demoStore.access, access)
  }
  return demoStore.access
}
export async function saveAccessMatrix (matrix) {
  const changed = ROLE_OPTIONS.filter(role => JSON.stringify(demoStore.access[role.value]) !== JSON.stringify(matrix[role.value]))
  if (!changed.length) return false
  if (!USERS_USE_MOCK) {
    const access = await http.put('/users/roles', Object.fromEntries(ROLE_OPTIONS.map(role => [role.value, [...matrix[role.value]]])))
    Object.assign(demoStore.access, access)
    return true
  }
  for (const role of changed) demoStore.access[role.value] = [...matrix[role.value]]
  record('ปรับสิทธิ์บทบาท', changed.map(role => role.label).join(', '), `แก้ไข ${changed.length} บทบาท`)
  persist()
  return true
}
export async function loadAudit () {
  if (!USERS_USE_MOCK) {
    const rows = await http.get('/users/audit')
    demoStore.audit.splice(0, demoStore.audit.length, ...rows.map(row => ({
      ...row,
      at: Number.isNaN(Date.parse(row.at)) ? row.at : new Date(row.at).toLocaleString('th-TH', { dateStyle: 'short', timeStyle: 'short' })
    })))
  }
  return demoStore.audit
}
export async function loadSupportRequests () {
  return http.get('/support-requests')
}
export async function reviewSupportRequest (id, status, adminNote) {
  return http.patch(`/support-requests/${encodeURIComponent(id)}`, { status, adminNote })
}
export async function loadProfile (role, email) {
  if (!USERS_USE_MOCK) return http.get('/users/me')
  return demoStore.users.find(u => u.email.toLowerCase() === email?.toLowerCase()) || demoStore.users.find(u => u.role === role) || demoStore.users[0]
}
export async function saveProfile (changes, role, email) {
  if (!USERS_USE_MOCK) {
    const saved = await http.put('/users/me', { name: changes.name, email: changes.email, phone: changes.phone || '', address: changes.address || '' })
    const index = demoStore.users.findIndex(user => user.id === saved.id)
    if (index < 0) demoStore.users.unshift(saved)
    else demoStore.users.splice(index, 1, saved)
    return saved
  }
  const user = demoStore.users.find(u => u.email.toLowerCase() === email?.toLowerCase()) || demoStore.users.find(u => u.role === role) || demoStore.users[0]
  Object.assign(user, changes)
  record('แก้ไขข้อมูลส่วนตัว', user.name, 'อัปเดตโปรไฟล์')
  persist()
}

/** Sign-up page: creates a Farmer or Public account that can sign in at once. */
export async function registerAccount (data) {
  if (USE_MOCK && USERS_USE_MOCK) return registerLocalAccount(data)
  await http.post('/auth/register', data, { skipAuth: true })
}

export async function changePassword (currentPassword, newPassword) {
  await http.put('/users/me/password', { currentPassword, newPassword })
}

function registerLocalAccount ({ name, email, password, role }) {
  const normalizedEmail = email.trim().toLowerCase()
  if (demoStore.users.some(user => user.email.toLowerCase() === normalizedEmail)) {
    throw new Error('อีเมลนี้มีบัญชีผู้ใช้แล้ว')
  }
  if (!['Public', 'Farmer'].includes(role)) throw new Error('เลือกบทบาทที่เปิดให้สมัครด้วยตนเอง')

  const user = {
    id: `U-${String(Date.now()).slice(-6)}`,
    name: name.trim(),
    email: normalizedEmail,
    password,
    phone: '',
    address: '',
    role,
    status: 'active'
  }
  demoStore.users.unshift(user)
  record('สมัครบัญชี', user.name, `บทบาท${ROLE_OPTIONS.find(option => option.value === role)?.label}`)
  persist()
  return user
}

export function findLocalAccount (email) {
  const normalizedEmail = email.trim().toLowerCase()
  return demoStore.users.find(user => user.email.toLowerCase() === normalizedEmail && user.password && user.status === 'active') || null
}
