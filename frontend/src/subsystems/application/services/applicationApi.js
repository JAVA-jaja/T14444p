/* API service for ระบบยื่นคำขอรับรองและขึ้นทะเบียน.
   Supports both in-browser Mock mode (VITE_USE_MOCK !== 'false') and Spring Boot REST API (/api/applications). */
import { ApiError, USE_MOCK, http } from '@/shared/services/http'
import { sessionState } from '@/shared/auth/session'
import { INITIAL_APPLICATIONS } from '../mocks/applications'

const API_ORIGIN = String(import.meta.env.VITE_API_URL || 'http://localhost:8080').replace(/\/$/, '')
const API_BASE = import.meta.env.VITE_API_BASE_URL || `${API_ORIGIN}/api`

export function resolveApplicationFileUrl (fileUrl) {
  if (!fileUrl || fileUrl.startsWith('#') || fileUrl.startsWith('http') || fileUrl.startsWith('blob:')) return fileUrl
  if (import.meta.env.VITE_API_BASE_URL) return fileUrl
  return fileUrl.startsWith('/') ? `${API_ORIGIN}${fileUrl}` : fileUrl
}

const APP_STORAGE_KEY = 'plant-rights-mock-applications-v1'
const clone = v => JSON.parse(JSON.stringify(v))

function readMockRows () {
  try {
    const raw = localStorage.getItem(APP_STORAGE_KEY)
    if (raw) {
      const parsed = JSON.parse(raw)
      if (Array.isArray(parsed)) return parsed
    }
  } catch { /* ignore storage errors */ }
  return clone(INITIAL_APPLICATIONS)
}

function writeMockRows (rows) {
  try { localStorage.setItem(APP_STORAGE_KEY, JSON.stringify(rows)) } catch { /* ignore storage errors */ }
}

function nextMaxId (rows, selector, fallback) {
  const vals = rows.flatMap(selector).map(n => Number(n) || 0)
  return Math.max(fallback, ...vals) + 1
}

const delay = (ms = 120) => new Promise(r => setTimeout(r, ms))

function findMock (rows, id) {
  const row = rows.find(a => a.Application_Id === Number(id))
  if (!row) throw new ApiError('ไม่พบคำขอที่ระบุ', 404, null)
  return row
}

export function resetMockApplications () {
  try { localStorage.removeItem(APP_STORAGE_KEY) } catch { /* ignore */ }
}

export function applyMockDocumentVerification (applicationId, documentId, payload) {
  const rows = readMockRows()
  const row = findMock(rows, applicationId)
  const doc = (row.Documents || []).find(d => d.Document_Id === Number(documentId))
  if (!doc) throw new ApiError('ไม่พบเอกสารที่ระบุ', 404, null)
  doc.VerifyStatus = payload.VerifyStatus
  doc.OfficerRemark = payload.OfficerRemark || ''
  doc.RejectionType_Id = payload.VerifyStatus === 'REJECTED' ? (payload.RejectionType_Id || null) : null
  row.UpdatedAt = new Date().toISOString()
  writeMockRows(rows)
  return clone(doc)
}

export function applyMockStatusTransition (applicationId, nextStatus, remark, { changedByUserId = 2001, setApprovedAt = false } = {}) {
  const rows = readMockRows()
  const row = findMock(rows, applicationId)
  const now = new Date().toISOString()
  const prevStatus = row.CurrentStatus
  row.CurrentStatus = nextStatus
  row.UpdatedAt = now
  if (setApprovedAt) row.ApprovedAt = now
  if (!Array.isArray(row.StatusLogs)) row.StatusLogs = []
  row.StatusLogs.push({
    Log_Id: nextMaxId(rows, a => (a.StatusLogs || []).map(l => l.Log_Id), 4019),
    FromStatus: prevStatus,
    ToStatus: nextStatus,
    ChangedByUser_Id: Number(changedByUserId),
    Remark: remark || '',
    Timestamp: now
  })
  writeMockRows(rows)
  return clone(row)
}

export async function listApplications ({ q = '', type = '', status = '' } = {}) {
  if (!USE_MOCK) {
    const params = new URLSearchParams()
    if (q) params.set('q', q)
    if (type) params.set('type', type)
    if (status) params.set('status', status)
    const qs = params.toString()
    return http.get(`/applications${qs ? `?${qs}` : ''}`)
  }

  await delay()
  const mockRows = readMockRows()
  const keyword = q.trim().toLowerCase()
  return clone(
    mockRows
      .filter(a => {
        if (type && a.ApplicationType !== type) return false
        if (status && a.CurrentStatus !== status) return false
        if (!keyword) return true
        const hay = [
          a.ApplicationNo,
          a.ApplicationType,
          a.Applicant?.FullName,
          a.PlantVarietyDetail?.VarietyNameTH,
          a.PlantVarietyDetail?.VarietyNameEN,
          a.PlantVarietyDetail?.CropType
        ].filter(Boolean).join(' ').toLowerCase()
        return hay.includes(keyword)
      })
      .sort((a, b) => new Date(b.UpdatedAt || b.CreatedAt) - new Date(a.UpdatedAt || a.CreatedAt))
  )
}

export async function getApplication (id) {
  if (!USE_MOCK) return http.get(`/applications/${id}`)
  await delay()
  return clone(findMock(readMockRows(), id))
}

export async function createApplication (payload) {
  if (!USE_MOCK) return http.post('/applications', payload)

  await delay(180)
  const mockRows = readMockRows()
  const now = new Date().toISOString()
  const id = nextMaxId(mockRows, a => [a.Application_Id], 1004)
  let nextDocId = nextMaxId(mockRows, a => (a.Documents || []).map(d => d.Document_Id), 3009)
  let nextLogId = nextMaxId(mockRows, a => (a.StatusLogs || []).map(l => l.Log_Id), 4019)
  const nextDetailId = nextMaxId(mockRows, a => [a.PlantVarietyDetail?.Detail_Id], 2004)
  const seq = String(id - 1000).padStart(4, '0')
  const submitNow = Boolean(payload.submitNow)
  const initialStatus = submitNow ? 'SUBMITTED' : 'DRAFT'

  const created = {
    Application_Id: id,
    ApplicationNo: `PVP-2569-${seq}`,
    Applicant_Id: 101,
    Applicant: {
      Applicant_Id: 101,
      FullName: payload.Applicant?.FullName || '',
      Citizen_Id: payload.Applicant?.Citizen_Id || '',
      Phone: payload.Applicant?.Phone || '',
      Address: payload.Applicant?.Address || ''
    },
    ApplicationType: payload.ApplicationType,
    CurrentStatus: initialStatus,
    CancelReason: '',
    CreatedAt: now,
    SubmittedAt: submitNow ? now : null,
    CancelledAt: null,
    ApprovedAt: null,
    UpdatedAt: now,
    PlantVarietyDetail: {
      Detail_Id: nextDetailId,
      ...payload.PlantVarietyDetail
    },
    Documents: (payload.Documents || []).map(d => ({
      Document_Id: d.Document_Id || nextDocId++,
      FileName: d.FileName,
      FileUrl: d.FileUrl,
      FileType: d.FileType,
      VerifyStatus: d.VerifyStatus || 'PENDING',
      OfficerRemark: d.OfficerRemark || '',
      UploadedAt: d.UploadedAt || now
    })),
    StatusLogs: [
      {
        Log_Id: nextLogId++,
        FromStatus: null,
        ToStatus: 'DRAFT',
        ChangedByUser_Id: 101,
        Remark: 'สร้างแบบร่างคำขอ',
        Timestamp: now
      },
      ...(submitNow
        ? [{
            Log_Id: nextLogId++,
            FromStatus: 'DRAFT',
            ToStatus: 'SUBMITTED',
            ChangedByUser_Id: 101,
            Remark: 'ผู้ยื่นคำขอส่งคำขอเข้าสู่ระบบ',
            Timestamp: now
          }]
        : [])
    ]
  }
  mockRows.unshift(created)
  writeMockRows(mockRows)
  return clone(created)
}

export async function updateApplication (id, payload) {
  if (!USE_MOCK) return http.put(`/applications/${id}`, payload)

  await delay(180)
  const mockRows = readMockRows()
  const row = findMock(mockRows, id)
  if (!['DRAFT', 'NEED_REVISION'].includes(row.CurrentStatus)) {
    throw new ApiError('สามารถแก้ไขได้เฉพาะคำขอสถานะแบบร่าง หรือส่งกลับแก้ไขเท่านั้น', 400, null)
  }

  let nextDocId = nextMaxId(mockRows, a => (a.Documents || []).map(d => d.Document_Id), 3009)
  const nextLogId = nextMaxId(mockRows, a => (a.StatusLogs || []).map(l => l.Log_Id), 4019)
  const now = new Date().toISOString()
  const prevStatus = row.CurrentStatus
  const submitNow = Boolean(payload.submitNow)
  const nextStatus = submitNow
    ? (prevStatus === 'NEED_REVISION' ? 'RESUBMITTED' : 'SUBMITTED')
    : prevStatus

  row.ApplicationType = payload.ApplicationType
  row.Applicant = { ...row.Applicant, ...payload.Applicant }
  row.PlantVarietyDetail = { ...row.PlantVarietyDetail, ...payload.PlantVarietyDetail }
  row.Documents = (payload.Documents || []).map(d => ({
    Document_Id: d.Document_Id || nextDocId++,
    FileName: d.FileName,
    FileUrl: d.FileUrl,
    FileType: d.FileType,
    VerifyStatus: d.VerifyStatus || 'PENDING',
    OfficerRemark: d.OfficerRemark || '',
    UploadedAt: d.UploadedAt || now
  }))
  row.CurrentStatus = nextStatus
  row.UpdatedAt = now
  if (submitNow && !row.SubmittedAt) row.SubmittedAt = now

  row.StatusLogs.push({
    Log_Id: nextLogId,
    FromStatus: prevStatus,
    ToStatus: nextStatus,
    ChangedByUser_Id: 101,
    Remark: submitNow
      ? (prevStatus === 'NEED_REVISION' ? 'ผู้ยื่นคำขอแก้ไขและส่งคำขอซ้ำ (RESUBMITTED)' : 'ผู้ยื่นคำขอส่งคำขอเข้าสู่ระบบ')
      : 'บันทึกการแก้ไขข้อมูลคำขอ',
    Timestamp: now
  })

  writeMockRows(mockRows)
  return clone(row)
}

export async function cancelApplication (id, reason) {
  if (!USE_MOCK) return http.post(`/applications/${id}/cancel`, { reason })

  await delay(160)
  const mockRows = readMockRows()
  const row = findMock(mockRows, id)
  if (['APPROVED', 'REJECTED', 'CANCELLED'].includes(row.CurrentStatus)) {
    throw new ApiError('ไม่สามารถยกเลิกคำขอที่ดำเนินการเสร็จสิ้นแล้วได้', 400, null)
  }

  const nextLogId = nextMaxId(mockRows, a => (a.StatusLogs || []).map(l => l.Log_Id), 4019)
  const now = new Date().toISOString()
  const prevStatus = row.CurrentStatus
  row.CurrentStatus = 'CANCELLED'
  row.CancelReason = reason
  row.CancelledAt = now
  row.UpdatedAt = now
  row.StatusLogs.push({
    Log_Id: nextLogId,
    FromStatus: prevStatus,
    ToStatus: 'CANCELLED',
    ChangedByUser_Id: 101,
    Remark: `ยกเลิกคำขอ: ${reason}`,
    Timestamp: now
  })
  writeMockRows(mockRows)
  return clone(row)
}

export async function uploadApplicationFile (file) {
  if (USE_MOCK) {
    await delay(200)
    return {
      fileName: file.name,
      fileUrl: URL.createObjectURL(file),
      size: file.size,
      uploadedAt: new Date().toISOString()
    }
  }

  const formData = new FormData()
  formData.append('file', file)
  const token = sessionState.token
  const res = await fetch(`${API_BASE}/applications/files`, {
    method: 'POST',
    headers: token ? { Authorization: `Bearer ${token}` } : {},
    body: formData
  })
  const text = await res.text()
  let data = null
  try { data = text ? JSON.parse(text) : null } catch { data = null }
  if (!res.ok) throw new ApiError(data?.message || `อัปโหลดไฟล์ไม่สำเร็จ (HTTP ${res.status})`, res.status, data)
  return data
}
