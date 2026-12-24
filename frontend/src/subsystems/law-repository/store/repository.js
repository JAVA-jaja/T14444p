/* Shared data for all pages of ระบบคลังกฎหมายและมาตรฐาน.
   Loads collections through lawRepositoryApi and exposes read helpers + actions.
   Plain Vue reactivity (no extra state library). */
import { reactive } from 'vue'
import { lawRepositoryApi as api } from '@/subsystems/law-repository/services/lawRepositoryApi'

export const repo = reactive({
  laws: [], topics: [], summaries: [], verifications: [], edits: [], searchLog: [],
  loading: false, loaded: false, error: null
})

/* Whose data is in `repo`. The backend leaves out what a role may not see (e.g. summaries for ผู้ใช้ทั่วไป),
   so the data of one sign-in is never shown to the next one. */
let loadedFor = null

/** Loads the data unless it is already here (or on its way) for this sign-in. */
export function ensureLoaded (owner) {
  if (loadedFor === owner && (repo.loaded || repo.loading)) return
  if (loadedFor !== owner) Object.assign(repo, { laws: [], topics: [], summaries: [], verifications: [], edits: [], searchLog: [], loaded: false })
  loadedFor = owner
  return loadAll()
}

export async function loadAll () {
  const owner = loadedFor
  repo.loading = true
  repo.error = null
  try {
    const [laws, topics, summaries, verifications, edits, searchLog] = await Promise.all([
      api.listLaws(), api.listTopics(), api.listSummaries(), api.listVerifications(), api.listEdits(), api.listMySearchLog()
    ])
    if (owner !== loadedFor) return // someone else signed in meanwhile: their own load fills the pages
    Object.assign(repo, { laws, topics, summaries, verifications, edits, searchLog, loaded: true })
  } catch (e) {
    if (owner === loadedFor) repo.error = e
  } finally {
    if (owner === loadedFor) repo.loading = false
  }
}

/** Run a write call, then reload so every page shows the saved state. */
async function write (call) {
  const result = await call()
  await loadAll()
  return result
}

/* ---------------- selectors ---------------- */
export const lawById = id => repo.laws.find(l => l.id === id)
export const currentVersion = law => law.versions.reduce((a, b) => (b.no > a.no ? b : a))
export const versionsDesc = law => [...law.versions].sort((a, b) => b.no - a.no)
export const topicName = id => repo.topics.find(t => t.id === id)?.name || id
export const summaryOf = (lawId, versionNo) => repo.summaries.find(s => s.lawId === lawId && s.versionNo === versionNo)
export const summariesOf = lawId => repo.summaries.filter(s => s.lawId === lawId).sort((a, b) => b.versionNo - a.versionNo)

function itemUpdatedAt (law, target, versionNo) {
  if (target === 'main') return law.updatedAt
  if (target === 'version') return law.versions.find(v => v.no === versionNo)?.updatedAt
  return summaryOf(law.id, versionNo)?.updatedAt
}

/** Verification status of one item: pass | fail | pending (edited after last check) | none. */
export function verificationStatus (lawId, target, versionNo = null) {
  const law = lawById(lawId)
  const records = repo.verifications
    .filter(v => v.lawId === lawId && v.target === target && (target === 'main' || v.versionNo === versionNo))
    .sort((a, b) => b.verifiedAt.localeCompare(a.verifiedAt))
  const last = records[0]
  if (!last || !law) return { status: 'none', last: null, records }
  const updated = itemUpdatedAt(law, target, versionNo)
  if (updated && new Date(updated) > new Date(last.verifiedAt)) return { status: 'pending', last, records }
  return { status: last.result, last, records }
}

export const latestVerificationOf = lawId =>
  repo.verifications.filter(v => v.lawId === lawId).sort((a, b) => b.verifiedAt.localeCompare(a.verifiedAt))[0]

/** Every item that can be verified: main data, each version, each summary. */
export function verificationItems () {
  const out = []
  repo.laws.forEach(law => {
    out.push({ law, target: 'main', versionNo: null })
    law.versions.forEach(v => out.push({ law, target: 'version', versionNo: v.no }))
    repo.summaries.filter(s => s.lawId === law.id).forEach(s => out.push({ law, target: 'summary', versionNo: s.versionNo }))
  })
  return out.map(x => ({ ...x, check: verificationStatus(x.law.id, x.target, x.versionNo) }))
}

/* ---------------- actions ---------------- */
export const actions = {
  searchLaws: (criteria, labels) => api.searchLaws(criteria, labels).then(async ids => { repo.searchLog = await api.listMySearchLog(); return ids }),
  createLaw: data => write(() => api.createLaw(data)),
  updateLaw: (id, data) => write(() => api.updateLaw(id, data)),
  saveVersionContent: (id, no, data) => write(() => api.saveVersionContent(id, no, data)),
  editVersionMinor: (id, no, data) => write(() => api.editVersionMinor(id, no, data)),
  createVersion: (id, data) => write(() => api.createVersion(id, data)),
  saveSummary: (id, no, data) => write(() => api.saveSummary(id, no, data)),
  createTopic: name => write(() => api.createTopic(name)),
  renameTopic: (id, name) => write(() => api.renameTopic(id, name)),
  linkTopic: (lawId, topicId) => write(() => api.linkTopic(lawId, topicId)),
  unlinkTopic: (lawId, topicId) => write(() => api.unlinkTopic(lawId, topicId)),
  linkPlant: (lawId, plantId, relation) => write(() => api.linkPlant(lawId, plantId, relation)),
  unlinkPlant: (lawId, plantId) => write(() => api.unlinkPlant(lawId, plantId)),
  recordVerification: data => write(() => api.recordVerification(data)),
  /* import from สำนักงานคณะกรรมการกฤษฎีกา: search and preview read the outside site, import saves and reloads */
  searchOcs: (q, page) => api.searchOcs(q, page),
  previewOcs: timelineId => api.previewOcs(timelineId),
  importOcs: data => write(() => api.importOcs(data))
}
