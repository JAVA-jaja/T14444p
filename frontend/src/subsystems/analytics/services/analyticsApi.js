import {
  DASHBOARD_DATA,
  PRIORITY_QUEUE_MOCK,
  SLA_DATA_MOCK,
  SEARCH_ANALYTICS_MOCK,
  EXPORT_HISTORY_MOCK,
  TEMPLATE_SETTINGS_MOCK,
  FARMER_EXPORT_MOCK,
  COMMON_ISSUES_MOCK,
  CONTENT_IMPROVEMENTS_MOCK
} from '../mocks/analyticsMock'

// In-memory state for prototype interactions (replaced by Spring Boot API calls later)
let exportHistoryStore = [...EXPORT_HISTORY_MOCK]
let templateStore = { ...TEMPLATE_SETTINGS_MOCK }
let improvementsStore = JSON.parse(JSON.stringify(CONTENT_IMPROVEMENTS_MOCK))

export async function fetchDashboard (filters) {
  if (filters.period === 'empty') return null
  const base = DASHBOARD_DATA[filters.period] || DASHBOARD_DATA['30d']
  const areaFactor = { all: 1, north: 0.28, northeast: 0.36, central: 0.22, south: 0.14 }[filters.area] ?? 1
  const certFactor = { all: 1, gap: 0.52, pvp: 0.30, organic: 0.18 }[filters.certType] ?? 1
  const factor = areaFactor * certFactor
  if (factor === 1) return base

  const scale = n => Math.max(0, Math.round(n * factor))
  const weeklyRequests = base.weeklyRequests.map(w => ({
    label: w.label,
    incoming: scale(w.incoming),
    approved: scale(w.approved)
  }))
  const totalIncoming = weeklyRequests.reduce((sum, w) => sum + w.incoming, 0)
  const totalApproved = weeklyRequests.reduce((sum, w) => sum + w.approved, 0)

  return {
    summary: {
      incoming: totalIncoming,
      incomingPrev: scale(base.summary.incomingPrev),
      pending: scale(base.summary.pending),
      pendingPrev: scale(base.summary.pendingPrev),
      approved: totalApproved,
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

export async function fetchPriorityQueue (filters = {}) {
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

export async function fetchSlaAnalysis (filters) {
  if (filters.period === 'empty') return SLA_DATA_MOCK.empty
  return SLA_DATA_MOCK[filters.period] || SLA_DATA_MOCK['30d']
}

export async function fetchSearchAnalytics (filters) {
  if (filters.period === 'empty') return SEARCH_ANALYTICS_MOCK.empty
  return SEARCH_ANALYTICS_MOCK['30d']
}

function nowThaiDateTime () {
  const d = new Date()
  const dd = String(d.getDate()).padStart(2, '0')
  const mm = String(d.getMonth() + 1).padStart(2, '0')
  const yyyy = d.getFullYear() + 543
  const hh = String(d.getHours()).padStart(2, '0')
  const min = String(d.getMinutes()).padStart(2, '0')
  return `${dd}/${mm}/${yyyy} ${hh}:${min}`
}

export async function generateReport (payload) {
  if (payload.filters.period === 'empty') {
    return { ok: false, reason: 'NO_DATA' }
  }
  const newEntry = {
    id: `EXP-2569-${String(104 + exportHistoryStore.length).padStart(3, '0')}`,
    createdAt: nowThaiDateTime(),
    createdBy: payload.createdBy || 'ผู้ใช้งานระบบ',
    format: payload.format,
    filters: { ...payload.filters },
    filterSummary: payload.filterSummary,
    sections: [...payload.sections]
  }
  exportHistoryStore = [newEntry, ...exportHistoryStore]
  return { ok: true, entry: newEntry }
}

export async function fetchExportHistory () {
  return [...exportHistoryStore]
}

export async function reExportReport (historyId, createdBy) {
  const original = exportHistoryStore.find(item => item.id === historyId)
  if (!original) return { ok: false }
  return generateReport({
    filters: original.filters,
    filterSummary: original.filterSummary,
    sections: original.sections,
    format: original.format,
    createdBy
  })
}

export async function fetchTemplateSettings () {
  return { ...templateStore }
}

export async function saveTemplateSettings (nextSettings) {
  templateStore = { ...nextSettings }
  return { ...templateStore }
}

export async function fetchFarmerExportInfo () {
  return { ...FARMER_EXPORT_MOCK }
}

export async function fetchCommonIssues (filters = {}) {
  if (filters.certType === 'organic') {
    return { sufficient: false, failedChecklistItems: [], rejectionReasons: [] }
  }
  return {
    sufficient: COMMON_ISSUES_MOCK.sufficient,
    failedChecklistItems: COMMON_ISSUES_MOCK.failedChecklistItems.filter(i =>
      (!filters.certType || filters.certType === 'all' || i.certType === filters.certType)
    ),
    rejectionReasons: COMMON_ISSUES_MOCK.rejectionReasons
  }
}

export async function fetchContentImprovements () {
  return JSON.parse(JSON.stringify(improvementsStore))
}

export async function createContentImprovement (payload) {
  const duplicate = improvementsStore.find(
    item => item.sourceType === payload.sourceType && item.sourceKey === payload.sourceKey
  )
  if (duplicate) {
    return { ok: false, reason: 'DUPLICATE' }
  }
  const now = nowThaiDateTime()
  const newItem = {
    id: `IMP-${String(improvementsStore.length + 1).padStart(3, '0')}`,
    sourceType: payload.sourceType,
    sourceKey: payload.sourceKey,
    title: payload.title,
    targetLink: payload.targetLink || '/platform/9',
    targetLabel: payload.targetLabel || 'ระบบคลังกฎหมายและมาตรฐาน',
    status: 'ใหม่',
    updatedAt: now.slice(0, 10),
    history: [{ status: 'ใหม่', at: now, by: payload.by || 'ผู้ดูแลระบบ' }]
  }
  improvementsStore = [newItem, ...improvementsStore]
  return { ok: true, item: newItem }
}

export async function updateImprovementStatus (id, nextStatus, by = 'ผู้ดูแลระบบ') {
  const target = improvementsStore.find(item => item.id === id)
  if (!target) return { ok: false }
  const now = nowThaiDateTime()
  target.status = nextStatus
  target.updatedAt = now.slice(0, 10)
  target.history.push({ status: nextStatus, at: now, by })
  return { ok: true, item: { ...target } }
}
