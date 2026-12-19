import { USE_MOCK } from '@/shared/services/http'
import { sessionState } from '@/shared/auth/session'

const BASE = import.meta.env.VITE_API_BASE_URL ||
  `${String(import.meta.env.VITE_API_URL || 'http://localhost:8080').replace(/\/$/, '')}/api`

async function apiFetch (method, path, body) {
  const headers = {
    Accept: 'application/json',
    'X-User-Role': sessionState.role || 'Public',
    'X-User-Id': sessionState.auth?.username || (sessionState.role === 'Admin' ? 'admin_1' : 'farmer_1'),
    ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}),
    ...(sessionState.auth?.token ? { Authorization: `Bearer ${sessionState.auth.token}` } : {})
  }
  const res = await fetch(BASE + path, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined
  })
  const text = await res.text()
  let data = null
  try { data = text ? JSON.parse(text) : null } catch { data = null }
  if (!res.ok) {
    throw new Error(data?.message || `HTTP ${res.status}`)
  }
  return data
}

const MOCK_PREFERENCES = [
  { type: 'CERT_EXPIRY', critical: true, webEnabled: true, emailEnabled: true },
  { type: 'LAW_CHANGE', critical: true, webEnabled: true, emailEnabled: true },
  { type: 'STATUS_REJECTED', critical: true, webEnabled: true, emailEnabled: true },
  { type: 'STATUS_APPROVED', critical: false, webEnabled: true, emailEnabled: true },
  { type: 'APPOINTMENT_REMINDER', critical: false, webEnabled: true, emailEnabled: false },
  { type: 'SYSTEM_ANNOUNCEMENT', critical: false, webEnabled: true, emailEnabled: false }
]

const MOCK_LOGS = [
  {
    id: 'demo-log-1',
    notificationId: 'demo-n-1',
    recipientId: 'farmer_1',
    recipientEmail: 'farmer1@example.com',
    subject: 'แจ้งเตือนใบรับรองใกล้หมดอายุ (PVP-2569-001)',
    channel: 'EMAIL',
    status: 'SENT',
    attempts: 1,
    lastError: null,
    createdAt: new Date(Date.now() - 3600_000).toISOString()
  },
  {
    id: 'demo-log-2',
    notificationId: 'demo-n-2',
    recipientId: 'farmer_2',
    recipientEmail: 'farmer2@example.com',
    subject: 'แจ้งผลการพิจารณาคำขอไม่ผ่าน (PVP-2569-002)',
    channel: 'EMAIL',
    status: 'FAILED',
    attempts: 3,
    lastError: 'SMTP connection timeout',
    createdAt: new Date(Date.now() - 7200_000).toISOString()
  }
]

const MOCK_TEMPLATES = [
  {
    type: 'CERT_EXPIRY',
    subject: 'แจ้งเตือนใบรับรองเลขที่ {{certNo}} ใกล้หมดอายุ',
    bodyHtml: '<p>เรียน {{farmerName}}</p><p>ใบรับรองพันธุ์พืชเลขที่ <strong>{{certNo}}</strong> ของท่านจะหมดอายุในวันที่ <strong>{{expiryDate}}</strong> (เหลือเวลาอีก {{daysLeft}} วัน)</p>',
    variables: ['certNo', 'farmerName', 'expiryDate', 'daysLeft'],
    version: 1,
    updatedBy: 'system',
    updatedAt: new Date().toISOString()
  },
  {
    type: 'STATUS_CHANGE',
    subject: 'แจ้งเตือนการเปลี่ยนแปลงสถานะคำขอ ({{certNo}})',
    bodyHtml: '<p>เรียน {{farmerName}}</p><p>คำขอเลขที่ <strong>{{certNo}}</strong> ของท่านมีการเปลี่ยนแปลงสถานะในระบบแล้ว</p>',
    variables: ['certNo', 'farmerName'],
    version: 1,
    updatedBy: 'system',
    updatedAt: new Date().toISOString()
  },
  {
    type: 'LAW_CHANGE',
    subject: 'แจ้งเตือนการเปลี่ยนแปลงกฎหมายที่เกี่ยวข้องกับสิทธิพันธุ์พืช',
    bodyHtml: '<p>เรียน {{farmerName}}</p><p>มีประกาศเปลี่ยนแปลงกฎหมายหรือระเบียบที่เกี่ยวข้องกับใบรับรองเลขที่ <strong>{{certNo}}</strong></p>',
    variables: ['farmerName', 'certNo'],
    version: 1,
    updatedBy: 'system',
    updatedAt: new Date().toISOString()
  }
]

export async function getPreferences () {
  try {
    const data = await apiFetch('GET', '/notifications/preferences')
    return { data, isDemo: false }
  } catch (e) {
    if (USE_MOCK) return { data: MOCK_PREFERENCES.map(p => ({ ...p })), isDemo: true }
    throw e
  }
}

export async function updatePreference (payload) {
  return apiFetch('PUT', '/notifications/preferences', payload)
}

export async function sendTestEmail (to) {
  return apiFetch('POST', '/notifications/email/test', { to })
}

export async function getDeliveryLogs (params = {}) {
  const qs = new URLSearchParams()
  if (params.status) qs.set('status', params.status)
  if (params.from) qs.set('from', params.from)
  if (params.to) qs.set('to', params.to)
  const query = qs.toString() ? `?${qs.toString()}` : ''
  try {
    const data = await apiFetch('GET', `/notifications/delivery-logs${query}`)
    return { data, isDemo: false }
  } catch (e) {
    if (USE_MOCK) return { data: MOCK_LOGS, isDemo: true }
    throw e
  }
}

export async function resendDeliveryLog (id) {
  return apiFetch('POST', `/notifications/delivery-logs/${id}/resend`, {})
}

export async function getTemplates () {
  try {
    const data = await apiFetch('GET', '/notifications/templates')
    return { data, isDemo: false }
  } catch (e) {
    if (USE_MOCK) return { data: MOCK_TEMPLATES, isDemo: true }
    throw e
  }
}

export async function getTemplateVersions (type) {
  try {
    return await apiFetch('GET', `/notifications/templates/${type}/versions`)
  } catch {
    return []
  }
}

export async function updateTemplate (type, payload) {
  return apiFetch('PUT', `/notifications/templates/${type}`, payload)
}

export async function previewTemplate (type, payload) {
  return apiFetch('POST', `/notifications/templates/${type}/preview`, payload)
}
