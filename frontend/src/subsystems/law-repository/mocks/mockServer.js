/* In-browser stand-in for the Spring Boot API (used when VITE_USE_MOCK=true).
   Mirrors the behaviour the backend is expected to have: it records the edit history,
   the search log and the verifier name, and returns fresh copies of the data.
   Data resets on page reload. */
import { createSeed } from '@/subsystems/law-repository/mocks/seed'
import { PLANT_REGISTRY, plantNameSync } from '@/shared/mocks/plantRegistry'
import { sessionState, currentUserName } from '@/shared/auth/session'

const db = createSeed()
let seq = 100
const uid = p => `${p}${++seq}`
const now = () => new Date().toISOString()
const clone = x => JSON.parse(JSON.stringify(x))
const wait = (ms = 250) => new Promise(r => setTimeout(r, ms))

class MockError extends Error {}
async function respond (value, { ms, kind = 'read' } = {}) {
  await wait(ms)
  if (kind === 'write' && sessionState.simulate.saveError) throw new MockError('บันทึกไม่สำเร็จ (จำลอง)')
  if (kind === 'search' && sessionState.simulate.searchError) throw new MockError('ค้นหาไม่สำเร็จ (จำลอง)')
  return clone(value)
}

const lawOf = id => {
  const l = db.laws.find(x => x.id === id)
  if (!l) throw new MockError(`ไม่พบกฎหมาย ${id}`)
  return l
}
const currentVersion = l => l.versions.reduce((a, b) => (b.no > a.no ? b : a))
const topicName = id => db.topics.find(t => t.id === id)?.name || id

function logEdit (lawId, versionNo, type, detail, before, after) {
  db.edits.push({ id: uid('E'), lawId, versionNo, editedBy: currentUserName(), editedAt: now(), type, detail, before, after })
  const l = db.laws.find(x => x.id === lawId)
  if (l) l.updatedAt = now()
}

/* ---------------- read ---------------- */
export const listLaws = () => respond(db.laws.map(l => ({ ...l, plants: l.plants.map(p => ({ ...p, plantName: plantNameSync(p.plantId) })) })))
export const listTopics = () => respond(db.topics)
export const listSummaries = () => respond(db.summaries)
export const listVerifications = () => respond(db.verifications)
export const listEdits = () => respond(db.edits)
export const listMySearchLog = () => respond(db.searchLog)

/* ---------------- search ---------------- */
export function searchLaws (criteria, conditionLabels = []) {
  const q = criteria
  const kw = (q.keyword || '').trim().toLowerCase()
  if (!['keyword', 'lawName', 'plant', 'topicId', 'type', 'status'].some(k => String(q[k] || '').trim())) {
    return respond(null, { kind: 'search' }).then(() => { throw new MockError('กรุณาระบุเงื่อนไขการค้นหาอย่างน้อย 1 ข้อ เช่น คำสำคัญ ชื่อกฎหมาย ชื่อพืช หรือหัวข้อ') })
  }
  const scope = q.scope || { name: true, content: true, summary: true }
  const rows = db.laws.filter(l => {
    if (kw) {
      const hay = []
      if (scope.name) hay.push(l.name)
      if (scope.content) l.versions.forEach(v => hay.push(v.content))
      if (scope.summary) db.summaries.filter(s => s.lawId === l.id).forEach(s => s.sections.forEach(x => hay.push(`${x.title} ${x.body}`)))
      const inText = hay.join(' ').toLowerCase().includes(kw)
      const inTopic = scope.name && l.topicIds.some(t => topicName(t).toLowerCase().includes(kw))
      const inPlant = scope.name && l.plants.some(p => plantNameSync(p.plantId).includes(kw))
      if (!inText && !inTopic && !inPlant) return false
    }
    if (q.lawName && !l.name.toLowerCase().includes(q.lawName.trim().toLowerCase())) return false
    if (q.plant) {
      const p = q.plant.trim()
      if (!l.plants.some(x => plantNameSync(x.plantId).includes(p) || x.plantId.toLowerCase() === p.toLowerCase())) return false
    }
    if (q.topicId && !l.topicIds.includes(q.topicId)) return false
    if (q.type && l.type !== q.type) return false
    if (q.status && l.status !== q.status) return false
    return true
  })
  return respond(rows.map(l => l.id), { ms: 650, kind: 'search' }).then(ids => {
    db.searchLog.unshift({ at: now(), conditions: conditionLabels, resultCount: ids.length })
    return ids
  })
}

/* ---------------- law main data ---------------- */
export function createLaw (data) {
  const id = uid('L')
  const today = now().slice(0, 10)
  db.laws.push({
    id, name: data.name, type: data.type, status: data.status, source: data.source,
    sourceUrl: data.sourceUrl || 'https://example.org/demo-source/new', description: data.description,
    topicIds: [], plants: [], updatedAt: now(),
    versions: [{ no: 1, publishedOn: today, effectiveOn: today, previousNo: null, changeNote: 'ฉบับแรก (ยังไม่มีเนื้อหา)', content: '(ยังไม่ได้บันทึกเนื้อหากฎหมายฉบับเต็ม)', updatedAt: now() }]
  })
  logEdit(id, 1, 'เพิ่มกฎหมาย', `เพิ่ม ${data.name}`, '–', 'เพิ่มข้อมูลหลัก')
  return respond({ id }, { kind: 'write' })
}

export function updateLaw (id, data) {
  return respond(null, { kind: 'write' }).then(() => {
    const l = lawOf(id)
    const labels = { name: 'ชื่อ', type: 'ประเภท', status: 'สถานะ', source: 'แหล่งที่มา' }
    const changed = Object.keys(labels).filter(k => l[k] !== data[k])
    Object.assign(l, { name: data.name, type: data.type, status: data.status, source: data.source, sourceUrl: data.sourceUrl || l.sourceUrl, description: data.description })
    logEdit(id, null, 'แก้ไขข้อมูลหลัก', changed.length ? 'แก้ไข ' + changed.map(k => labels[k]).join(', ') : 'แก้ไขรายละเอียด', 'ข้อมูลเดิม', 'ข้อมูลที่บันทึกใหม่')
    return { id }
  })
}

/* ---------------- versions ---------------- */
export function saveVersionContent (id, no, { publishedOn, effectiveOn, content }) {
  return respond(null, { kind: 'write' }).then(() => {
    const v = lawOf(id).versions.find(x => x.no === no)
    const before = v.content.slice(0, 80) + '…'
    Object.assign(v, { publishedOn, effectiveOn, content, updatedAt: now() })
    logEdit(id, no, 'แก้ไขเนื้อหา', 'บันทึกเนื้อหาฉบับเต็มและวันที่', before, content.slice(0, 80) + '…')
  })
}

/* ---------------- summary (FR6) ---------------- */
export function saveSummary (id, no, { sections }) {
  return respond(null, { kind: 'write' }).then(() => {
    lawOf(id).versions.find(x => x.no === no) || (() => { throw new MockError(`ไม่พบฉบับที่ ${no} ของกฎหมายนี้`) })()
    const old = db.summaries.find(s => s.lawId === id && s.versionNo === no)
    const next = { lawId: id, versionNo: no, updatedAt: now(), sections: sections.map(s => ({ title: s.title, body: s.body })) }
    if (old) Object.assign(old, next); else db.summaries.push(next)
    logEdit(id, no, 'แก้ไขสรุป', `${old ? 'แก้ไขสรุป' : 'เพิ่มสรุป'} ${next.sections.length} หัวข้อ`, old ? `${old.sections.length} หัวข้อ` : '–', `${next.sections.length} หัวข้อ`)
  })
}

export function editVersionMinor (id, no, { publishedOn, effectiveOn, content, changeNote }) {
  return respond(null, { kind: 'write' }).then(() => {
    const v = lawOf(id).versions.find(x => x.no === no)
    Object.assign(v, { publishedOn, effectiveOn, content, updatedAt: now() })
    logEdit(id, no, 'แก้ไขเล็กน้อย', changeNote, 'เนื้อหาก่อนแก้ไข', 'เนื้อหาหลังแก้ไข')
  })
}

export function createVersion (id, { publishedOn, effectiveOn, content, changeNote }) {
  return respond(null, { kind: 'write' }).then(() => {
    const l = lawOf(id)
    const cur = currentVersion(l)
    const no = cur.no + 1
    l.versions.push({ no, publishedOn, effectiveOn, previousNo: cur.no, changeNote, content, updatedAt: now() })
    logEdit(id, no, 'สร้างเวอร์ชันใหม่', `สร้างฉบับที่ ${no} ต่อจากฉบับที่ ${cur.no}: ${changeNote}`, `ฉบับที่ ${cur.no} เป็นฉบับปัจจุบัน`, `ฉบับที่ ${no} เป็นฉบับปัจจุบัน`)
    return { no }
  })
}

/* ---------------- topics ---------------- */
export function createTopic (name) {
  return respond(null, { kind: 'write' }).then(() => {
    if (db.topics.some(t => t.name === name)) throw new MockError('มีหัวข้อชื่อนี้แล้ว')
    const id = uid('T')
    db.topics.push({ id, name })
    return { id }
  })
}
export function renameTopic (topicId, name) {
  return respond(null, { kind: 'write' }).then(() => {
    if (db.topics.some(t => t.name === name && t.id !== topicId)) throw new MockError('มีหัวข้อชื่อนี้แล้ว')
    db.topics.find(t => t.id === topicId).name = name
  })
}
export function linkTopic (lawId, topicId) {
  return respond(null, { kind: 'write' }).then(() => {
    const l = lawOf(lawId)
    if (!l.topicIds.includes(topicId)) l.topicIds.push(topicId)
    logEdit(lawId, null, 'แก้ไขข้อมูลหลัก', `เชื่อมโยงกับหัวข้อ “${topicName(topicId)}”`, '–', topicName(topicId))
  })
}
export function unlinkTopic (lawId, topicId) {
  return respond(null, { kind: 'write' }).then(() => {
    const l = lawOf(lawId)
    l.topicIds = l.topicIds.filter(x => x !== topicId)
    const n = topicName(topicId)
    logEdit(lawId, null, 'แก้ไขข้อมูลหลัก', `นำออกจากหัวข้อ “${n}”`, `หัวข้อรวม “${n}”`, `ไม่มีหัวข้อ “${n}”`)
  })
}

/* ---------------- plant links (plantId lookup: src/shared/mocks/plantRegistry.js) ---------------- */
export function linkPlant (lawId, plantId, relation) {
  return respond(null, { kind: 'write' }).then(() => {
    if (!PLANT_REGISTRY[plantId]) throw new MockError('ไม่พบ plantId นี้ในทะเบียนพืช')
    const l = lawOf(lawId)
    if (l.plants.some(x => x.plantId === plantId)) throw new MockError('plantId นี้เชื่อมโยงกับกฎหมายนี้อยู่แล้ว')
    l.plants.push({ plantId, relation })
    logEdit(lawId, null, 'เชื่อมโยงพืช', `เพิ่มการเชื่อมโยง plantId ${plantId}`, '–', `${plantId} · ${relation}`)
  })
}
export function unlinkPlant (lawId, plantId) {
  return respond(null, { kind: 'write' }).then(() => {
    const l = lawOf(lawId)
    l.plants = l.plants.filter(x => x.plantId !== plantId)
    logEdit(lawId, null, 'เชื่อมโยงพืช', `ยกเลิกการเชื่อมโยง ${plantId}`, plantId, '–')
  })
}

/* ---------------- verification ---------------- */
export function recordVerification ({ lawId, target, versionNo, result, note }) {
  return respond(null, { kind: 'write' }).then(() => {
    db.verifications.push({ id: uid('V'), lawId, target, versionNo: target === 'main' ? null : versionNo, result, note, verifiedBy: currentUserName(), verifiedAt: now() })
  })
}

/* ---------------- import from สำนักงานคณะกรรมการกฤษฎีกา ----------------
   Needs the backend (the browser cannot call searchlaw.ocs.go.th): the demo data has no outside laws. */
const NEEDS_BACKEND = 'การนำเข้ากฎหมายจากเว็บไซต์กฤษฎีกาใช้ได้เมื่อเชื่อมต่อ backend (ตั้ง VITE_LAW_USE_MOCK=false)'
export const searchOcs = () => respond(null, { kind: 'search' }).then(() => { throw new MockError(NEEDS_BACKEND) })
export const previewOcs = () => respond(null).then(() => { throw new MockError(NEEDS_BACKEND) })
export const importOcs = () => respond(null, { kind: 'write' }).then(() => { throw new MockError(NEEDS_BACKEND) })
