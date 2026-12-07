// node --test tests/unit  (Node's own test runner, no extra packages)
import test from 'node:test'
import assert from 'node:assert/strict'
import { arabic, sectionKey, sectionIndex, splitCitations, paragraphs, hostOf, isGovernmentHost } from '../../src/subsystems/plant-activity/lib/citations.js'

const refs = [
  { kind: 'law', lawId: 'L10', title: 'พ.ร.บ.พันธุ์พืช มาตรา 12 และมาตรา 14', law: { name: 'พระราชบัญญัติพันธุ์พืช พ.ศ. 2518' },
    sections: [{ key: '12', label: 'มาตรา 12', text: 'มาตรา ๑๒ ...' }, { key: '14', label: 'มาตรา 14', text: 'มาตรา ๑๔ ห้ามมิให้...' }] },
  { kind: 'law', lawId: 'L16', title: 'พ.ร.บ.กักพืช', sections: [{ key: '15 ทวิ', text: 'มาตรา ๑๕ ทวิ ...' }, { key: '99', text: '' }] },
  { kind: 'external', title: 'รายชื่อ', url: 'https://www.doa.go.th/x.pdf', sections: [{ key: '1', text: 'should be ignored' }] },
  null
]

test('digits and keys', () => {
  assert.equal(arabic('๑๔'), '14')
  assert.equal(sectionKey('๑๕', 'ทวิ'), '15 ทวิ')
  assert.equal(sectionKey('15'), '15')
})

test('index keeps only law references with stored wording', () => {
  const idx = sectionIndex(refs)
  assert.deepEqual([...idx.keys()], ['12', '14', '15 ทวิ'])
  assert.equal(idx.get('14')[0].lawName, 'พระราชบัญญัติพันธุ์พืช พ.ศ. 2518')
  assert.equal(idx.get('15 ทวิ')[0].lawName, 'พ.ร.บ.กักพืช', 'falls back to the reference title')
  assert.equal(sectionIndex(undefined).size, 0)
})

test('links only sections that have wording, the rest stays text', () => {
  const idx = sectionIndex(refs)
  const parts = splitCitations('ต้องได้รับใบอนุญาต (พ.ร.บ.พันธุ์พืช พ.ศ. 2518 มาตรา 14 วรรคหนึ่ง) และมาตรา 99 กับมาตรา ๑๒', idx)
  assert.deepEqual(parts.filter(p => p.key).map(p => [p.text, p.key]), [['มาตรา 14', '14'], ['มาตรา ๑๒', '12']])
  assert.equal(parts.map(p => p.text).join(''), 'ต้องได้รับใบอนุญาต (พ.ร.บ.พันธุ์พืช พ.ศ. 2518 มาตรา 14 วรรคหนึ่ง) และมาตรา 99 กับมาตรา ๑๒', 'no text lost')
})

test('suffix sections are matched as a whole and not confused with the plain number', () => {
  const idx = sectionIndex(refs)
  assert.deepEqual(splitCitations('ต้องมีใบรับรอง (มาตรา 15 ทวิ)', idx).filter(p => p.key).map(p => p.key), ['15 ทวิ'])
  assert.deepEqual(splitCitations('ค่าตรวจ (มาตรา 15)', idx).filter(p => p.key), [], 'มาตรา 15 has no wording here')
  assert.deepEqual(splitCitations('มาตรา 140 ไม่ใช่มาตรา 14', idx).filter(p => p.key).map(p => p.text), ['มาตรา 14'])
})

test('paragraphs and empty input', () => {
  const idx = sectionIndex(refs)
  assert.equal(paragraphs('บรรทัด 1\n\n  บรรทัด 2 มาตรา 12 ', idx).length, 2)
  assert.deepEqual(paragraphs(null, idx), [])
  assert.deepEqual(splitCitations('', idx), [{ text: '' }])
  assert.deepEqual(splitCitations('ไม่มีการอ้างอิง', new Map()), [{ text: 'ไม่มีการอ้างอิง' }])
})

test('source hosts', () => {
  assert.equal(hostOf('https://www.doa.go.th/ard/x.pdf'), 'doa.go.th')
  assert.equal(hostOf('not a url'), '')
  assert.ok(isGovernmentHost('doa.go.th'))
  assert.ok(isGovernmentHost('searchlaw.ocs.go.th'))
  assert.ok(!isGovernmentHost('example.org'))
  assert.ok(!isGovernmentHost('fakego.th'))
})

test('newest effective date of the cited laws', async () => {
  const { latestEffectiveOn } = await import('../../src/subsystems/plant-activity/lib/citations.js')
  assert.equal(latestEffectiveOn([{ law: { effectiveOn: '2017-02-12' } }, { law: { effectiveOn: '2023-06-22' } }, { kind: 'external' }]), '2023-06-22')
  assert.equal(latestEffectiveOn([{ kind: 'external', url: 'https://www.doa.go.th/x.pdf' }]), null)
  assert.equal(latestEffectiveOn([{ law: { effectiveOn: '' } }, null]), null)
  assert.equal(latestEffectiveOn(undefined), null)
})

test('law text from a government source', async () => {
  const { isOfficialText } = await import('../../src/subsystems/plant-activity/lib/citations.js')
  const ocs = 'https://searchlaw.ocs.go.th/council-of-state/#/public/doc/abc'
  assert.equal(isOfficialText({ source: 'สำนักงานคณะกรรมการกฤษฎีกา (searchlaw.ocs.go.th)', sourceUrl: ocs }), true)
  assert.equal(isOfficialText({ source: 'เว็บไซต์ทั่วไป', sourceUrl: 'https://example.com/law' }), false)
  assert.equal(isOfficialText({ source: '', sourceUrl: ocs }), false)
  assert.equal(isOfficialText({ source: 'x', sourceUrl: 'https://evil.com/?go.th' }), false)
  assert.equal(isOfficialText(null), false)
})

test('defined terms: first use only, longest first, section links untouched', async () => {
  const { termIndex, markTerms, paragraphs, sectionIndex: si } = await import('../../src/subsystems/plant-activity/lib/citations.js')
  const idx = termIndex([
    { term: 'พืช', meaning: 'สิ่งมีชีวิตในอาณาจักรพืช', lawId: 'L9', lawName: 'พ.ร.บ.คุ้มครองพันธุ์พืช', section: 'มาตรา 3' },
    { term: 'ส่วนขยายพันธุ์', meaning: 'ส่วนของพืชที่ทำให้เกิดต้นใหม่ได้', lawId: 'L9', section: 'มาตรา 3' },
    { term: 'ว่าง', meaning: '' }
  ])
  assert.deepEqual([...idx.keys()], ['พืช', 'ส่วนขยายพันธุ์'], 'a term without a meaning is left out')
  const refs = [{ kind: 'law', lawId: 'L9', sections: [{ key: '33', text: 'มาตรา ๓๓ ...' }] }]
  const paras = markTerms(paragraphs('ขายส่วนขยายพันธุ์ของพืช ตามมาตรา 33\nพืชอื่นและส่วนขยายพันธุ์', si(refs)), idx)
  const flat = paras.map(p => p.map(x => x.term ? `[${x.text}]` : x.key ? `{${x.text}}` : x.text).join(''))
  assert.deepEqual(flat, ['ขาย[ส่วนขยายพันธุ์]ของ[พืช] ตาม{มาตรา 33}', 'พืชอื่นและส่วนขยายพันธุ์'])
  assert.equal(paras, paras)
  const none = paragraphs('ข้อความ', new Map())
  assert.equal(markTerms(none, new Map()), none)
})

test('terms inside law names and parentheses are not marked', async () => {
  const { termIndex, markTerms, paragraphs } = await import('../../src/subsystems/plant-activity/lib/citations.js')
  const idx = termIndex([{ term: 'พันธุ์พืช', meaning: 'm', lawId: 'L9' }, { term: 'พืช', meaning: 'p', lawId: 'L9' }])
  const marked = ps => ps.flat().filter(x => x.term).map(x => x.text)
  const a = markTerms(paragraphs('ตาม พ.ร.บ.คุ้มครองพันธุ์พืช พ.ศ. 2542 ต้องขอพันธุ์พืชก่อน', new Map()), idx)
  assert.deepEqual(marked(a), ['พันธุ์พืช'])
  assert.equal(a[0].map(x => x.text).join(''), 'ตาม พ.ร.บ.คุ้มครองพันธุ์พืช พ.ศ. 2542 ต้องขอพันธุ์พืชก่อน')
  const b = markTerms(paragraphs('ห้ามขาย (ตามกฎหมายพืช) แต่ปลูกพืชได้', new Map()), idx)
  assert.deepEqual(marked(b), ['พืช'])
  assert.ok(b[0].some(x => !x.term && x.text === '(ตามกฎหมายพืช)'))
})
