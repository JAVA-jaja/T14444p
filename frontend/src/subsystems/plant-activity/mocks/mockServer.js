/* In-browser stand-in for the Spring Boot API of ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม (VITE_USE_MOCK=true).
   Implements what the backend is expected to do: match requirements (U3), build the result (U4),
   store a snapshot when saving (U5) and return only the signed-in farmer's history (U6).
   Data resets on page reload. */
import { createSeed } from './seed'
import { PLANT_REGISTRY, VARIETY_REGISTRY, plantNameSync } from '@/shared/mocks/plantRegistry'
import { countryNameSync } from '@/shared/mocks/countries'
import { sessionState, currentUserName } from '@/shared/auth/session'

/** Shared with ./adminMockServer.js (Admin pages, U8–U13). */
export const db = createSeed()
let seq = 100
export const clone = x => JSON.parse(JSON.stringify(x))
const wait = (ms = 250) => new Promise(r => setTimeout(r, ms))
export const today = () => new Date().toISOString().slice(0, 10)

export class MockError extends Error { constructor (msg, status) { super(msg); this.status = status } }
export async function respond (fn, { ms, kind = 'read' } = {}) {
  await wait(ms)
  if (kind === 'write' && sessionState.simulate.saveError) throw new MockError('บันทึกไม่สำเร็จ (จำลอง)', 500)
  return clone(fn())
}

/* ---------------- matching rules ---------------- */
/** The latest published version that has taken effect, ended or not. */
export function currentVersion (req, on = today()) {
  return req.versions.filter(v => v.status === 'published' && v.effectiveFrom <= on).sort((a, b) => b.no - a.no)[0] || null
}
export const hasEnded = (v, on = today()) => !!v.endsOn && v.endsOn < on
/** The version used for checking: the current version, unless its use has ended (an older one never comes back). */
export function effectiveVersion (req, on = today()) {
  const v = currentVersion(req, on)
  return v && !hasEnded(v, on) ? v : null
}
const rowMatches = (row, { plantId, activity, varietyId, countryCode }, jurisdiction) =>
  row.plantId === plantId && row.activities.includes(activity) &&
  (!row.varietyIds || (varietyId && row.varietyIds.includes(varietyId))) &&
  (jurisdiction === 'TH' || (activity === 'export' && row.countries?.includes(countryCode)))

/** Do any effective requirements for this plant + activity depend on the variety? (FR4 / U2) */
/* A requirement depends on the variety's registration / protection status: the variety field is offered (optional). */
const hasVarieties = plantId => !!VARIETY_REGISTRY[plantId]?.length
function varietyStatusMatters (plantId, activity) {
  return db.requirements.some(r => {
    const v = effectiveVersion(r)
    return v && v.checksVarietyStatus && v.applicability.some(a => a.plantId === plantId && a.activities.includes(activity))
  })
}
function varietyMatters (plantId, activity) {
  return db.requirements.some(r => {
    const v = effectiveVersion(r)
    return v && v.applicability.some(a => a.plantId === plantId && a.activities.includes(activity) && a.varietyIds)
  })
}

const RANK = { required: 3, conditional: 2, not_required: 1 }
const refOf = id => db.references.find(r => r.id === id)

/** U3–U4: build the full result. Pure and synchronous so seed snapshots use the same rules. */
function evaluateSync (input) {
  const { plantId, activity } = input
  const varietyId = input.varietyId && input.varietyId !== 'unknown' ? input.varietyId : null
  const q = { plantId, activity, varietyId, countryCode: input.countryCode || null }
  const variety = varietyId ? Object.values(VARIETY_REGISTRY).flat().find(x => x.varietyId === varietyId) : null

  const items = []
  for (const r of db.requirements) {
    const v = effectiveVersion(r)
    if (!v || !v.applicability.some(row => rowMatches(row, q, v.jurisdiction))) continue
    items.push({
      requirementId: r.id, code: r.code, versionNo: v.no, effectiveFrom: v.effectiveFrom, publishedAt: v.publishedAt,
      title: v.title, jurisdiction: v.jurisdiction, countryName: v.jurisdiction === 'DEST' ? countryNameSync(q.countryCode) : null,
      permit: v.permit, conditions: v.conditions, plainSummary: v.plainSummary || '', terms: [], checksVarietyStatus: v.checksVarietyStatus,
      documents: v.documents.map(d => ({ ...d, mandatory: d.mandatory !== false, issuingAgency: d.issuingAgency || '', formUrl: d.formUrl || '' })),
      references: v.referenceIds.map(refOf).filter(Boolean).map(({ kind, title, lawId, url, section }) => ({ kind, title, lawId: lawId || null, url: url || null, section: section || '' }))
    })
  }
  items.sort((a, b) => RANK[b.permit] - RANK[a.permit] || a.jurisdiction.localeCompare(b.jurisdiction) || a.code.localeCompare(b.code))

  const overall = items.length ? Object.keys(RANK).find(k => items.some(i => i.permit === k)) : 'none'
  const warnings = []
  const needsVariety = varietyMatters(plantId, activity)
  if (needsVariety && !varietyId) warnings.push('ข้อกำหนดของพืชและกิจกรรมนี้แตกต่างตามพันธุ์ แต่ไม่ได้ระบุพันธุ์ ผลนี้จึงอาจไม่ครบทุกข้อกำหนด')
  /* U2 abnormal path 2: the variety given matches none of the variety-specific requirements */
  if (needsVariety && varietyId && !db.requirements.some(r => effectiveVersion(r)?.applicability.some(a => a.plantId === plantId && a.activities.includes(activity) && a.varietyIds?.includes(varietyId)))) {
    warnings.push('พันธุ์ที่ระบุไม่ตรงกับข้อกำหนดที่แยกตามพันธุ์ ข้อมูลอาจไม่เพียงพอต่อการตรวจสอบ ควรสอบถามหน่วยงานที่เกี่ยวข้องเพิ่มเติม')
  }
  if (activity === 'export' && !items.some(i => i.jurisdiction === 'DEST')) {
    warnings.push(`ระบบยังไม่มีข้อมูลข้อกำหนดของประเทศปลายทาง (${countryNameSync(q.countryCode)}) ควรตรวจสอบกับหน่วยงานของประเทศปลายทางเพิ่มเติม`)
  }
  let varietyStatus = null
  if (items.some(i => i.checksVarietyStatus)) {
    if (variety) varietyStatus = { varietyId, name: variety.name, registered: variety.registered, protected: variety.protected }
    else if (!hasVarieties(plantId)) warnings.push(`มีข้อกำหนดที่ขึ้นกับสถานะการขึ้นทะเบียนหรือการคุ้มครองพันธุ์ แต่ทะเบียนพันธุ์พืชยังไม่มีรายชื่อพันธุ์ของ${plantNameSync(plantId)} จึงยังตรวจสถานะของพันธุ์ไม่ได้ ควรตรวจกับกรมวิชาการเกษตรว่าพันธุ์ที่ใช้ได้รับความคุ้มครองหรือไม่`)
    else if (!needsVariety) warnings.push('มีข้อกำหนดที่ขึ้นกับสถานะการขึ้นทะเบียนหรือการคุ้มครองพันธุ์ ระบุพันธุ์เพื่อดูสถานะจากทะเบียนพันธุ์พืช')
  }
  if (items.some(i => !i.documents.length)) warnings.push('ข้อกำหนดบางรายการยังไม่มีข้อมูลเอกสารที่ต้องเตรียมในระบบ')
  if (items.some(i => !i.references.length)) warnings.push('ข้อกำหนดบางรายการยังไม่มีข้อมูลแหล่งอ้างอิงกฎหมายในระบบ')

  const docs = []
  items.forEach(i => i.documents.forEach(d => {
    const same = docs.find(x => x.name === d.name)
    const use = { code: i.code, note: d.note || '' } // which requirement asks for it, and under which condition
    if (!same) docs.push({ ...d, from: [i.code], uses: [use] })
    else { same.from.push(i.code); same.uses.push(use); if (d.mandatory) same.mandatory = true } // needed by one requirement = needed
  }))

  return {
    checkedAt: new Date().toISOString(),
    input: {
      plantId, plantName: plantNameSync(plantId), activity,
      varietyId: varietyId, varietyName: variety?.name || (input.varietyId === 'unknown' ? 'ไม่ทราบพันธุ์' : null),
      countryCode: q.countryCode, countryName: q.countryCode ? countryNameSync(q.countryCode) : null
    },
    overall, items, documents: docs, varietyStatus, warnings
  }
}

/* Seed snapshots for the demo history (same rules as a live check). */
db.savedChecks = db.savedChecks.map(s => ({ id: s.id, ownerId: s.ownerId, savedAt: s.savedAt, result: { ...evaluateSync(s.input), checkedAt: s.savedAt } }))

/* ---------------- API ---------------- */
export const needsVariety = (plantId, activity) => respond(() => ({ needsVariety: varietyMatters(plantId, activity), varietyStatusMatters: varietyStatusMatters(plantId, activity) }), { ms: 200 })

export function evaluate (input) {
  return respond(() => {
    if (!PLANT_REGISTRY[input.plantId] || !input.activity) throw new MockError('ข้อมูลไม่ครบ กรุณาเลือกชนิดพืชและกิจกรรม', 400)
    if (input.activity === 'export' && !input.countryCode) throw new MockError('กรุณาระบุประเทศปลายทาง', 400)
    return evaluateSync(input)
  }, { ms: 600 })
}

/** U5: stores a snapshot of the result, so history never changes when requirements are edited later. */
export function saveCheck (result) {
  return respond(() => {
    if (!result?.input?.plantId || !result.input.activity) throw new MockError('ข้อมูลผลการตรวจสอบไม่ครบ', 400)
    const id = `H${++seq}`
    db.savedChecks.push({ id, ownerId: currentUserName(), savedAt: new Date().toISOString(), result: clone(result) })
    return { id }
  }, { kind: 'write', ms: 400 })
}

/** U6: only the signed-in farmer's own records. */
export const listMyChecks = () => respond(() => db.savedChecks
  .filter(s => s.ownerId === currentUserName())
  .sort((a, b) => b.savedAt.localeCompare(a.savedAt)))

export const getMyCheck = id => respond(() => {
  const s = db.savedChecks.find(x => x.id === id && x.ownerId === currentUserName())
  if (!s) throw new MockError('ไม่พบผลการตรวจสอบนี้ในประวัติของคุณ', 404)
  return s
})
