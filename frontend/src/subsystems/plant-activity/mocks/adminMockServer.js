/* In-browser stand-in for the Admin API of ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม (U8–U13, VITE_USE_MOCK=true).
   Shares the demo database with ./mockServer.js, so a published version is used by the Farmer check at once.

   Version rules (agreed in Phase 3):
   - Every version holds everything used for checking (title, conditions, permit, applicability, documents,
     references, effective date). A published version can never be changed.
   - To change a requirement, the Admin creates ONE draft (a copy of the latest version) and edits the draft.
   - Checking uses the latest published version whose effective date has arrived. Data resets on reload. */
import { db, clone, today, MockError, respond, effectiveVersion, currentVersion, hasEnded } from './mockServer'
import { currentUserName } from '@/shared/auth/session'
import { PLANT_REGISTRY, VARIETY_REGISTRY } from '@/shared/mocks/plantRegistry'
import { COUNTRIES } from '@/shared/mocks/countries'
import { ACTIVITIES } from '@/subsystems/plant-activity/config/lookups'

const W = { kind: 'write', ms: 350 }
const nowISO = () => new Date().toISOString()
const reqById = id => db.requirements.find(r => r.id === id)
const latestOf = r => r.versions.reduce((a, b) => (b.no > a.no ? b : a))
/** Status: draft → reviewed (Admin confirmed the review) → published. draft and reviewed are the single version an Admin works on. */
const draftOf = r => r.versions.find(v => (v.status === 'draft' || v.status === 'reviewed')) || null
const published = r => r.versions.filter(v => v.status === 'published')

function mustGet (id) {
  const r = reqById(id)
  if (!r) throw new MockError('ไม่พบข้อมูลข้อกำหนดนี้ในระบบ', 404)
  return r
}
function mustDraft (r) {
  const d = draftOf(r)
  if (!d) throw new MockError('ข้อกำหนดนี้ไม่มีเวอร์ชันร่าง เวอร์ชันที่เผยแพร่แล้วแก้ไขไม่ได้ กรุณาสร้างร่างก่อน', 409)
  return d
}

/** State of one version: draft | reviewed | in_use | scheduled | ended | superseded */
function versionState (r, v, on = today()) {
  if (v.status === 'draft') return 'draft'
  if (v.status === 'reviewed') return 'reviewed'
  if (v.effectiveFrom > on) return 'scheduled'
  if (currentVersion(r, on)?.no !== v.no) return 'superseded'
  return hasEnded(v, on) ? 'ended' : 'in_use'
}
/** State of a requirement: active (used for checking) | scheduled (published, not yet effective) | ended | unpublished */
function requirementState (r) {
  if (effectiveVersion(r)) return 'active'
  if (published(r).some(v => v.effectiveFrom > today())) return 'scheduled'
  return published(r).length ? 'ended' : 'unpublished'
}

/** Row of the requirement list / dashboard. Shows the version an Admin works on (draft if any, else latest). */
function listRow (r) {
  const work = draftOf(r) || latestOf(r)
  const inUse = effectiveVersion(r)
  return {
    id: r.id, code: r.code, title: work.title, jurisdiction: work.jurisdiction, permit: work.permit,
    state: requirementState(r),
    inUseNo: inUse?.no ?? null, inUseFrom: inUse?.effectiveFrom ?? null,
    draftNo: draftOf(r)?.no ?? null, latestNo: latestOf(r).no,
    plantIds: [...new Set(work.applicability.map(a => a.plantId))],
    activities: [...new Set(work.applicability.flatMap(a => a.activities))],
    documentCount: work.documents.length, referenceCount: work.referenceIds.length,
    lawAlerts: [] // the demo has no law version history: alerts about changed laws come from the backend only
  }
}
const detail = r => ({
  id: r.id, code: r.code, state: requirementState(r), lawAlerts: [], lawAlertVersionNo: null,
  versions: [...r.versions].sort((a, b) => b.no - a.no).map(v => ({ ...clone(v), state: versionState(r, v) }))
})

/* ---------------- dashboard ---------------- */
export const summary = () => respond(() => {
  const rows = db.requirements.map(listRow)
  const count = s => rows.filter(x => x.state === s).length
  const latestPublished = db.requirements
    .flatMap(r => published(r).map(v => ({ id: r.id, code: r.code, title: v.title, no: v.no, effectiveFrom: v.effectiveFrom, publishedAt: v.publishedAt, state: versionState(r, v) })))
    .sort((a, b) => b.publishedAt.localeCompare(a.publishedAt)).slice(0, 5)
  return {
    total: rows.length,
    counts: { active: count('active'), scheduled: count('scheduled'), ended: count('ended'), unpublished: count('unpublished'), withDraft: rows.filter(x => x.draftNo).length },
    missing: rows.filter(x => !x.documentCount || !x.referenceCount),
    latestPublished,
    lawChanged: []
  }
})

export const confirmLawChangesReviewed = () => respond(() => { throw new MockError('ไม่มีการเปลี่ยนแปลงของกฎหมายที่อ้างอิงที่ต้องตรวจทาน', 409) })

/* ---------------- U8: requirements ---------------- */
export const listRequirements = () => respond(() => db.requirements.map(listRow))
export const getRequirement = id => respond(() => detail(mustGet(id)))

const BASIC = ['title', 'jurisdiction', 'permit', 'checksVarietyStatus', 'conditions', 'plainSummary', 'effectiveFrom', 'note']
/** Plain summary as stored: trimmed lines, empty lines dropped (same as the backend). */
const plain = t => String(t ?? '').split('\n').map(l => l.trim()).filter(Boolean).join('\n')

function checkBasic (d) {
  if (!d.title?.trim() || !d.conditions?.trim() || !d.jurisdiction || !d.permit) throw new MockError('ข้อมูลข้อกำหนดไม่ครบถ้วน', 400)
}

export const createRequirement = data => respond(() => {
  checkBasic(data)
  const n = Math.max(0, ...db.requirements.map(r => Number(r.code.replace(/\D/g, '')) || 0)) + 1
  const id = `R${Math.max(0, ...db.requirements.map(r => Number(r.id.slice(1)) || 0)) + 1}`
  const draft = {
    no: 1, status: 'draft', createdAt: nowISO(), createdBy: currentUserName(), publishedAt: null, publishedBy: null,
    title: data.title.trim(), jurisdiction: data.jurisdiction, permit: data.permit, checksVarietyStatus: !!data.checksVarietyStatus,
    conditions: data.conditions.trim(), plainSummary: plain(data.plainSummary), effectiveFrom: data.effectiveFrom || '', note: data.note?.trim() || 'ฉบับแรก',
    applicability: [], documents: [], referenceIds: []
  }
  db.requirements.push({ id, code: `PR-${String(n).padStart(3, '0')}`, versions: [draft] })
  return { id }
}, W)

/** U12: new draft = copy of the latest version (only one draft at a time). */
export const createDraft = id => respond(() => {
  const r = mustGet(id)
  if (draftOf(r)) throw new MockError(`มีร่างฉบับที่ ${draftOf(r).no} อยู่แล้ว`, 409)
  const base = latestOf(r)
  r.versions.push({ ...clone(base), no: base.no + 1, status: 'draft', createdAt: nowISO(), createdBy: currentUserName(), publishedAt: null, publishedBy: null, note: '', endsOn: null, endNote: null, endedAt: null, endedBy: null })
  return detail(r)
}, W)

/** U8 / U12: title, conditions, permit, jurisdiction, effective date and change note of the draft. */
export const updateDraft = (id, data) => respond(() => {
  const d = mustDraft(mustGet(id))
  checkBasic({ ...d, ...data })
  BASIC.forEach(k => { if (k in data) d[k] = k === 'plainSummary' ? plain(data[k]) : typeof data[k] === 'string' ? data[k].trim() : data[k] })
  if (d.jurisdiction === 'TH') d.applicability.forEach(a => { a.countries = null })
  d.status = 'draft' // an edit sends a reviewed draft back to draft
  return detail(mustGet(id))
}, W)

/** U9: which plants / varieties / activities / destination countries the draft applies to. */
export const updateApplicability = (id, rows) => respond(() => {
  const r = mustGet(id); const d = mustDraft(r)
  if (!Array.isArray(rows) || !rows.length) throw new MockError('กรุณากำหนดชนิดพืชและกิจกรรมอย่างน้อย 1 รายการ', 400)
  for (const a of rows) {
    if (!PLANT_REGISTRY[a.plantId] || !a.activities?.length) throw new MockError('กรุณาเลือกชนิดพืชและกิจกรรมให้ครบถ้วน', 400)
    if (a.activities.some(x => !ACTIVITIES.some(y => y.value === x))) throw new MockError('กิจกรรมไม่ถูกต้อง', 400)
    if (a.varietyIds?.some(v => !(VARIETY_REGISTRY[a.plantId] || []).some(x => x.varietyId === v))) throw new MockError('พันธุ์พืชไม่อยู่ในทะเบียนพันธุ์พืช', 400)
    if (d.jurisdiction === 'DEST' && (!a.countries?.length || a.activities.some(x => x !== 'export'))) throw new MockError('ข้อกำหนดของประเทศปลายทางต้องเป็นกิจกรรมส่งออกและระบุประเทศ', 400)
    if (a.countries?.some(c => !COUNTRIES.some(x => x.code === c))) throw new MockError('ประเทศไม่ถูกต้อง', 400)
  }
  d.applicability = rows.map(a => ({
    plantId: a.plantId, activities: [...a.activities],
    varietyIds: a.varietyIds?.length ? [...a.varietyIds] : null,
    countries: d.jurisdiction === 'DEST' ? [...a.countries] : null
  }))
  d.status = 'draft' // an edit sends a reviewed draft back to draft
  return detail(r)
}, W)

/** U10: documents the farmer must prepare for this requirement (order kept). */
export const updateDocuments = (id, docs) => respond(() => {
  const r = mustGet(id); const d = mustDraft(r)
  if (docs.some(x => !x.name?.trim())) throw new MockError('กรุณาระบุชื่อเอกสารให้ครบทุกรายการ', 400)
  d.documents = docs.map(x => ({ name: x.name.trim(), note: x.note?.trim() || '', mandatory: x.mandatory !== false, issuingAgency: x.issuingAgency?.trim() || '', formUrl: x.formUrl?.trim() || '' }))
  d.status = 'draft' // an edit sends a reviewed draft back to draft
  return detail(r)
}, W)

/** U11: which legal references the draft cites. */
export const updateRequirementReferences = (id, referenceIds) => respond(() => {
  const r = mustGet(id); const d = mustDraft(r)
  if (referenceIds.some(x => !db.references.some(y => y.id === x))) throw new MockError('ไม่พบแหล่งอ้างอิงที่เลือก', 400)
  d.referenceIds = [...referenceIds]
  d.status = 'draft' // an edit sends a reviewed draft back to draft
  return detail(r)
}, W)

export const discardDraft = id => respond(() => {
  const r = mustGet(id); const d = mustDraft(r)
  if (r.versions.length === 1) throw new MockError('ข้อกำหนดที่ยังไม่เคยเผยแพร่ต้องมีร่างอย่างน้อย 1 ฉบับ', 409)
  r.versions = r.versions.filter(v => v !== d)
  return detail(r)
}, W)

/** What must be true before a draft can be published (errors block, warnings do not). */
export function publishCheck (v) {
  const errors = []; const warnings = []
  if (!v.title?.trim()) errors.push('ยังไม่มีชื่อข้อกำหนด')
  if (!v.conditions?.trim()) errors.push('ยังไม่มีรายละเอียดเงื่อนไข')
  if (!v.applicability?.length) errors.push('ยังไม่ได้กำหนดชนิดพืชและกิจกรรมที่ข้อกำหนดนี้ใช้')
  if (!v.effectiveFrom) errors.push('ยังไม่ได้กำหนดวันที่มีผลบังคับใช้')
  if (!v.documents?.length) warnings.push('ยังไม่มีรายการเอกสารที่ต้องเตรียม เกษตรกรจะเห็นข้อความว่าไม่มีข้อมูลเอกสาร')
  if (!v.referenceIds?.length) warnings.push('ยังไม่มีแหล่งอ้างอิงกฎหมาย เกษตรกรจะเห็นข้อความว่าไม่มีข้อมูลแหล่งอ้างอิง')
  if (v.effectiveFrom && v.effectiveFrom < today()) warnings.push('วันที่มีผลบังคับใช้เป็นวันที่ผ่านมาแล้ว ฉบับนี้จะถูกใช้ตรวจสอบทันทีหลังเผยแพร่')
  return { errors, warnings }
}

/* ---------------- U13: publish ---------------- */
export const listDrafts = () => respond(() => db.requirements.filter(draftOf).map(r => {
  const d = draftOf(r)
  return { id: r.id, code: r.code, title: d.title, no: d.no, status: d.status, effectiveFrom: d.effectiveFrom, createdAt: d.createdAt, note: d.note, ...publishCheck(d) }
}))

/** DRAFT → REVIEWED: the Admin confirms the draft was reviewed. The publish check must pass first. */
export const reviewDraft = id => respond(() => {
  const r = mustGet(id); const d = mustDraft(r)
  if (d.status === 'reviewed') throw new MockError(`ร่างฉบับที่ ${d.no} ตรวจทานแล้ว`, 409)
  const { errors } = publishCheck(d)
  if (errors.length) throw new MockError(`ยังยืนยันการตรวจทานไม่ได้: ${errors.join(', ')}`, 400)
  d.status = 'reviewed'
  return detail(r)
}, W)

/** REVIEWED → PUBLISHED */
export const publishDraft = id => respond(() => {
  const r = mustGet(id); const d = mustDraft(r)
  if (d.status !== 'reviewed') throw new MockError(`กรุณายืนยันการตรวจทานร่างฉบับที่ ${d.no} ก่อนเผยแพร่`, 409)
  const { errors } = publishCheck(d)
  if (errors.length) throw new MockError(`ยังเผยแพร่ไม่ได้: ${errors.join(', ')}`, 400)
  Object.assign(d, { status: 'published', publishedAt: nowISO(), publishedBy: currentUserName() })
  return detail(r)
}, W)

/** U12: last day of use of the current version (endsOn '' = take the end date away). Same rules as the backend. */
export const setEnd = (id, { endsOn, note } = {}) => respond(() => {
  const r = mustGet(id); const v = currentVersion(r)
  if (!v) throw new MockError('ข้อกำหนดนี้ยังไม่มีฉบับที่ใช้ตรวจสอบ จึงกำหนดวันสิ้นสุดไม่ได้', 409)
  if (!endsOn) {
    if (!v.endsOn) throw new MockError('ฉบับนี้ไม่มีวันสิ้นสุดให้ยกเลิก', 409)
    Object.assign(v, { endsOn: null, endNote: null, endedAt: null, endedBy: null })
    return detail(r)
  }
  if (endsOn < v.effectiveFrom) throw new MockError('วันสิ้นสุดต้องไม่ก่อนวันที่มีผลบังคับใช้', 400)
  if (!note?.trim()) throw new MockError('กรุณาระบุเหตุผลที่สิ้นสุดการใช้', 400)
  Object.assign(v, { endsOn, endNote: note.trim(), endedAt: nowISO(), endedBy: currentUserName() })
  return detail(r)
}, W)

/* ---------------- U11: legal reference list ---------------- */
export const listReferences = () => respond(() => db.references.map(ref => ({
  ...ref,
  usedBy: db.requirements.filter(r => r.versions.some(v => v.referenceIds.includes(ref.id))).map(r => r.code)
})))

function checkReference (data) {
  if (data.kind === 'law' ? !data.lawId : !/^https?:\/\/\S+\.\S+/.test(data.url || '')) throw new MockError('ข้อมูลแหล่งอ้างอิงไม่ครบถ้วน', 400)
  if (!data.title?.trim()) throw new MockError('กรุณาระบุชื่อแหล่งอ้างอิง', 400)
}
export const createReference = data => respond(() => {
  checkReference(data)
  const id = `REF-${Math.max(0, ...db.references.map(x => Number(x.id.slice(4)) || 0)) + 1}`
  db.references.push({ id, kind: data.kind, title: data.title.trim(), section: data.section?.trim() || '', ...(data.kind === 'law' ? { lawId: data.lawId } : { url: data.url.trim() }) })
  return { id }
}, W)
export const updateReference = (id, data) => respond(() => {
  const i = db.references.findIndex(x => x.id === id)
  if (i < 0) throw new MockError('ไม่พบแหล่งอ้างอิงที่ต้องการแก้ไข', 404)
  checkReference(data)
  db.references[i] = { id, kind: data.kind, title: data.title.trim(), section: data.section?.trim() || '', ...(data.kind === 'law' ? { lawId: data.lawId } : { url: data.url.trim() }) }
  return { id }
}, W)
