// Admin smoke test of ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม (U8–U13). Paste into the browser console, or fetch + eval.
// Needs demo login: VITE_DEMO_LOGIN=true in frontend/.env.local. Uses the demo data (resets on page reload).
// DEMO DATA ONLY: it creates a requirement, publishes a new version of R1 and discards a draft of R2, so with the backend
// it would change the real published requirements. It stops when this system uses the backend. To run it, start the
// frontend with the demo data, e.g. a file .env.demo.local holding VITE_PLANT_CHECK_USE_MOCK=true and `npm run dev -- --mode demo`.
// Flow: dashboard → new requirement → relations → documents → references → effective date → review → publish
//       → a farmer's check finds it · edit a published requirement through a draft · discard · not-found · blocked publish.
(async () => {
  const { PLANT_CHECK_USE_MOCK } = await import('/src/subsystems/plant-activity/services/plantCheckApi.js')
  if (!PLANT_CHECK_USE_MOCK) {
    window.__ADMIN = { skipped: 'ระบบนี้ใช้ backend อยู่ ชุดทดสอบนี้แก้ข้อกำหนด จึงรันได้กับข้อมูลจำลองเท่านั้น (VITE_PLANT_CHECK_USE_MOCK=true)' }
    console.warn(window.__ADMIN.skipped); return
  }
  const app = document.querySelector('#root').__vue_app__; const router = app.config.globalProperties.$router
  const wait = ms => new Promise(r => setTimeout(r, ms)); const $ = s => document.querySelector(s); const $$ = s => [...document.querySelectorAll(s)]
  const txt = e => (e?.innerText || '').replace(/\s+/g, ' ').trim()
  const errs = []; const oe = console.error, ow = console.warn
  console.error = (...a) => { errs.push(a.map(String).join(' ').slice(0, 160)); oe(...a) }; console.warn = (...a) => { errs.push('W:' + a.map(String).join(' ').slice(0, 160)); ow(...a) }
  const setVal = (el, v) => { el.value = v; el.dispatchEvent(new Event(el.tagName === 'SELECT' ? 'change' : 'input')); if (el.tagName === 'SELECT') el.dispatchEvent(new Event('input')) }
  const byId = (id, v) => setVal(document.getElementById(id), v)
  const btn = t => $$('button, a.btn').find(b => txt(b).includes(t) && !b.disabled)
  const click = async (t, ms = 700) => { const b = btn(t); if (!b) throw new Error('no button: ' + t); b.click(); await wait(ms) }
  const confirmOk = async () => { await wait(150); $('.modal .btn-primary, .modal .btn-danger').click(); await wait(800) }
  const checkLabel = (root, t) => { const l = [...root.querySelectorAll('label.check')].find(x => txt(x).includes(t)); l.querySelector('input').click() }
  const toastText = () => $$('.toast').map(txt).join(' | ')
  const go = async (to, ms = 900) => { await router.push(to); await wait(ms) }
  const setRole = async r => { const s = $('#role'); s.value = r; s.dispatchEvent(new Event('change')); await wait(300) }
  if (router.currentRoute.value.name === 'login') {
    const fill = (id, v) => { const e = document.getElementById(id); e.value = v; e.dispatchEvent(new Event('input')) }
    fill('username', 'admin'); fill('password', 'demo')
    document.querySelector('.login-form').dispatchEvent(new Event('submit', { cancelable: true })); await wait(1600)
  }
  const R = { problems: [] }
  const expect = (k, cond, got) => { R[k] = got; if (!cond) R.problems.push(`${k}: ${JSON.stringify(got)}`) }
  const today = new Date().toISOString().slice(0, 10)

  await setRole('Admin')
  // dashboard
  await go('/plant', 1200)
  const stats = $$('.pa-stat .n').map(txt)
  expect('dashboard', stats.length === 5 && $$('[aria-labelledby=h-pa-missing] tbody tr').length > 0 && $$('[aria-labelledby=h-pa-latest] tbody tr').length > 0, stats.join(','))
  // list + filter
  await go({ name: 'plant.requirements', query: { state: 'scheduled' } })
  expect('listScheduled', $$('tbody tr').length === 1 && txt($('tbody tr')).includes('PR-009'), $$('tbody tr').map(r => txt(r).slice(0, 30)))

  // U8 new requirement: empty submit → errors, then fill
  await go({ name: 'plant.requirement-form' })
  await click('เพิ่มข้อกำหนด', 300)
  const formErrs = $$('.errmsg').length
  byId('rq-title', 'การขายเมล็ดพันธุ์อ้อย (ทดสอบ)'); byId('rq-permit', 'required'); byId('rq-cond', 'ต้องขออนุญาตก่อนจำหน่าย (ทดสอบ)')
  await click('เพิ่มข้อกำหนด', 1200)
  const newId = router.currentRoute.value.query.id
  expect('create', formErrs >= 3 && router.currentRoute.value.name === 'plant.relations' && !!newId, { formErrs, route: router.currentRoute.value.fullPath, toast: toastText() })

  // U9 relations (draft): empty save → error; add sugarcane + sell
  await click('บันทึกความสัมพันธ์', 300)
  const relEmpty = txt($('.rel-err'))
  await click('เพิ่มชนิดพืช', 300)
  byId('rel-plant-0', 'PLT-000720'); await wait(400)
  checkLabel($('.rel-row'), 'ขาย')
  await click('บันทึกความสัมพันธ์', 900)
  expect('relations', relEmpty.includes('อย่างน้อย 1') && toastText().includes('บันทึกความสัมพันธ์'), { relEmpty, toast: toastText() })

  // U10 documents
  await go({ name: 'plant.documents', query: { id: newId } })
  await click('เพิ่มเอกสาร', 300); byId('doc-name-0', 'หนังสืออนุญาต (ทดสอบ)')
  await click('เพิ่มเอกสาร', 300); byId('doc-name-1', 'หนังสืออนุญาต (ทดสอบ)')
  await click('บันทึกรายการเอกสาร', 300)
  const dupErr = txt($('.has-err .errmsg'))
  byId('doc-name-1', 'สำเนาบัตรประชาชน (ทดสอบ)'); await click('ลง', 200)
  await click('บันทึกรายการเอกสาร', 900)
  expect('documents', dupErr.includes('ซ้ำ') && toastText().includes('2 รายการ'), { dupErr, toast: toastText() })

  // U11 references: add an external one, then bind it
  await go({ name: 'plant.references' })
  await click('เพิ่มแหล่งอ้างอิง', 300)
  await click('แหล่งภายนอก', 200)
  byId('ref-title', 'ประกาศทดสอบ (ลิงก์ตัวอย่าง)'); byId('ref-url', 'ไม่ใช่ลิงก์')
  await click('บันทึก', 300); const urlErr = txt($('.has-err .errmsg'))
  byId('ref-url', 'https://example.org/test'); await click('บันทึก', 1000)
  const refRows = $$('tbody tr').length
  await go({ name: 'plant.references', query: { tab: 'bind', id: newId } }, 1100)
  checkLabel(document, 'ประกาศทดสอบ'); await click('บันทึกแหล่งอ้างอิง', 900)
  expect('references', urlErr.includes('http') && refRows === 6 && toastText().includes('1 รายการ'), { urlErr, refRows, toast: toastText() })

  // U13 blocked: no effective date yet
  await go({ name: 'plant.publish', query: { id: newId } }, 1200)
  const blocked = btn('ยืนยันการตรวจทานฉบับที่') || btn('เผยแพร่ฉบับที่') ? 'enabled' : 'disabled'
  const blockedMsg = txt($('.banner.err'))
  // U12 effective date
  await go({ name: 'plant.versions', query: { id: newId } }, 1100)
  byId('ver-eff', today); await click('บันทึกวันที่มีผล', 900)
  expect('effectiveDate', blocked === 'disabled' && blockedMsg.includes('วันที่มีผล') && toastText().includes('บันทึกวันที่มีผล'), { blocked, blockedMsg: blockedMsg.slice(0, 80) })
  // U13 publish
  await go({ name: 'plant.publish', query: { id: newId } }, 1200)
  const changes = txt($$('[aria-labelledby=h-pub-check] p').find(x => txt(x).includes('เปลี่ยนจาก')))
  const publishBeforeReview = !!btn('เผยแพร่ฉบับที่ 1')
  await click('ยืนยันการตรวจทานฉบับที่ 1', 300); await confirmOk()
  const reviewedState = txt($('[aria-labelledby=h-pub-check]')).includes('ตรวจทานแล้ว เผยแพร่ได้')
  expect('review', !publishBeforeReview && reviewedState && toastText().includes('ตรวจทาน'), { publishBeforeReview, reviewedState, toast: toastText().slice(0, 120) })
  await click('เผยแพร่ฉบับที่ 1', 300); await confirmOk()
  expect('publish', txt($('.banner.ok')).includes('ฉบับที่ 1') && txt($('.banner.ok')).includes('ใช้ตรวจสอบอยู่'), { changes, banner: txt($('.banner.ok')).slice(0, 120) })
  await go({ name: 'plant.requirement-form', params: { id: newId } })
  const lockText = $$('.banner.warn').map(txt).find(t => t.includes('แก้ไขโดยตรงไม่ได้')) || ''
  expect('publishedLocked', !!lockText && !document.getElementById('rq-title'), lockText.slice(0, 60))

  // edit a published requirement (R1) through a draft, then publish it
  await go({ name: 'plant.requirement-form', params: { id: 'R1' } })
  const n1 = (txt(btn('สร้างร่างฉบับที่')).match(/สร้างร่างฉบับที่ (\d+)/) || [])[1] || '2' // 2 on fresh demo data; higher when the database kept earlier runs
  await click(`สร้างร่างฉบับที่ ${n1}`, 900)
  byId('rq-title', 'การเก็บเมล็ดพันธุ์ข้าวไว้ปลูกเอง (ตัวอย่าง ปรับปรุง)'); byId('rq-eff', today)
  await click('บันทึกร่าง', 1100)
  const detailSel = $('#rd-ver')?.selectedOptions[0]?.textContent
  await go({ name: 'plant.publish', query: { id: 'R1' } }, 1200)
  const r1changes = $$('[aria-labelledby=h-pub-check] .tag').map(txt)
  await click(`ยืนยันการตรวจทานฉบับที่ ${n1}`, 300); await confirmOk()
  // an edit after the review sends the draft back to draft: it must be reviewed again
  await go({ name: 'plant.requirement-form', params: { id: 'R1' } })
  byId('rq-title', 'การเก็บเมล็ดพันธุ์ข้าวไว้ปลูกเอง (ตัวอย่าง ปรับปรุงอีกครั้ง)'); await click('บันทึกร่าง', 1100)
  await go({ name: 'plant.publish', query: { id: 'R1' } }, 1200)
  const backToDraft = !btn(`เผยแพร่ฉบับที่ ${n1}`) && !!btn(`ยืนยันการตรวจทานฉบับที่ ${n1}`)
  expect('editAfterReview', backToDraft, { backToDraft })
  await click(`ยืนยันการตรวจทานฉบับที่ ${n1}`, 300); await confirmOk()
  await click(`เผยแพร่ฉบับที่ ${n1}`, 300); await confirmOk()
  await go({ name: 'plant.versions', query: { id: 'R1' } }, 1100)
  const r1states = $$('.tl-item').map(li => txt(li.querySelector('.row')))
  expect('editViaDraft', detailSel?.includes('ร่าง') && r1changes.join().includes('ชื่อข้อกำหนด') && r1states[0].includes('ใช้ตรวจสอบอยู่') && r1states[1].includes('ถูกแทนที่'), { detailSel, r1changes, r1states })

  // discard the draft of R2 (v3 in the demo data; made first when an earlier run already discarded it)
  await go({ name: 'plant.versions', query: { id: 'R2' } }, 1100)
  if (!btn('ยกเลิกร่างนี้')) { await click('สร้างร่างฉบับที่', 900); await go({ name: 'plant.versions', query: { id: 'R2' } }, 1100) }
  const n2 = (txt(btn('ยกเลิกร่างนี้')?.closest('.tl-item')).match(/ฉบับที่ (\d+)/) || [])[1] || '3'
  await click('ยกเลิกร่างนี้', 300); await confirmOk()
  expect('discard', !$$('.tl-item').some(li => txt(li).includes(`ฉบับที่ ${n2}`)) && !!btn(`สร้างร่างฉบับที่ ${n2}`), $$('.tl-item').map(li => txt(li.querySelector('.row'))))

  // not found + farmer sees the new requirement
  await go({ name: 'plant.requirement', params: { id: 'R999' } })
  expect('notFound', txt($('.state')).includes('ไม่พบข้อมูลข้อกำหนด'), txt($('.state')).slice(0, 60))
  await setRole('Farmer'); await go('/plant/check', 1200)
  if (btn('ตรวจสอบรายการใหม่')) await click('ตรวจสอบรายการใหม่', 500)
  $$('input[type=radio]').find(i => i.value === 'PLT-000720').click(); await wait(150)
  $$('input[type=radio]').find(i => i.value === 'sell').click(); await wait(150)
  await click('ถัดไป', 1800)
  const farmerResult = txt($('.verdict')).slice(0, 60) + ' / ' + $$('.req-item h3').map(txt).join(', ')
  expect('farmerSeesIt', farmerResult.includes('ต้องขออนุญาต') && farmerResult.includes('อ้อย (ทดสอบ)'), farmerResult)
  await setRole('Admin'); await go('/plant')

  R.errors = errs; console.error = oe; console.warn = ow
  window.__ADMIN = R
  console.log(JSON.stringify(R, null, 1))
})()
