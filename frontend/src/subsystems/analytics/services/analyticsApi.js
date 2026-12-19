import {
  DASHBOARD_DATA,
  PRIORITY_QUEUE_MOCK,
  SLA_DATA_MOCK,
  SEARCH_ANALYTICS_MOCK,
  TEMPLATE_SETTINGS_MOCK,
  FARMER_EXPORT_MOCK,
  FARMER_PLANT_LAWS_MOCK,
  FARMER_EVENTS_MOCK,
  MIN_SAMPLE_SIZE,
  COMMON_ISSUES_MOCK
} from '../mocks/analyticsMock.js'
import { readMockDb, writeMockDb } from '../mocks/mockDb.js'

const delay = (ms = 250) => new Promise(resolve => setTimeout(resolve, ms))

function nowThaiDateTime () {
  const d = new Date()
  const dd = String(d.getDate()).padStart(2, '0')
  const mm = String(d.getMonth() + 1).padStart(2, '0')
  const yyyy = d.getFullYear() + 543
  const hh = String(d.getHours()).padStart(2, '0')
  const min = String(d.getMinutes()).padStart(2, '0')
  return `${dd}/${mm}/${yyyy} ${hh}:${min}`
}

/**
 * GET /api/analytics/dashboard?period=...&area=...&certType=...&granularity=...
 */
export async function fetchDashboard (filters = {}) {
  await delay(180)
  if (filters.period === 'empty') return null
  const base = DASHBOARD_DATA[filters.period] || DASHBOARD_DATA['30d']
  const areaFactor = { all: 1, north: 0.28, northeast: 0.36, central: 0.22, south: 0.14 }[filters.area] ?? 1
  const certFactor = { all: 1, gap: 0.52, pvp: 0.30, organic: 0.18 }[filters.certType] ?? 1
  const factor = areaFactor * certFactor

  const scale = n => Math.max(0, Math.round(n * factor))

  // Build trend according to granularity while ensuring sum matches incoming/approved
  const granularity = filters.granularity || 'weekly'
  let weeklyRequests = base.weeklyRequests.map(w => ({
    label: w.label,
    incoming: factor === 1 ? w.incoming : scale(w.incoming),
    approved: factor === 1 ? w.approved : scale(w.approved)
  }))

  if (granularity === 'daily') {
    const baseDaily = [
      { label: 'จ.', ratio: 0.18 },
      { label: 'อ.', ratio: 0.21 },
      { label: 'พ.', ratio: 0.17 },
      { label: 'พฤ.', ratio: 0.24 },
      { label: 'ศ.', ratio: 0.20 }
    ]
    const totalIn = weeklyRequests.reduce((s, w) => s + w.incoming, 0)
    const totalApp = weeklyRequests.reduce((s, w) => s + w.approved, 0)
    weeklyRequests = baseDaily.map(d => ({
      label: d.label,
      incoming: Math.max(0, Math.round(totalIn * d.ratio)),
      approved: Math.max(0, Math.round(totalApp * d.ratio))
    }))
  } else if (granularity === 'monthly') {
    const totalIn = weeklyRequests.reduce((s, w) => s + w.incoming, 0)
    const totalApp = weeklyRequests.reduce((s, w) => s + w.approved, 0)
    weeklyRequests = [
      { label: 'ต.ค. 2569', incoming: Math.round(totalIn * 0.31), approved: Math.round(totalApp * 0.31) },
      { label: 'พ.ย. 2569', incoming: Math.round(totalIn * 0.34), approved: Math.round(totalApp * 0.34) },
      { label: 'ธ.ค. 2569', incoming: totalIn - Math.round(totalIn * 0.31) - Math.round(totalIn * 0.34), approved: totalApp - Math.round(totalApp * 0.31) - Math.round(totalApp * 0.34) }
    ]
  } else if (granularity === 'yearly') {
    const totalIn = weeklyRequests.reduce((s, w) => s + w.incoming, 0)
    const totalApp = weeklyRequests.reduce((s, w) => s + w.approved, 0)
    weeklyRequests = [
      { label: 'พ.ศ. 2567', incoming: Math.round(totalIn * 0.8), approved: Math.round(totalApp * 0.78) },
      { label: 'พ.ศ. 2568', incoming: Math.round(totalIn * 0.9), approved: Math.round(totalApp * 0.89) },
      { label: 'พ.ศ. 2569', incoming: totalIn, approved: totalApp }
    ]
  }

  const totalIncoming = weeklyRequests.reduce((sum, w) => sum + w.incoming, 0)
  const totalApproved = weeklyRequests.reduce((sum, w) => sum + w.approved, 0)

  if (factor === 1 && granularity === 'weekly') {
    return JSON.parse(JSON.stringify(base))
  }

  return {
    summary: {
      incoming: granularity === 'yearly' ? weeklyRequests[2].incoming : totalIncoming,
      incomingPrev: scale(base.summary.incomingPrev),
      pending: scale(base.summary.pending),
      pendingPrev: scale(base.summary.pendingPrev),
      approved: granularity === 'yearly' ? weeklyRequests[2].approved : totalApproved,
      decided: Math.max(totalApproved, scale(base.summary.decided)),
      decidedPrev: scale(base.summary.decidedPrev),
      approvedPrev: scale(base.summary.approvedPrev)
    },
    weeklyRequests,
    pendingByAge: base.pendingByAge.map(a => ({ label: a.label, count: scale(a.count) })),
    officerWorkload: base.officerWorkload.map(o => ({
      ...o,
      assigned: scale(o.assigned),
      completed: scale(o.completed)
    }))
  }
}

/**
 * GET /api/analytics/pool-tasks
 */
export async function fetchPoolTasks () {
  await delay(120)
  const db = readMockDb()
  return {
    poolTasks: JSON.parse(JSON.stringify(db.poolTasks || [])),
    helpRequests: JSON.parse(JSON.stringify(db.helpRequests || []))
  }
}

/**
 * POST /api/analytics/pool-tasks/:id/claim
 */
export async function claimPoolTask (taskId, officerName) {
  await delay(150)
  const db = readMockDb()
  const target = (db.poolTasks || []).find(t => t.id === taskId)
  if (!target) return { ok: false, reason: 'NOT_FOUND' }
  target.assignedTo = officerName || 'เจ้าหน้าที่ปัจจุบัน'
  target.claimedAt = nowThaiDateTime()
  writeMockDb(db)
  return { ok: true, task: { ...target } }
}

/**
 * POST /api/analytics/help-requests
 */
export async function createHelpRequest ({ reqId, crop, fromOfficer, toOfficer, note }) {
  await delay(150)
  const db = readMockDb()
  const newReq = {
    id: `HLP-${String((db.helpRequests?.length || 0) + 1).padStart(2, '0')}`,
    reqId,
    crop,
    fromOfficer,
    toOfficer,
    note: note || 'ขอความอนุเคราะห์ช่วยตรวจคำขอ',
    status: 'รอตอบรับ',
    createdAt: nowThaiDateTime()
  }
  db.helpRequests = [newReq, ...(db.helpRequests || [])]
  writeMockDb(db)
  return { ok: true, helpRequest: newReq }
}

/**
 * PATCH /api/analytics/help-requests/:id
 */
export async function respondHelpRequest (helpId, decision) {
  await delay(150)
  const db = readMockDb()
  const target = (db.helpRequests || []).find(r => r.id === helpId)
  if (!target) return { ok: false, reason: 'NOT_FOUND' }
  target.status = decision
  target.respondedAt = nowThaiDateTime()
  writeMockDb(db)
  return { ok: true, helpRequest: { ...target } }
}

/**
 * GET /api/analytics/priority-queue?area=...
 */
export async function fetchPriorityQueue (filters = {}) {
  await delay(150)
  let list = [...PRIORITY_QUEUE_MOCK]
  if (filters.area && filters.area !== 'all') {
    const areaMap = {
      north: 'ภาคเหนือ',
      northeast: 'ภาคตะวันออกเฉียงเหนือ',
      central: 'ภาคกลาง',
      south: 'ภาคใต้'
    }
    list = list.filter(item => item.area === areaMap[filters.area])
  }
  return list
}

/**
 * GET /api/analytics/sla?period=...&area=...&certType=...
 */
export async function fetchSlaAnalysis (filters = {}) {
  await delay(180)
  if (filters.period === 'empty') return { ...SLA_DATA_MOCK.empty, auditLogs: [] }
  const periodKey = SLA_DATA_MOCK[filters.period] ? filters.period : '30d'
  const base = SLA_DATA_MOCK[periodKey]
  const db = readMockDb()
  const savedTargets = db.slaTargets?.[periodKey] || []

  const areaAdjust = { all: 1, north: 0.95, northeast: 1.08, central: 0.92, south: 1.04 }[filters.area] ?? 1
  const certAdjust = { all: 1, gap: 1, pvp: 1.15, organic: 0.95 }[filters.certType] ?? 1
  const factor = areaAdjust * certAdjust

  const steps = base.steps.map(s => {
    const persisted = savedTargets.find(t => t.step === s.step)
    const initialTargetDays = persisted?.initialTargetDays ?? s.targetDays
    const targetDays = persisted?.targetDays ?? s.targetDays
    const medianDays = Number((s.medianDays * factor).toFixed(1))
    const overTargetPct = Math.min(95, Math.max(1, Math.round(s.overTargetPct * (initialTargetDays / Math.max(1, targetDays)) * factor)))
    return {
      step: s.step,
      initialTargetDays,
      targetDays,
      medianDays,
      overTargetPct
    }
  })

  return {
    sufficient: true,
    steps,
    auditLogs: JSON.parse(JSON.stringify(db.slaAuditLogs || []))
  }
}

/**
 * PATCH /api/analytics/sla/targets
 */
export async function updateSlaTarget ({ period = '30d', stepName, nextTargetDays, by = 'เจ้าหน้าที่' }) {
  await delay(180)
  const db = readMockDb()
  const periodKey = db.slaTargets?.[period] ? period : '30d'
  const list = db.slaTargets[periodKey] || []
  const target = list.find(t => t.step === stepName)
  if (!target) return { ok: false, reason: 'NOT_FOUND' }

  const prevDays = target.targetDays
  target.targetDays = Math.max(1, Math.min(90, Number(nextTargetDays)))
  db.slaAuditLogs = [
    {
      id: `SLA-LOG-${Date.now().toString().slice(-4)}`,
      period: periodKey,
      step: stepName,
      fromDays: prevDays,
      toDays: target.targetDays,
      initialLockedDays: target.initialTargetDays,
      by,
      at: nowThaiDateTime()
    },
    ...(db.slaAuditLogs || [])
  ]
  writeMockDb(db)
  return { ok: true, target: { ...target } }
}

/**
 * GET /api/analytics/search?period=...&granularity=...
 * รองรับทั้งช่วงเวลา (7d/30d/90d/empty) และรอบเวลา (daily/weekly/monthly/yearly)
 */
export async function fetchSearchAnalytics (filters = {}) {
  await delay(200)
  if (filters.period === 'empty') return SEARCH_ANALYTICS_MOCK.empty

  const periodKey = SEARCH_ANALYTICS_MOCK[filters.period] ? filters.period : '30d'
  const base = JSON.parse(JSON.stringify(SEARCH_ANALYTICS_MOCK[periodKey]))
  const granularity = filters.granularity || 'weekly'

  const totalBaseSearches = (base.trend || []).reduce((s, t) => s + t.searches, 0) || 500
  if (granularity === 'daily') {
    base.trend = [
      { label: 'จ.', searches: Math.round(totalBaseSearches * 0.17) },
      { label: 'อ.', searches: Math.round(totalBaseSearches * 0.19) },
      { label: 'พ.', searches: Math.round(totalBaseSearches * 0.21) },
      { label: 'พฤ.', searches: Math.round(totalBaseSearches * 0.23) },
      { label: 'ศ.', searches: Math.round(totalBaseSearches * 0.20) }
    ]
  } else if (granularity === 'monthly') {
    base.trend = [
      { label: 'ต.ค. 2569', searches: Math.round(totalBaseSearches * 0.85) },
      { label: 'พ.ย. 2569', searches: Math.round(totalBaseSearches * 0.94) },
      { label: 'ธ.ค. 2569', searches: totalBaseSearches }
    ]
  } else if (granularity === 'yearly') {
    base.trend = [
      { label: 'พ.ศ. 2567', searches: Math.round(totalBaseSearches * 8.2) },
      { label: 'พ.ศ. 2568', searches: Math.round(totalBaseSearches * 10.4) },
      { label: 'พ.ศ. 2569', searches: Math.round(totalBaseSearches * 12.1) }
    ]
  }

  return base
}

/**
 * POST /api/analytics/reports/export
 */
export async function generateReport (payload) {
  await delay(350)
  if (payload.filters?.period === 'empty') {
    return { ok: false, reason: 'NO_DATA' }
  }
  const db = readMockDb()
  const previewPayload = await previewReport({
    filters: payload.filters,
    granularity: payload.granularity || 'weekly',
    sections: payload.sectionKeys || ['dashboard', 'sla']
  })
  if (!previewPayload.ok) {
    return { ok: false, reason: 'NO_DATA' }
  }

  const newEntry = {
    id: `EXP-2569-${String(104 + (db.exportHistory?.length || 0)).padStart(3, '0')}`,
    createdAt: nowThaiDateTime(),
    createdBy: payload.createdBy || 'ผู้ใช้งานระบบ',
    format: payload.format || 'PDF',
    granularity: payload.granularity || 'weekly',
    filters: { ...payload.filters },
    filterSummary: payload.filterSummary,
    sections: [...payload.sections],
    sectionKeys: [...(payload.sectionKeys || [])],
    previewPayload
  }
  db.exportHistory = [newEntry, ...(db.exportHistory || [])]
  writeMockDb(db)
  return { ok: true, entry: newEntry }
}

/**
 * GET /api/analytics/reports/history
 */
export async function fetchExportHistory () {
  await delay(150)
  const db = readMockDb()
  return JSON.parse(JSON.stringify(db.exportHistory || []))
}

/**
 * POST /api/analytics/reports/:id/re-export
 */
export async function reExportReport (historyId, createdBy) {
  const db = readMockDb()
  const original = (db.exportHistory || []).find(item => item.id === historyId)
  if (!original) return { ok: false, reason: 'NOT_FOUND' }
  return generateReport({
    filters: original.filters,
    granularity: original.granularity || 'weekly',
    filterSummary: original.filterSummary,
    sections: original.sections,
    sectionKeys: original.sectionKeys,
    format: original.format,
    createdBy
  })
}

/**
 * GET /api/analytics/template
 */
export async function fetchTemplateSettings () {
  await delay(120)
  const db = readMockDb()
  return { ...TEMPLATE_SETTINGS_MOCK, ...(db.templateSettings || {}) }
}

/**
 * PUT /api/analytics/template
 */
export async function saveTemplateSettings (nextSettings) {
  await delay(200)
  const db = readMockDb()
  db.templateSettings = { ...nextSettings }
  writeMockDb(db)
  return { ...db.templateSettings }
}

/**
 * POST /api/analytics/template/reset
 */
export async function resetTemplateSettings () {
  await delay(150)
  const db = readMockDb()
  db.templateSettings = { ...TEMPLATE_SETTINGS_MOCK }
  writeMockDb(db)
  return { ...db.templateSettings }
}

/**
 * GET /api/analytics/farmer/export-info
 */
export async function fetchFarmerExportInfo () {
  await delay(150)
  return { ...FARMER_EXPORT_MOCK, events: [...FARMER_EVENTS_MOCK] }
}

/**
 * GET /api/analytics/common-issues?plant=...&certType=...
 */
export async function fetchCommonIssues (filters = {}) {
  await delay(180)
  const failed = COMMON_ISSUES_MOCK.failedChecklistItems.filter(i => {
    const matchCert = !filters.certType || filters.certType === 'all' || i.certType === filters.certType
    const matchPlant = !filters.plant || filters.plant === 'all' ||
      (filters.plant === 'rice' && i.plant.includes('ข้าว')) ||
      (filters.plant === 'longan' && i.plant.includes('ลำไย'))
    return matchCert && matchPlant
  })
  const totalCount = failed.reduce((s, i) => s + i.count, 0)
  return {
    sufficient: totalCount >= MIN_SAMPLE_SIZE,
    minSampleSize: MIN_SAMPLE_SIZE,
    failedChecklistItems: failed,
    rejectionReasons: COMMON_ISSUES_MOCK.rejectionReasons
  }
}

/**
 * GET /api/analytics/improvements
 */
export async function fetchContentImprovements () {
  await delay(150)
  const db = readMockDb()
  return JSON.parse(JSON.stringify(db.contentImprovements || []))
}

/**
 * POST /api/analytics/improvements
 */
export async function createContentImprovement (payload) {
  await delay(180)
  const db = readMockDb()
  const list = db.contentImprovements || []
  const duplicate = list.find(
    item => item.sourceType === payload.sourceType && item.sourceKey === payload.sourceKey
  )
  if (duplicate) {
    return { ok: false, reason: 'DUPLICATE', existing: duplicate }
  }
  const now = nowThaiDateTime()
  const newItem = {
    id: `IMP-${String(list.length + 1).padStart(3, '0')}`,
    sourceType: payload.sourceType,
    sourceKey: payload.sourceKey,
    title: payload.title,
    targetLink: payload.targetLink || '/platform/9',
    targetLabel: payload.targetLabel || 'ระบบคลังกฎหมายและมาตรฐาน',
    status: 'ใหม่',
    updatedAt: now.slice(0, 10),
    history: [{ status: 'ใหม่', at: now, by: payload.by || 'ผู้ดูแลระบบ' }]
  }
  db.contentImprovements = [newItem, ...list]
  writeMockDb(db)
  return { ok: true, item: newItem }
}

/**
 * PATCH /api/analytics/improvements/:id/status
 */
export async function updateImprovementStatus (id, nextStatus, by = 'ผู้ดูแลระบบ', draftFields = null) {
  await delay(180)
  const db = readMockDb()
  const target = (db.contentImprovements || []).find(item => item.id === id)
  if (!target) return { ok: false, reason: 'NOT_FOUND' }
  const now = nowThaiDateTime()
  if (draftFields) {
    Object.assign(target, draftFields)
  }
  target.status = nextStatus
  target.updatedAt = now.slice(0, 10)
  target.history.push({ status: nextStatus, at: now, by })
  writeMockDb(db)
  return { ok: true, item: { ...target } }
}

/**
 * GET /api/analytics/farmer/plant-laws?userId=...&plantIds=...
 */
export async function fetchFarmerPlantLaws (userId = 'farmer_1', plantIds = null) {
  await delay(180)
  const list = FARMER_PLANT_LAWS_MOCK[userId] || FARMER_PLANT_LAWS_MOCK.farmer_1 || []
  if (!plantIds || plantIds.length === 0) return JSON.parse(JSON.stringify(list))
  return JSON.parse(JSON.stringify(list.filter(p => plantIds.includes(p.plantId))))
}

/**
 * POST /api/analytics/farmer/preview
 */
export async function previewFarmerReport ({ userId = 'farmer_1', sections = [], plantIds = [], simulateEmptyCert = false }) {
  await delay(250)
  const template = await fetchTemplateSettings()
  const plantLaws = sections.includes('plantLaws')
    ? await fetchFarmerPlantLaws(userId, plantIds)
    : []
  return {
    ok: true,
    reportNo: `FRM-${new Date().getFullYear() + 543}-PREVIEW`,
    createdAt: new Date().toLocaleDateString('th-TH', { day: '2-digit', month: '2-digit', year: 'numeric' }),
    template,
    requests: sections.includes('requestsSummary')
      ? [
          { id: 'REQ-2569-014', crop: 'ข้าวหอมมะลิ 105', date: '12/09/2569', status: 'อยู่ระหว่างตรวจ' },
          { id: 'REQ-2569-009', crop: 'ลำไยอีดอ', date: '03/08/2569', status: 'อนุมัติแล้ว' }
        ]
      : [],
    docs: sections.includes('docReadiness')
      ? [
          { name: 'สำเนาบัตรประชาชน', status: 'ครบ' },
          { name: 'แผนผังแปลงปลูก (พิกัด GPS)', status: 'ขาด' },
          { name: 'เอกสารแหล่งที่มาเมล็ดพันธุ์', status: 'ครบ' }
        ]
      : [],
    certs: sections.includes('certHistory') && !simulateEmptyCert
      ? [{ no: 'CERT-2568-0031', issued: '15/01/2568', expire: '14/01/2571', status: 'ใช้งานอยู่' }]
      : [],
    plantLaws,
    events: [...FARMER_EVENTS_MOCK]
  }
}

/**
 * POST /api/analytics/farmer/export
 */
export async function generateFarmerReport ({ userId = 'farmer_1', sections = [], plantIds = [], createdBy = 'เกษตรกร', simulateEmptyCert = false }) {
  await delay(300)
  const preview = await previewFarmerReport({ userId, sections, plantIds, simulateEmptyCert })
  const hasAny =
    preview.requests.length > 0 ||
    preview.docs.length > 0 ||
    preview.certs.length > 0 ||
    preview.plantLaws.length > 0

  if (!hasAny) {
    return { ok: false, reason: 'EMPTY_DATA' }
  }
  const entry = {
    id: `FRM-2569-${String(Math.floor(100 + Math.random() * 899))}`,
    createdAt: nowThaiDateTime(),
    createdBy,
    format: 'PDF',
    sections,
    data: preview
  }
  return { ok: true, entry }
}

/**
 * POST /api/analytics/reports/preview
 */
export async function previewReport ({ filters = { period: '30d', area: 'all', certType: 'all' }, granularity = 'weekly', sections = [] }) {
  await delay(250)
  if (filters.period === 'empty') {
    return { ok: false, reason: 'EMPTY_DATA' }
  }

  const template = await fetchTemplateSettings()
  const dash = await fetchDashboard({ ...filters, granularity })
  const sla = await fetchSlaAnalysis(filters)
  const search = await fetchSearchAnalytics({ ...filters, granularity })
  const issues = await fetchCommonIssues(filters)

  const totalSamples = (issues?.failedChecklistItems || []).reduce((s, i) => s + (i.count || 0), 0)

  return {
    ok: true,
    reportNo: 'RPT-2569-PREVIEW',
    createdAt: new Date().toLocaleDateString('th-TH', { day: '2-digit', month: '2-digit', year: 'numeric' }),
    template,
    granularity,
    dashboard: sections.includes('dashboard') && dash
      ? { ...dash, trend: dash.weeklyRequests }
      : null,
    sla: sections.includes('sla') ? sla : null,
    search: sections.includes('search') ? search : null,
    issues: sections.includes('issues')
      ? {
          ...issues,
          minSampleSize: MIN_SAMPLE_SIZE,
          hasEnoughSamples: totalSamples >= MIN_SAMPLE_SIZE
        }
      : null
  }
}
