import {
  POOL_TASKS_MOCK,
  HELP_REQUESTS_MOCK,
  SLA_DATA_MOCK,
  EXPORT_HISTORY_MOCK,
  TEMPLATE_SETTINGS_MOCK,
  CONTENT_IMPROVEMENTS_MOCK
} from './analyticsMock.js'

const STORAGE_KEY = 't14444_u10_mock_db_v1'

function clone (obj) {
  return JSON.parse(JSON.stringify(obj))
}

function createInitialState () {
  const initialSlaTargets = {}
  for (const period of ['30d', '7d', '90d']) {
    const steps = SLA_DATA_MOCK[period]?.steps || []
    initialSlaTargets[period] = steps.map(s => ({
      step: s.step,
      initialTargetDays: s.targetDays,
      targetDays: s.targetDays
    }))
  }
  return {
    poolTasks: clone(POOL_TASKS_MOCK),
    helpRequests: clone(HELP_REQUESTS_MOCK),
    slaTargets: initialSlaTargets,
    slaAuditLogs: [],
    exportHistory: clone(EXPORT_HISTORY_MOCK),
    templateSettings: clone(TEMPLATE_SETTINGS_MOCK),
    contentImprovements: clone(CONTENT_IMPROVEMENTS_MOCK)
  }
}

let memoryStore = null

function hasLocalStorage () {
  try {
    return typeof window !== 'undefined' && typeof window.localStorage !== 'undefined'
  } catch {
    return false
  }
}

export function readMockDb () {
  if (hasLocalStorage()) {
    try {
      const raw = window.localStorage.getItem(STORAGE_KEY)
      if (raw) {
        return JSON.parse(raw)
      }
    } catch {
      // fall through to seed
    }
    const seed = createInitialState()
    writeMockDb(seed)
    return seed
  }
  if (!memoryStore) {
    memoryStore = createInitialState()
  }
  return memoryStore
}

export function writeMockDb (nextState) {
  memoryStore = clone(nextState)
  if (hasLocalStorage()) {
    try {
      window.localStorage.setItem(STORAGE_KEY, JSON.stringify(memoryStore))
    } catch {
      // ignore quota errors in restricted environments
    }
  }
  return memoryStore
}

export function resetMockDb () {
  const fresh = createInitialState()
  return writeMockDb(fresh)
}
