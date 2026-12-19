import { http, USE_MOCK, ApiError } from '@/shared/services/http'
import { sessionState, currentUserName, signOut } from '@/shared/auth/session'
import {
  DEMO_FARMER_ID,
  initialCertificates,
  initialRenewals,
  initialAuditLogs
} from '../mocks/certificates'

const clone = v => JSON.parse(JSON.stringify(v))
const wait = ms => new Promise(resolve => setTimeout(resolve, ms))

const API_BASE = import.meta.env.VITE_API_BASE_URL ||
  `${String(import.meta.env.VITE_API_URL || 'http://localhost:8080').replace(/\/$/, '')}/api`

const MAX_ATTACHMENT_BYTES = 10 * 1024 * 1024
const ALLOWED_EXTS = ['.pdf', '.jpg', '.jpeg', '.png']
const ALLOWED_MIMES = ['application/pdf', 'image/jpeg', 'image/png']
export const INVALID_ATTACHMENT_MSG =
  'ไฟล์เอกสารแนบไม่ถูกต้อง กรุณาอัปโหลดไฟล์ PDF หรือ JPG/PNG ขนาดไม่เกิน 10MB'

// สถานะจำลองในหน่วยความจำ (ใช้เมื่อ VITE_USE_MOCK=true)
const mockCerts = clone(initialCertificates)
const mockRenewals = clone(initialRenewals)
const mockAuditLogs = clone(initialAuditLogs)
const mockFiles = {
  'file-ev-130': { name: 'บันทึกการตรวจแปลง_จ.จันทบุรี.pdf', content: 'หลักฐานตัวอย่างสำหรับการสาธิต' },
  'file-att-001': { name: 'แบบคำขอต่ออายุ_2569.pdf', content: 'เอกสารแนบตัวอย่างสำหรับการสาธิต' }
}
let mockCertCounter = 141

export const CERT_STATUS_META = {
  ACTIVE: { label: 'ใช้งานได้ปกติ', badgeClass: 'b-sage', tone: 'ok', icon: 'check-circle' },
  EXPIRING_SOON: { label: 'ใกล้หมดอายุ', badgeClass: 'b-warn', tone: 'warn', icon: 'clock' },
  EXPIRED: { label: 'หมดอายุ', badgeClass: 'b-err', tone: 'err', icon: 'x-circle' },
  NOT_YET_VALID: { label: 'ยังไม่ถึงวันเริ่มรับรอง', badgeClass: 'b-warn', tone: 'warn', icon: 'clock' },
  SUSPENDED: { label: 'ถูกระงับชั่วคราว', badgeClass: 'b-err', tone: 'err', icon: 'alert-circle' },
  REVOCATION_PENDING: { label: 'รอพิจารณาเพิกถอน', badgeClass: 'b-err', tone: 'err', icon: 'alert-circle' },
  REVOKED: { label: 'ถูกเพิกถอน', badgeClass: 'b-err', tone: 'err', icon: 'x-circle' }
}

export function getCertStatusMeta (status) {
  return CERT_STATUS_META[status] || { label: status || 'ไม่ระบุ', badgeClass: 'b-neu', tone: 'neu', icon: 'info' }
}

export function validateAttachmentFile (file) {
  if (!file) return INVALID_ATTACHMENT_MSG
  const name = (file.name || '').toLowerCase()
  const validExt = ALLOWED_EXTS.some(ext => name.endsWith(ext))
  const validMime = ALLOWED_MIMES.includes(file.type)
  if ((!validExt && !validMime) || file.size > MAX_ATTACHMENT_BYTES) {
    return INVALID_ATTACHMENT_MSG
  }
  return null
}

function todayLocalISO () {
  const d = new Date()
  d.setHours(0, 0, 0, 0)
  return d
}

function parseDate (str) {
  if (!str) return null
  const [y, m, d] = String(str).split('-').map(Number)
  if (!y || !m || !d) return new Date(str)
  return new Date(y, m - 1, d)
}

function addDaysISO (dateStr, days) {
  const d = parseDate(dateStr) || todayLocalISO()
  d.setDate(d.getDate() + days)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

export function computeCertStatus (cert) {
  if (!cert) return 'ACTIVE'
  if (cert.status === 'REVOKED') return 'REVOKED'
  if (cert.status === 'REVOCATION_PENDING') return 'REVOCATION_PENDING'
  if (cert.status === 'SUSPENDED') return 'SUSPENDED'

  const today = todayLocalISO()
  const expiry = parseDate(cert.expiryDate)
  const validFrom = parseDate(cert.validFrom)

  if (expiry && today > expiry) return 'EXPIRED'
  if (validFrom && today < validFrom) return 'NOT_YET_VALID'
  if (expiry) {
    const diffDays = Math.round((expiry.getTime() - today.getTime()) / (1000 * 60 * 60 * 24))
    if (diffDays <= 30) return 'EXPIRING_SOON'
  }
  return 'ACTIVE'
}

function enrichMockCert (cert) {
  const computed = computeCertStatus(cert)
  const hasPendingRenewal = mockRenewals.some(
    r => r.previousCertificateId === cert.id && r.status === 'PENDING_REVIEW'
  )
  const child = mockCerts.find(c => c.previousCertificateId === cert.id)
  const hasRenewedChild = Boolean(child)
  const eligible = computed === 'ACTIVE' || computed === 'EXPIRING_SOON' || computed === 'EXPIRED'
  return {
    ...clone(cert),
    storedStatus: cert.status,
    status: computed,
    statusLabel: getCertStatusMeta(computed).label,
    hasPendingRenewal,
    hasRenewedChild,
    renewedCertificateId: child?.id || null,
    canRenew: eligible && !hasPendingRenewal && !hasRenewedChild
  }
}

async function requestMultipart (method, path, formData) {
  const token = sessionState.auth.token
  let res
  try {
    res = await fetch(API_BASE + path, {
      method,
      headers: {
        Accept: 'application/json',
        ...(token ? { Authorization: `Bearer ${token}` } : {})
      },
      body: formData
    })
  } catch {
    throw new ApiError('ไม่สามารถเชื่อมต่อระบบได้ กรุณาลองใหม่อีกครั้ง', 0, null)
  }

  const text = await res.text()
  let data = null
  try { data = text ? JSON.parse(text) : null } catch { data = null }
  if (res.status === 401) signOut()
  if (!res.ok) throw new ApiError(data?.message || `HTTP ${res.status}`, res.status, data)
  return data
}

async function fetchBlobWithAuth (path, fallbackFilename) {
  const token = sessionState.auth.token
  let res
  try {
    res = await fetch(API_BASE + path, {
      method: 'GET',
      headers: {
        ...(token ? { Authorization: `Bearer ${token}` } : {})
      }
    })
  } catch {
    throw new ApiError('ไม่สามารถเชื่อมต่อระบบได้ กรุณาลองใหม่อีกครั้ง', 0, null)
  }

  if (res.status === 401) signOut()
  if (!res.ok) {
    let body = null
    try { body = await res.json() } catch { body = null }
    throw new ApiError(body?.message || `HTTP ${res.status}`, res.status, body)
  }

  const blob = await res.blob()
  const disposition = res.headers.get('content-disposition') || ''
  const starMatch = /filename\*=UTF-8''([^;]+)/i.exec(disposition)
  const plainMatch = /filename="?([^";]+)"?/i.exec(disposition)
  let filename = starMatch
    ? decodeURIComponent(starMatch[1])
    : (plainMatch ? plainMatch[1] : fallbackFilename)
  if (/^=\?UTF-8\?Q\?/i.test(filename)) {
    filename = filename.replace(/^=\?UTF-8\?Q\?|\?=$/gi, '').replace(/_/g, ' ')
  }

  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  document.body.appendChild(a)
  a.click()
  a.remove()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}

function triggerMockCertificateDownload (cert) {
  const statusMeta = getCertStatusMeta(cert.status)
  const verifyUrl = `${window.location.origin}/verify/${cert.certificateNumber}`
  const html = `<!doctype html><html lang="th"><head><meta charset="utf-8"><title>${cert.certificateNumber}</title>
  <style>body{font-family:Sarabun,Tahoma,sans-serif;padding:32px;color:#272C29}
  .box{max-width:720px;margin:0 auto;border:2px solid #0D3243;border-radius:12px;padding:24px}
  .hdr{background:#0D3243;color:#fff;padding:16px;border-radius:8px;text-align:center;margin-bottom:20px}
  table{width:100%;border-collapse:collapse}td{padding:10px;border-bottom:1px solid #E2E4DC}
  .lbl{font-weight:700;color:#545C57;width:36%}</style></head>
  <body><div class="box"><div class="hdr"><h2>ใบรับรองมาตรฐานพันธุ์พืช (ระบบเกษตรไทย)</h2>
  <p>เอกสารตัวอย่างโหมดสาธิต · ใช้ Backend จริงเพื่อสร้างไฟล์ PDF + QR Code</p></div>
  <table>
    <tr><td class="lbl">เลขที่ใบรับรอง</td><td>${cert.certificateNumber}</td></tr>
    <tr><td class="lbl">ชื่อผู้ได้รับรอง</td><td>${cert.farmerName}</td></tr>
    <tr><td class="lbl">พันธุ์พืช</td><td>${cert.varietyName}</td></tr>
    <tr><td class="lbl">พื้นที่เพาะปลูก</td><td>${cert.plantingArea}</td></tr>
    <tr><td class="lbl">วันที่ออกใบรับรอง</td><td>${cert.issueDate}</td></tr>
    <tr><td class="lbl">วันเริ่มรับรอง</td><td>${cert.validFrom}</td></tr>
    <tr><td class="lbl">วันหมดอายุ</td><td>${cert.expiryDate}</td></tr>
    <tr><td class="lbl">สถานะปัจจุบัน</td><td>${statusMeta.label}</td></tr>
    <tr><td class="lbl">ลิงก์ตรวจสอบ QR</td><td>${verifyUrl}</td></tr>
  </table></div></body></html>`
  const blob = new Blob([html], { type: 'text/html;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `${cert.certificateNumber}-preview.html`
  document.body.appendChild(a)
  a.click()
  a.remove()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}

export const certificateService = {
  /** S4: ตรวจสอบใบรับรองสาธารณะ (Public - ไม่ต้อง login) */
  async verifyPublic (certNumber) {
    const clean = String(certNumber || '').trim()
    if (!clean) {
      throw new ApiError('กรุณากรอกเลขที่ใบรับรอง', 400, { status: 400, message: 'กรุณากรอกเลขที่ใบรับรอง' })
    }
    if (USE_MOCK) {
      await wait(180)
      if (sessionState.simulate.searchError) {
        throw new ApiError('ไม่สามารถตรวจสอบใบรับรองได้ในขณะนี้ (จำลองข้อผิดพลาด)', 503, null)
      }
      const found = mockCerts.find(c => c.certificateNumber.toUpperCase() === clean.toUpperCase())
      if (!found) {
        throw new ApiError('ไม่พบข้อมูลใบรับรองนี้', 404, { status: 404, message: 'ไม่พบข้อมูลใบรับรองนี้' })
      }
      const computed = computeCertStatus(found)
      return {
        certificateNumber: found.certificateNumber,
        farmerName: found.farmerName,
        varietyName: found.varietyName,
        issueDate: found.issueDate,
        validFrom: found.validFrom,
        expiryDate: found.expiryDate,
        status: computed,
        statusLabel: getCertStatusMeta(computed).label
      }
    }

    const res = await fetch(`${API_BASE}/v1/certificates/verify/${encodeURIComponent(clean)}`, {
      headers: { Accept: 'application/json' }
    })
    const text = await res.text()
    let data = null
    try { data = text ? JSON.parse(text) : null } catch { data = null }
    if (!res.ok) throw new ApiError(data?.message || `HTTP ${res.status}`, res.status, data)
    return data
  },

  /** S5: รายการใบรับรองของฉัน (Farmer) */
  async getMyCertificates ({ statusGroup = 'ALL', page = 1, size = 10 } = {}) {
    if (USE_MOCK) {
      await wait(200)
      if (sessionState.simulate.searchError) {
        throw new ApiError('ไม่สามารถโหลดคลังใบรับรองได้ในขณะนี้ (จำลองข้อผิดพลาด)', 503, null)
      }
      const mine = mockCerts
        .filter(c => c.farmerId === DEMO_FARMER_ID)
        .map(enrichMockCert)
        .sort((a, b) => String(b.updatedAt).localeCompare(String(a.updatedAt)))

      const counts = {
        ALL: mine.length,
        ACTIVE: mine.filter(c => c.status === 'ACTIVE' || c.status === 'NOT_YET_VALID').length,
        EXPIRING_SOON: mine.filter(c => c.status === 'EXPIRING_SOON').length,
        INACTIVE: mine.filter(c => ['EXPIRED', 'SUSPENDED', 'REVOCATION_PENDING', 'REVOKED'].includes(c.status)).length
      }

      const filtered = mine.filter(c => {
        if (statusGroup === 'ACTIVE') return c.status === 'ACTIVE' || c.status === 'NOT_YET_VALID'
        if (statusGroup === 'EXPIRING_SOON') return c.status === 'EXPIRING_SOON'
        if (statusGroup === 'INACTIVE') return ['EXPIRED', 'SUSPENDED', 'REVOCATION_PENDING', 'REVOKED'].includes(c.status)
        return true
      })

      const start = (Math.max(1, page) - 1) * size
      return {
        items: filtered.slice(start, start + size),
        page,
        size,
        total: filtered.length,
        counts
      }
    }

    const qs = new URLSearchParams({ statusGroup, page: String(page), size: String(size) })
    return http.get(`/v1/certificates/my?${qs.toString()}`)
  },

  /** S5: ประวัติคำร้องต่ออายุของฉัน */
  async getMyRenewals () {
    if (USE_MOCK) {
      await wait(140)
      return clone(
        mockRenewals
          .filter(r => r.farmerId === DEMO_FARMER_ID)
          .sort((a, b) => String(b.submittedAt).localeCompare(String(a.submittedAt)))
      )
    }
    return http.get('/v1/certificates/my/renewals')
  },

  /** S5: สายใบรับรองเดิมถึงใบใหม่ */
  async getHistoryChain (certId) {
    if (USE_MOCK) {
      await wait(150)
      const target = mockCerts.find(c => c.id === certId)
      if (!target) throw new ApiError('ไม่พบข้อมูลใบรับรองนี้', 404, null)

      const chain = []
      const seen = new Set()
      let cur = target
      while (cur && !seen.has(cur.id)) {
        seen.add(cur.id)
        chain.unshift(cur)
        cur = cur.previousCertificateId ? mockCerts.find(c => c.id === cur.previousCertificateId) : null
      }
      cur = target
      while (cur) {
        const next = mockCerts.find(c => c.previousCertificateId === cur.id)
        if (!next || seen.has(next.id)) break
        seen.add(next.id)
        chain.push(next)
        cur = next
      }
      const chainIds = new Set(chain.map(c => c.id))
      const renewals = mockRenewals.filter(r => chainIds.has(r.previousCertificateId))
      return {
        certificates: chain.map(enrichMockCert),
        renewals: clone(renewals)
      }
    }
    return http.get(`/v1/certificates/${encodeURIComponent(certId)}/history`)
  },

  /** S5/S7: ดาวน์โหลด PDF (แนบ Bearer token แล้วบันทึกเป็น blob) */
  async downloadPdf (certId, certNumber) {
    if (USE_MOCK) {
      await wait(200)
      const found = mockCerts.find(c => c.id === certId)
      if (!found) throw new ApiError('ไม่พบข้อมูลใบรับรองนี้', 404, null)
      triggerMockCertificateDownload(enrichMockCert(found))
      return
    }
    await fetchBlobWithAuth(`/v1/certificates/${encodeURIComponent(certId)}/pdf`, `${certNumber || 'certificate'}.pdf`)
  },

  /** S6: ดึงข้อมูลตั้งต้นสำหรับแบบฟอร์มขอต่ออายุ */
  async getRenewalPrefill (certId) {
    if (USE_MOCK) {
      await wait(160)
      if (sessionState.simulate.searchError) {
        throw new ApiError('ไม่สามารถโหลดข้อมูลใบรับรองได้ (จำลองข้อผิดพลาด)', 503, null)
      }
      const found = mockCerts.find(c => c.id === certId && c.farmerId === DEMO_FARMER_ID)
      if (!found) throw new ApiError('ไม่พบข้อมูลใบรับรองนี้', 404, null)
      const enriched = enrichMockCert(found)
      if (enriched.hasPendingRenewal) {
        throw new ApiError('ใบรับรองนี้มีคำร้องต่ออายุที่รอพิจารณาแล้ว', 409, null)
      }
      if (!enriched.canRenew) {
        throw new ApiError('สถานะปัจจุบันไม่สามารถดำเนินการนี้ได้', 409, null)
      }
      return {
        previousCertificateId: enriched.id,
        certificateNumber: enriched.certificateNumber,
        farmerName: enriched.farmerName,
        varietyId: enriched.varietyId,
        varietyName: enriched.varietyName,
        plantingArea: enriched.plantingArea,
        expiryDate: enriched.expiryDate,
        status: enriched.status,
        statusLabel: enriched.statusLabel
      }
    }
    return http.get(`/v1/certificates/${encodeURIComponent(certId)}/renewal-prefill`)
  },

  /** S6: ส่งคำร้องขอต่ออายุ */
  async submitRenewal (certId, { plantingArea, notes, attachments }) {
    if (USE_MOCK) {
      await wait(240)
      if (sessionState.simulate.saveError) {
        throw new ApiError('ไม่สามารถส่งคำร้องขอต่ออายุได้ (จำลองข้อผิดพลาด)', 503, null)
      }
      const found = mockCerts.find(c => c.id === certId && c.farmerId === DEMO_FARMER_ID)
      if (!found) throw new ApiError('ไม่พบข้อมูลใบรับรองนี้', 404, null)
      const enriched = enrichMockCert(found)
      if (enriched.hasPendingRenewal) {
        throw new ApiError('ใบรับรองนี้มีคำร้องต่ออายุที่รอพิจารณาแล้ว', 409, null)
      }
      if (!enriched.canRenew) {
        throw new ApiError('สถานะปัจจุบันไม่สามารถดำเนินการนี้ได้', 409, null)
      }
      if (!String(plantingArea || '').trim()) {
        throw new ApiError('กรุณากรอกข้อมูลสำคัญให้ครบถ้วน', 400, null)
      }
      const attachmentFileIds = []
      const attachmentNames = []
      for (const f of attachments || []) {
        const err = validateAttachmentFile(f)
        if (err) throw new ApiError(err, 400, null)
        const fid = `file-att-${Date.now()}-${Math.random().toString(16).slice(2, 6)}`
        mockFiles[fid] = { name: f.name, content: `ไฟล์ตัวอย่าง: ${f.name}` }
        attachmentFileIds.push(fid)
        attachmentNames.push(f.name)
      }

      const created = {
        id: `ren-${Date.now()}`,
        previousCertificateId: found.id,
        previousCertificateNumber: found.certificateNumber,
        farmerId: found.farmerId,
        farmerName: found.farmerName,
        varietyId: found.varietyId,
        varietyName: found.varietyName,
        plantingArea: String(plantingArea).trim(),
        notes: String(notes || '').trim(),
        attachmentFileIds,
        attachmentNames,
        status: 'PENDING_REVIEW',
        submittedAt: new Date().toISOString(),
        reviewedBy: null,
        reviewedAt: null,
        reviewReason: null,
        newCertificateId: null
      }
      mockRenewals.unshift(created)
      return clone(created)
    }

    for (const f of attachments || []) {
      const err = validateAttachmentFile(f)
      if (err) throw new ApiError(err, 400, null)
    }
    const fd = new FormData()
    fd.append('plantingArea', String(plantingArea || '').trim())
    if (notes) fd.append('notes', String(notes).trim())
    for (const f of attachments || []) {
      fd.append('attachments', f)
    }
    return requestMultipart('POST', `/v1/certificates/${encodeURIComponent(certId)}/renew`, fd)
  },

  /** S7: แดชบอร์ดเจ้าหน้าที่ (KPI + รายการ) */
  async getAdminCertificates ({ search = '', status = '', page = 1, size = 10 } = {}) {
    if (USE_MOCK) {
      await wait(200)
      if (sessionState.simulate.searchError) {
        throw new ApiError('ไม่สามารถโหลดข้อมูลใบรับรองได้ (จำลองข้อผิดพลาด)', 503, null)
      }
      const all = mockCerts
        .map(enrichMockCert)
        .sort((a, b) => String(b.updatedAt).localeCompare(String(a.updatedAt)))

      const kpi = {
        total: all.length,
        expiringOrPending: all.filter(c => c.status === 'EXPIRING_SOON' || c.hasPendingRenewal).length,
        suspendedOrRevoked: all.filter(c => ['SUSPENDED', 'REVOCATION_PENDING', 'REVOKED'].includes(c.status)).length
      }

      const q = search.trim().toLowerCase()
      const filtered = all.filter(c => {
        const matchSearch = !q ||
          c.certificateNumber.toLowerCase().includes(q) ||
          c.farmerName.toLowerCase().includes(q) ||
          c.varietyName.toLowerCase().includes(q)
        const matchStatus = !status || c.status === status
        return matchSearch && matchStatus
      })

      const start = (Math.max(1, page) - 1) * size
      return {
        kpi,
        items: filtered.slice(start, start + size),
        page,
        size,
        total: filtered.length
      }
    }

    const qs = new URLSearchParams({ page: String(page), size: String(size) })
    if (search.trim()) qs.set('search', search.trim())
    if (status) qs.set('status', status)
    return http.get(`/v1/certificates/admin?${qs.toString()}`)
  },

  /** S7: คิวคำร้องขอต่ออายุ */
  async getAdminRenewals ({ status = '', page = 1, size = 10 } = {}) {
    if (USE_MOCK) {
      await wait(160)
      if (sessionState.simulate.searchError) {
        throw new ApiError('ไม่สามารถโหลดคิวคำร้องต่ออายุได้', 503, null)
      }
      const filtered = mockRenewals
        .filter(r => !status || r.status === status)
        .sort((a, b) => String(b.submittedAt).localeCompare(String(a.submittedAt)))
      const start = (Math.max(1, page) - 1) * size
      return {
        items: clone(filtered.slice(start, start + size)),
        page,
        size,
        total: filtered.length
      }
    }

    const qs = new URLSearchParams({ page: String(page), size: String(size) })
    if (status) qs.set('status', status)
    return http.get(`/v1/certificates/renewals?${qs.toString()}`)
  },

  /** S7: พิจารณาอนุมัติ / ปฏิเสธคำร้องต่ออายุ */
  async decideRenewal (renewalId, { decision, expiryDate, reason }) {
    if (USE_MOCK) {
      await wait(240)
      if (sessionState.simulate.saveError) {
        throw new ApiError('ไม่สามารถบันทึกผลการพิจารณาได้ (จำลองข้อผิดพลาด)', 503, null)
      }
      const req = mockRenewals.find(r => r.id === renewalId)
      if (!req) throw new ApiError('ไม่พบคำร้องขอต่ออายุนี้', 404, null)
      if (req.status !== 'PENDING_REVIEW') {
        throw new ApiError('สถานะปัจจุบันไม่สามารถดำเนินการนี้ได้', 409, null)
      }

      const now = new Date().toISOString()
      if (decision === 'REJECT') {
        if (!String(reason || '').trim()) {
          throw new ApiError('กรุณาระบุเหตุผลการไม่อนุมัติคำร้อง', 400, null)
        }
        req.status = 'REJECTED'
        req.reviewedBy = 'VERIFIER-001'
        req.reviewedAt = now
        req.reviewReason = String(reason).trim()
        return clone(req)
      }

      const orig = mockCerts.find(c => c.id === req.previousCertificateId)
      if (!orig) throw new ApiError('ไม่พบข้อมูลใบรับรองนี้', 404, null)
      if (['SUSPENDED', 'REVOCATION_PENDING', 'REVOKED'].includes(orig.status)) {
        throw new ApiError('สถานะปัจจุบันไม่สามารถดำเนินการนี้ได้', 409, null)
      }
      if (mockCerts.some(c => c.previousCertificateId === orig.id)) {
        throw new ApiError('สถานะปัจจุบันไม่สามารถดำเนินการนี้ได้', 409, null)
      }

      const today = todayLocalISO()
      const origExp = parseDate(orig.expiryDate)
      const validFrom = origExp && origExp >= today
        ? addDaysISO(orig.expiryDate, 1)
        : addDaysISO(new Date().toISOString().slice(0, 10), 0)

      if (!expiryDate || parseDate(expiryDate) < parseDate(validFrom)) {
        throw new ApiError('วันหมดอายุใหม่ต้องไม่น้อยกว่าวันเริ่มรับรองต่อเนื่อง', 400, null)
      }

      mockCertCounter += 1
      const beYear = new Date().getFullYear() + 543
      const newNumber = `CERT-${beYear}-${String(mockCertCounter).padStart(5, '0')}`
      const newId = `cert-${Date.now()}`

      const renewedCert = {
        id: newId,
        certificateNumber: newNumber,
        certificateType: orig.certificateType,
        applicationId: null,
        farmerId: orig.farmerId,
        farmerName: orig.farmerName,
        varietyId: orig.varietyId,
        varietyName: orig.varietyName,
        plantingArea: req.plantingArea,
        status: 'ACTIVE',
        issueDate: addDaysISO(new Date().toISOString().slice(0, 10), 0),
        validFrom,
        expiryDate,
        previousCertificateId: orig.id,
        revokeReason: null,
        evidenceFileId: null,
        updatedAt: now,
        version: 1
      }
      mockCerts.unshift(renewedCert)

      req.status = 'APPROVED'
      req.reviewedBy = 'VERIFIER-001'
      req.reviewedAt = now
      req.reviewReason = String(reason || '').trim() || 'อนุมัติต่ออายุใบรับรอง'
      req.newCertificateId = newId

      if (!mockAuditLogs[orig.id]) mockAuditLogs[orig.id] = []
      mockAuditLogs[orig.id].unshift({
        id: `log-${Date.now()}`,
        certificateId: orig.id,
        officerId: 'VERIFIER-001',
        officerName: currentUserName(),
        action: 'RENEW',
        reason: `อนุมัติต่ออายุออกใบใหม่เลขที่ ${newNumber}`,
        evidenceFileId: null,
        timestamp: now
      })

      mockAuditLogs[newId] = [
        {
          id: `log-${Date.now()}-new`,
          certificateId: newId,
          officerId: 'VERIFIER-001',
          officerName: currentUserName(),
          action: 'ISSUE',
          reason: `ออกใบรับรองต่อเนื่องจากเลขที่ ${orig.certificateNumber}`,
          evidenceFileId: null,
          timestamp: now
        }
      ]
      return clone(req)
    }

    return http.post(`/v1/certificates/renewals/${encodeURIComponent(renewalId)}/decision`, {
      decision,
      expiryDate: expiryDate || null,
      reason: reason || null
    })
  },

  /** S7: ระงับ / เสนอเพิกถอน / เพิกถอน */
  async applyStatusAction (certId, { action, reason, evidenceFile }) {
    if (USE_MOCK) {
      await wait(240)
      if (sessionState.simulate.saveError) {
        throw new ApiError('ไม่สามารถดำเนินการจัดการสถานะได้ (จำลองข้อผิดพลาด)', 503, null)
      }
      if (!String(reason || '').trim() || !evidenceFile) {
        throw new ApiError('กรุณาระบุเหตุผลและแนบหลักฐานประกอบให้ครบถ้วน', 400, null)
      }
      const err = validateAttachmentFile(evidenceFile)
      if (err) throw new ApiError(err, 400, null)

      const cert = mockCerts.find(c => c.id === certId)
      if (!cert) throw new ApiError('ไม่พบข้อมูลใบรับรองนี้', 404, null)

      const map = {
        SUSPEND: { allowed: ['ACTIVE'], next: 'SUSPENDED' },
        PROPOSE_REVOKE: { allowed: ['ACTIVE', 'SUSPENDED'], next: 'REVOCATION_PENDING' },
        REVOKE: { allowed: ['ACTIVE', 'SUSPENDED', 'REVOCATION_PENDING'], next: 'REVOKED' }
      }
      const rule = map[action]
      if (!rule || !rule.allowed.includes(cert.status)) {
        throw new ApiError('สถานะปัจจุบันไม่สามารถดำเนินการนี้ได้', 409, null)
      }

      const evId = `file-ev-${Date.now()}`
      mockFiles[evId] = { name: evidenceFile.name, content: `หลักฐานประกอบ: ${evidenceFile.name}` }

      const now = new Date().toISOString()
      cert.status = rule.next
      cert.revokeReason = String(reason).trim()
      cert.evidenceFileId = evId
      cert.updatedAt = now
      cert.version = (cert.version || 1) + 1

      if (!mockAuditLogs[cert.id]) mockAuditLogs[cert.id] = []
      mockAuditLogs[cert.id].unshift({
        id: `log-${Date.now()}`,
        certificateId: cert.id,
        officerId: 'VERIFIER-001',
        officerName: currentUserName(),
        action,
        reason: cert.revokeReason,
        evidenceFileId: evId,
        timestamp: now
      })

      return enrichMockCert(cert)
    }

    if (!String(reason || '').trim() || !evidenceFile) {
      throw new ApiError('กรุณาระบุเหตุผลและแนบหลักฐานประกอบให้ครบถ้วน', 400, null)
    }
    const err = validateAttachmentFile(evidenceFile)
    if (err) throw new ApiError(err, 400, null)

    const fd = new FormData()
    fd.append('action', action)
    fd.append('reason', String(reason).trim())
    fd.append('evidence', evidenceFile)
    return requestMultipart('POST', `/v1/certificates/${encodeURIComponent(certId)}/status-action`, fd)
  },

  /** S7: ประวัติการดำเนินการใบรับรอง */
  async getAuditLogs (certId) {
    if (USE_MOCK) {
      await wait(140)
      return clone(mockAuditLogs[certId] || [])
    }
    return http.get(`/v1/certificates/${encodeURIComponent(certId)}/audit-logs`)
  },

  /** ดาวน์โหลดไฟล์แนบหรือหลักฐาน */
  async downloadFile (fileId, fallbackName = 'document') {
    if (USE_MOCK) {
      await wait(120)
      const f = mockFiles[fileId] || { name: `${fallbackName}.txt`, content: 'ไฟล์ตัวอย่างสำหรับการสาธิต' }
      const blob = new Blob([f.content], { type: 'text/plain;charset=utf-8' })
      const url = URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url
      a.download = f.name
      document.body.appendChild(a)
      a.click()
      a.remove()
      setTimeout(() => URL.revokeObjectURL(url), 1000)
      return
    }
    await fetchBlobWithAuth(`/v1/files/${encodeURIComponent(fileId)}`, fallbackName)
  }
}
