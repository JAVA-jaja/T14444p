// Farmer flows of ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม (paste into the browser console on a fresh page, or fetch + eval).
// Works with the demo data (VITE_PLANT_CHECK_USE_MOCK=true) and with the backend. With the backend it checks the published
// requirements R1–R6 (F.problems lists what differs) and SAVES 2 check records for the demo farmer (delete them afterwards
// if the database should stay clean). Result: window.__FARMER.
(async () => {
  const app = document.querySelector('#root').__vue_app__; const router = app.config.globalProperties.$router
  const wait = ms => new Promise(r => setTimeout(r, ms)); const $ = s => document.querySelector(s); const $$ = s => [...document.querySelectorAll(s)]
  const errs = []; const oe = console.error, ow = console.warn
  console.error = (...a) => { errs.push(a.map(String).join(' ').slice(0, 160)); oe(...a) }; console.warn = (...a) => { errs.push('W:' + a.map(String).join(' ').slice(0, 160)); ow(...a) }
  let printCalls = 0; const realPrint = window.print; window.print = () => { printCalls++ }
  const setRole = async r => { const s = $('#role'); s.value = r; s.dispatchEvent(new Event('change')); await wait(600) } // the backend needs time to reload data for the new role
  // Sign in first when the app shows the login page. Needs demo login: VITE_DEMO_LOGIN=true in frontend/.env.local.
  if (router.currentRoute.value.name === 'login') {
    const fill = (id, v) => { const e = document.getElementById(id); e.value = v; e.dispatchEvent(new Event('input')) }
    fill('username', 'admin'); fill('password', 'demo')
    document.querySelector('.login-form').dispatchEvent(new Event('submit', { cancelable: true })); await wait(1600)
  }
  const pick = (name, value) => { const i = $(`input[name="${name}"][value="${value}"]`); i.click() }
  const sel = (id, v) => { const e = $('#' + id); e.value = v; e.dispatchEvent(new Event('change')) }
  // Destination country: searchable picker (CountryPicker) — type the code, then click the option that ends with "· CODE".
  const pickCountry = async code => {
    const e = $('#pc-country'); e.focus(); e.value = code; e.dispatchEvent(new Event('input')); await wait(80)
    $$('#pc-country-list [role=option]').find(o => o.textContent.trim().endsWith('· ' + code))?.click(); await wait(80)
  }
  const btn = t => $$('main button, main a.btn').find(b => b.textContent.trim().includes(t))
  const submit = async (ms = 900) => { $('main form').dispatchEvent(new Event('submit', { cancelable: true })); await wait(ms) }
  const lastToast = () => $$('.toast .tt').map(t => t.textContent).slice(-1)[0]
  const verdict = () => $('.verdict h2')?.textContent
  const txtAll = () => $('main')?.innerText || ''
  const items = () => $$('.req-item').map(x => `${x.querySelector('h3').textContent.replace(' (ตัวอย่าง)', '')}=${x.querySelector('.badge').textContent}·${x.querySelector('.num span:nth-child(3)')?.textContent}`)
  const F = { problems: [] }
  const api = await import('/src/subsystems/plant-activity/services/plantCheckApi.js')
  const backend = !api.PLANT_CHECK_USE_MOCK
  F.mode = backend ? 'backend' : 'demo data'
  // the result cards show titles: part of the title of each published requirement
  const T = { 'PR-001': 'การเก็บส่วนขยายพันธุ์', 'PR-002': 'การขายหรือส่งออกส่วนขยายพันธุ์', 'PR-004': 'การขายเมล็ดพันธุ์ควบคุม', 'PR-005': 'การส่งออกเมล็ดพันธุ์ควบคุม', 'PR-006': 'ใบรับรองสุขอนามัยพืช' }
  const has = (k, ...codes) => codes.every(c => F[k].includes(T[c]))
  const expect = (k, cond) => { if (backend && !cond) F.problems.push(`${k}: ${JSON.stringify(F[k])}`) } // expectations of the real requirements R1–R6
  // Step 1 → result: step 2 appears for export and whenever the variety matters, so submit it too when it is shown.
  const until = async (f, ms = 4000) => { for (let t = 0; t < ms && !f(); t += 100) await wait(100) } // demo data answers after a delay
  const settled = () => until(() => verdict() || $('main form'))
  const toResult = async () => { await submit(300); await settled(); if (!verdict() && $('main form')) { await submit(300); await until(verdict) } }
  const newCheck = async () => {
    await until(() => btn('ตรวจสอบรายการใหม่') || btn('ย้อนกลับ') || $('input[name="plant"]'))
    const b = btn('ตรวจสอบรายการใหม่') || btn('ย้อนกลับ'); if (b) b.click()
    await until(() => $('input[name="plant"]'))
  }
  const go = async (to, ms = 500) => { await router.push(to); await wait(ms) }

  await setRole('Farmer')
  await go('/plant')
  F.home = `${$('main h1')?.textContent} · recent=${$$('main .list-btn').length} · demo=${!!$('.demo-banner')}`

  await go('/plant/check', 700)
  if (!$('main form') && btn('ตรวจสอบรายการใหม่')) { btn('ตรวจสอบรายการใหม่').click(); await wait(500) } // page kept an earlier result
  F.step1Empty = (await submit(200), $$('main .errmsg').map(e => e.textContent).join(' | '))
  F.plants = $$('input[name="plant"]').length
  // rice + sell → needs variety → step 2
  pick('plant', 'PLT-000123'); pick('activity', 'sell'); await submit(600)
  F.riceSellStep = $('.step.current .lbl')?.textContent + ' · varietyOptions=' + ($('#pc-variety')?.options.length ?? 0) + ' · country=' + !!$('#pc-country')
  await submit(900)
  F.riceSellNoVariety = `${verdict()} · ${items().join(', ')} · warn=${$$('main .banner.warn .bt').length}`
  expect('riceSellStep', /varietyOptions=[1-9]/.test(F.riceSellStep))
  expect('riceSellNoVariety', F.riceSellNoVariety.startsWith('ขึ้นกับเงื่อนไข') && has('riceSellNoVariety', 'PR-002') && has('riceSellNoVariety', 'PR-004'))
  btn('แก้ไขข้อมูล').click(); await wait(300); sel('pc-variety', 'VAR-123-01'); await submit(900)
  F.riceSellProtected = `${verdict()} · ${items().join(', ')} · status=${$$('main .card .badge').map(b => b.textContent).join('/')}`
  expect('riceSellProtected', /ได้รับความคุ้มครอง/.test(txtAll()))
  btn('บันทึกผลการตรวจสอบ').click(); await wait(700)
  F.save = `${lastToast()} · after=${btn('บันทึกแล้ว')?.textContent.trim()}`
  btn('พิมพ์ผล').click(); await wait(100); F.printFromResult = printCalls
  F.printHeaderInDom = !!$('.print-only.print-head') + ' · disclaimer=' + !!$('.print-foot')

  // cassava + keep seed. Demo data: no requirement → never "no permit needed". Backend: R1 applies, the registry has
  // no cassava varieties → step 2 says so and the result warns instead of asking for a variety.
  await newCheck()
  pick('plant', 'PLT-000450'); pick('activity', 'keep_seed'); await submit(300); await settled()
  F.cassavaStep2 = $('main form') ? $$('main .banner .bt').map(b => b.textContent).join(' | ') || '(no notice)' : '(skipped)'
  if (!verdict() && $('main form')) { await submit(300); await until(verdict) }
  F.cassavaKeep = `${verdict()} · skippedStep2=${$('.step.skipped') ? 'yes' : 'no'} · items=${$$('.req-item').length} · titleSaysNoPermit=${/^ไม่ต้องขออนุญาต/.test(verdict())}`
  expect('cassavaStep2', F.cassavaStep2.includes('ยังไม่มีรายชื่อพันธุ์'))
  expect('cassavaKeep', F.cassavaKeep.startsWith('ไม่ต้องขออนุญาต') && /items=1/.test(F.cassavaKeep) && /ยังไม่มีรายชื่อพันธุ์ของมันสำปะหลัง/.test(txtAll()))

  // export: country required, destination rules
  await newCheck()
  pick('plant', 'PLT-000502'); pick('activity', 'export'); await submit(600)
  F.exportStep2 = `country=${!!$('#pc-country')} · variety=${!!$('#pc-variety')}`
  await submit(200); F.exportNoCountry = $('main .errmsg')?.textContent
  await pickCountry('CN'); await submit(900)
  F.durianCN = `${verdict()} · ${items().join(', ')}`
  expect('durianCN', F.durianCN.startsWith('ขึ้นกับเงื่อนไข') && has('durianCN', 'PR-002') && has('durianCN', 'PR-006'))
  if (backend) { btn('บันทึกผลการตรวจสอบ')?.click(); await wait(700) } // history and print page below use a saved durian export
  btn('แก้ไขข้อมูล').click(); await wait(300); await pickCountry('JP'); await submit(900)
  F.durianJP = `${verdict()} · ${items().join(', ')} · warn=${$$('main .banner.warn p').map(p => p.textContent.slice(0, 40)).join(' | ')}`
  expect('durianJP', txtAll().includes('ข้อกำหนดของประเทศปลายทาง (ญี่ปุ่น)'))

  // corn: demo data has only a requirement that is not yet effective (not used); backend: controlled seed export → permit
  await newCheck(); pick('plant', 'PLT-000311'); pick('activity', backend ? 'export' : 'sell'); await submit(300); await settled()
  if (backend && $('#pc-country')) await pickCountry('VN')
  if (!verdict() && $('main form')) { await submit(300); await until(verdict) }
  F.corn = `${verdict()} · ${items().join(', ')}`
  expect('corn', F.corn.startsWith('ต้องขออนุญาต') && has('corn', 'PR-005'))
  await newCheck(); pick('plant', 'PLT-000123'); pick('activity', 'keep_seed'); await toResult()
  F.riceKeep = `${verdict()} · ${items().join(', ')}`
  expect('riceKeep', F.riceKeep.startsWith('ไม่ต้องขออนุญาต') && has('riceKeep', 'PR-001'))

  // Demo data or the Spring Boot backend: the backend has real ids, so look them up.
  const mine = await api.plantCheckApi.listMyChecks() // newest first
  const oldestId = (plantId, activity) => mine.filter(c => c.result.input.plantId === plantId && c.result.input.activity === activity).map(c => c.id).pop()
  const H1 = oldestId('PLT-000123', 'sell'); const H2 = oldestId('PLT-000502', 'export')
  const H3 = backend
    ? (await fetch('/api/plant-check/checks/me', { headers: { 'X-User-Name': encodeURIComponent('สมศรี ตัวอย่าง (ผู้ใช้อื่น)'), 'X-User-Role': 'Farmer' } }).then(r => r.json()))[0]?.id
    : 'H3'

  // save failure keeps the result unsaved (the "simulate save failure" switch exists only with demo data)
  if (backend) F.saveFail = 'skipped (backend)'
  else {
    $('.simbox').open = true; const saveChk = $$('.simbox input[type=checkbox]')[1]; saveChk.click(); await wait(50)
    btn('บันทึกผลการตรวจสอบ').click(); await wait(700); F.saveFail = `${lastToast()} · stillUnsaved=${!!btn('บันทึกผลการตรวจสอบ')}`
    saveChk.click(); await wait(50)
  }

  // history: own records only, detail, other user's record, print page
  await go('/plant/history', 600)
  F.history = `${$$('main tbody tr').length} rows · ${$$('main tbody tr td.name').map(t => t.textContent.slice(0, 12)).join(', ')}`
  btn('ดูรายละเอียด').click(); await wait(600)
  F.detail = `${router.currentRoute.value.name} · ${$('main h1')?.textContent} · ${verdict()}`
  await go(`/plant/history/${H1}`, 600); F.detailH1 = `${verdict()} · ${items().join(', ')}`
  if (H3) { await go(`/plant/history/${H3}`, 600); F.otherUsersRecord = `${$('main .state h3')?.textContent} (id found)` } else F.otherUsersRecord = 'skipped (no record of another user)'
  await go(`/plant/print/${H2}`, 600); btn('สั่งพิมพ์').click(); await wait(100)
  F.printPage = `${$('main h1')?.textContent} · ${verdict()} · printCalls=${printCalls}`
  await go('/plant/print/NOPE', 600); F.printMissing = $('main .state h3')?.textContent

  // direct URLs
  await go('/plant/admin/requirements', 300); F.farmerToAdminUrl = router.currentRoute.value.name
  await setRole('Admin'); await go('/plant/check', 300); F.adminToFarmerUrl = router.currentRoute.value.name
  await go('/plant', 500); F.adminHome = $('main h1')?.textContent
  await setRole('Verifier'); await go('/plant/history', 300); F.verifierUrl = router.currentRoute.value.name
  await setRole('Admin'); await go('/law', 300)

  window.print = realPrint
  F.errors = errs
  window.__FARMER = F
  console.log(JSON.stringify(F, null, 1))
})()
