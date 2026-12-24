/* ข้อมูลจำลองสำหรับระบบที่ 4 (ทำงานร่วมกับ applicationApi ของระบบที่ 3) */
import { nowISO } from '@/shared/utils/format'
import { ApiError } from '@/shared/services/http'
import { sessionState } from '@/shared/auth/session'
import {
  applyMockDocumentVerification,
  applyMockStatusTransition,
  getApplication,
  listApplications
} from '@/subsystems/application/services/applicationApi'
import { isInspectableStatus } from '../constants/inspectionMeta'

const INSP_STORAGE_KEY = 'plant-rights-mock-inspections-v1'
const wait = ms => new Promise(r => setTimeout(r, ms))

function readInspectionStore () {
  try {
    const raw = localStorage.getItem(INSP_STORAGE_KEY)
    if (raw) return JSON.parse(raw)
  } catch { /* ignore */ }
  return {}
}

function writeInspectionStore (store) {
  try { localStorage.setItem(INSP_STORAGE_KEY, JSON.stringify(store)) } catch { /* ignore */ }
}

export async function listInspectionQueue () {
  const apps = await listApplications()
  const store = readInspectionStore()
  return apps
    .filter(a => a.CurrentStatus !== 'DRAFT' && a.CurrentStatus !== 'CANCELLED')
    .map(a => {
      const rec = store[a.Application_Id] || {}
      return {
        ...a,
        TaskAssignment: rec.Assignment || null,
        InspectionRecord: rec.InspectionRecord || null,
        ApprovalDecision: rec.ApprovalDecision || null
      }
    })
}

export async function getInspectionDetail (id) {
  const app = await getApplication(id)
  const store = readInspectionStore()
  const rec = store[app.Application_Id] || {}
  return {
    application: app,
    assignment: rec.Assignment || null,
    inspectionRecord: rec.InspectionRecord || null,
    approvalDecision: rec.ApprovalDecision || null
  }
}

export async function assignTask (applicationId, payload) {
  await wait(160)
  const store = readInspectionStore()
  const numId = Number(applicationId)
  const existing = store[numId] || {}
  const now = nowISO()
  const assignment = {
    Assignment_Id: existing.Assignment?.Assignment_Id || Math.floor(Date.now() / 1000),
    Application_Id: numId,
    AssignedOfficer_Id: Number(payload.AssignedOfficer_Id),
    AssignedOfficerName: payload.AssignedOfficerName || '',
    AssignedByAdmin_Id: Number(sessionState.user?.id || 9001),
    PriorityLevel: payload.PriorityLevel || 'NORMAL',
    AssignmentStatus: 'ASSIGNED',
    AssignedAt: now,
    AcceptedAt: null
  }
  store[numId] = { ...existing, Assignment: assignment }
  writeInspectionStore(store)
  return assignment
}

export async function startReview (applicationId) {
  await wait(150)
  const numId = Number(applicationId)
  const app = await getApplication(numId)
  if (app.CurrentStatus === 'SUBMITTED' || app.CurrentStatus === 'RESUBMITTED') {
    applyMockStatusTransition(
      numId,
      'UNDER_REVIEW',
      'เจ้าหน้าที่รับเรื่องเข้าสู่การตรวจสอบเอกสาร',
      { changedByUserId: Number(sessionState.user?.id || 2001) }
    )
  } else if (app.CurrentStatus !== 'UNDER_REVIEW') {
    throw new ApiError('ไม่สามารถรับเรื่องคำขอในสถานะปัจจุบันได้', 400, null)
  }
  const store = readInspectionStore()
  const rec = store[numId] || {}
  if (rec.Assignment && rec.Assignment.AssignmentStatus === 'ASSIGNED') {
    rec.Assignment.AssignmentStatus = 'ACCEPTED'
    rec.Assignment.AcceptedAt = nowISO()
    store[numId] = rec
    writeInspectionStore(store)
  }
  return getInspectionDetail(numId)
}

export async function verifyDocument (applicationId, documentId, payload) {
  await wait(120)
  return applyMockDocumentVerification(applicationId, documentId, payload)
}

export async function submitInspectionDecision (applicationId, payload) {
  await wait(200)
  const numId = Number(applicationId)
  const app = await getApplication(numId)
  if (!isInspectableStatus(app.CurrentStatus)) {
    throw new ApiError('ไม่สามารถบันทึกผลการพิจารณาคำขอที่ปิดรายการแล้วได้', 400, null)
  }
  const now = nowISO()
  const nextStatus = payload.action
  if (!['NEED_REVISION', 'PENDING_APPROVAL', 'APPROVED', 'REJECTED'].includes(nextStatus)) {
    throw new ApiError('สถานะการพิจารณาไม่ถูกต้อง', 400, null)
  }
  const officerId = Number(sessionState.user?.id || 2001)
  const remark = payload.remark || ''

  applyMockStatusTransition(
    numId,
    nextStatus,
    remark,
    { changedByUserId: officerId, setApprovedAt: nextStatus === 'APPROVED' }
  )

  const store = readInspectionStore()
  const existing = store[numId] || {}

  const inspectionRecord = {
    Inspection_Id: existing.InspectionRecord?.Inspection_Id || Math.floor(Date.now() / 1000),
    Application_Id: numId,
    Officer_Id: officerId,
    IsDocumentComplete: Boolean(payload.isDocumentComplete),
    IsQualificationPassed: Boolean(payload.isQualificationPassed),
    InspectionResult: nextStatus === 'NEED_REVISION' ? 'NEED_REVISION' : (nextStatus === 'REJECTED' ? 'FAILED' : 'PASSED'),
    AdditionalDocRequest: payload.additionalDocRequest || '',
    OfficerComment: remark,
    InspectedAt: now
  }

  let approvalDecision = existing.ApprovalDecision || null
  if (nextStatus === 'APPROVED' || nextStatus === 'REJECTED') {
    approvalDecision = {
      Approval_Id: existing.ApprovalDecision?.Approval_Id || Math.floor(Date.now() / 1000) + 1,
      Application_Id: numId,
      Officer_Id: officerId,
      Decision: nextStatus,
      DecisionReason: remark,
      DecidedAt: now
    }
  }

  const assignment = existing.Assignment
    ? { ...existing.Assignment, AssignmentStatus: nextStatus === 'PENDING_APPROVAL' ? 'ACCEPTED' : 'COMPLETED' }
    : null

  store[numId] = { Assignment: assignment, InspectionRecord: inspectionRecord, ApprovalDecision: approvalDecision }
  writeInspectionStore(store)
  return getInspectionDetail(numId)
}

export function resetMockInspections () {
  try { localStorage.removeItem(INSP_STORAGE_KEY) } catch { /* ignore */ }
}
