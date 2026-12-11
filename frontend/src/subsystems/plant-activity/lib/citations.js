/* Citations in a requirement summary ("… (พ.ร.บ.พันธุ์พืช พ.ศ. 2518 มาตรา 14 วรรคหนึ่ง)").
   A "มาตรา N" mention becomes a link only when one of the requirement's law references carries the stored wording of
   that section (sent by the backend as references[].sections). Nothing here makes up law text. Plain JS, no imports,
   so it can be tested with `node --test`. */

const SUFFIX = 'ทวิ|ตรี|จัตวา|เบญจ|ฉ|สัตต|อัฏฐ|นว|ทศ'
const CITED = new RegExp(`มาตรา\\s*([0-9๐-๙]+)(?:\\s+(${SUFFIX})(?![ก-๙]))?`, 'g')

/** "๑๔" → "14" */
export const arabic = s => String(s).replace(/[๐-๙]/g, c => String(c.charCodeAt(0) - 0x0E50))

/** The key of a mention: "14", "15 ทวิ" (same keys as the backend's LawSections.cited). */
export const sectionKey = (num, suffix) => arabic(num) + (suffix ? ` ${suffix}` : '')

/** key → [{ key, label, text, lawName, lawId }] from the requirement's law references (only sections with stored text). */
export function sectionIndex (references = []) {
  const index = new Map()
  for (const ref of references || []) {
    if (ref?.kind !== 'law') continue
    for (const s of ref.sections || []) {
      if (!s?.key || !s.text) continue
      const list = index.get(s.key) || []
      if (!list.some(x => x.lawId === ref.lawId && x.text === s.text)) {
        list.push({ key: s.key, label: s.label || `มาตรา ${s.key}`, text: s.text, lawName: ref.law?.name || ref.title, lawId: ref.lawId })
      }
      index.set(s.key, list)
    }
  }
  return index
}

/** One paragraph → [{ text }] and [{ text, key }] parts (key = a section that has stored wording). */
export function splitCitations (paragraph, index) {
  const text = String(paragraph ?? '')
  const parts = []
  let last = 0
  for (const m of text.matchAll(CITED)) {
    const key = sectionKey(m[1], m[2])
    if (!index?.has(key)) continue
    if (m.index > last) parts.push({ text: text.slice(last, m.index) })
    parts.push({ text: m[0], key })
    last = m.index + m[0].length
  }
  if (last < text.length || !parts.length) parts.push({ text: text.slice(last) })
  return parts
}

/** The summary as paragraphs (one per line), each split into parts. Empty lines are dropped. */
export const paragraphs = (conditions, index) =>
  String(conditions ?? '').split('\n').map(p => p.trim()).filter(Boolean).map(p => splitCitations(p, index))

/** Host of a link, to show which office a source comes from ("www.doa.go.th" → "doa.go.th"). Empty when not a URL. */
export function hostOf (url) {
  try { return new URL(url).hostname.replace(/^www\./, '') } catch { return '' }
}

/** Thai government domains (.go.th) and the Royal Gazette site. */
export const isGovernmentHost = host => /(^|\.)go\.th$/.test(host || '')

/** The newest date on which the wording of a cited law took effect (ISO yyyy-mm-dd), from the law references that carry
 *  the law's current version. Null when no cited law has one (for example only external notices are cited). */
export function latestEffectiveOn (references) {
  const dates = (references || []).map(r => r?.law?.effectiveOn).filter(d => typeof d === 'string' && /^\d{4}-\d{2}-\d{2}/.test(d))
  return dates.length ? dates.sort().at(-1) : null
}

/** True when the text of a cited law was taken from a government source: the law names its source and its source link
 *  is on a Thai government site (the Office of the Council of State, searchlaw.ocs.go.th). */
export const isOfficialText = law => !!law?.source && isGovernmentHost(hostOf(law.sourceUrl))

/** term → [{ term, meaning, lawName, lawId, section }] from the backend's item.terms: words the cited laws define in
 *  their definitions section, with the law's own meaning. Entries without a meaning are left out. */
export function termIndex (terms = []) {
  const index = new Map()
  for (const t of terms || []) {
    if (!t?.term || !t.meaning) continue
    const list = index.get(t.term) || []
    if (!list.some(x => x.lawId === t.lawId)) list.push(t)
    index.set(t.term, list)
  }
  return index
}

/** Marks the first place each defined term is used, across all paragraphs, longest term first (so "พันธุ์พืช" wins over
 *  "พืช"). Section links are left as they are. Returns new paragraphs; parts with a term get { text, term }. */
export function markTerms (paras, index) {
  if (!index?.size) return paras
  const terms = [...index.keys()].sort((a, b) => b.length - a.length)
  const used = new Set()
  return paras.map(parts => {
    let depth = 0 // parentheses may open in one text part and close after a section link
    return parts.flatMap(part => {
      if (part.key) return [part]
      const out = []
      for (const c of protectedChunks(part.text, depth)) {
        depth = c.depth
        if (c.locked) out.push({ text: c.text })
        else out.push(...splitTerm(c.text, terms, used))
      }
      return out
    })
  })
}

/** Law names ("พ.ร.บ.คุ้มครองพันธุ์พืช พ.ศ. 2542") are names, not uses of a word: their terms are not marked. */
const LAW_NAME = /(?:พ\.ร\.บ\.|พระราชบัญญัติ|พระราชกำหนด|พ\.ร\.ก\.|กฎกระทรวง|ประกาศ|ระเบียบ)[^()\n]*?พ\.ศ\.\s*[0-9๐-๙]{4}/g

/** Splits a text into chunks that may hold marked terms and chunks that may not: text in parentheses (usually a
 *  citation) and law names. `depth` is the parenthesis depth at the start; each chunk carries the depth after it. */
export function protectedChunks (text, depth = 0) {
  const locked = new Array(text.length).fill(false)
  for (const m of text.matchAll(LAW_NAME)) for (let i = m.index; i < m.index + m[0].length; i++) locked[i] = true
  const depths = []
  let d = depth
  for (let i = 0; i < text.length; i++) {
    const ch = text[i]
    if (ch === '(') d++
    if (d > 0) locked[i] = true
    if (ch === ')' && d > 0) d--
    depths.push(d)
  }
  const chunks = []
  for (let i = 0; i < text.length;) {
    let j = i
    while (j < text.length && locked[j] === locked[i]) j++
    chunks.push({ text: text.slice(i, j), locked: locked[i], depth: depths[j - 1] })
    i = j
  }
  return chunks
}

function splitTerm (text, terms, used) {
  for (const term of terms) {
    if (used.has(term)) continue
    const at = text.indexOf(term)
    if (at < 0) continue
    used.add(term)
    const out = at > 0 ? splitTerm(text.slice(0, at), terms, used) : []
    out.push({ text: term, term })
    const rest = text.slice(at + term.length)
    if (rest) out.push(...splitTerm(rest, terms, used))
    return out
  }
  return text ? [{ text }] : []
}
