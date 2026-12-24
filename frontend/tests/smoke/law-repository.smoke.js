// Law-repository smoke test. Uses route NAMES so it works before and after URL changes.
// Run on a freshly loaded page (demo data resets on reload; with the backend, start from freshly seeded data).
(async () => {
  const app = document.querySelector('#root').__vue_app__; const router = app.config.globalProperties.$router
  const wait = ms => new Promise(r => setTimeout(r, ms)); const $ = s => document.querySelector(s); const $$ = s => [...document.querySelectorAll(s)]
  const errs = []; const oe = console.error, ow = console.warn
  console.error = (...a) => { errs.push(a.map(String).join(' ').slice(0, 160)); oe(...a) }; console.warn = (...a) => { errs.push('W:' + a.map(String).join(' ').slice(0, 160)); ow(...a) }
  addEventListener('error', e => errs.push('E:' + e.message))
  const setRole = async r => { const s = $('#role'); s.value = r; s.dispatchEvent(new Event('change')); await wait(600) } // the backend reloads the data for the new role
  // Sign in first when the app shows the login page. Needs demo login: VITE_DEMO_LOGIN=true in frontend/.env.local.
  if (router.currentRoute.value.name === 'login') {
    const fill = (id, v) => { const e = document.getElementById(id); e.value = v; e.dispatchEvent(new Event('input')) }
    fill('username', 'admin'); fill('password', 'demo')
    document.querySelector('.login-form').dispatchEvent(new Event('submit', { cancelable: true })); await wait(1600)
  }
  const type = (el, v) => { el.value = v; el.dispatchEvent(new Event('input')); el.dispatchEvent(new Event('change')) }
  const mbtn = t => $$('main button, main a.btn').find(b => b.textContent.trim().includes(t))
  const lastToast = () => $$('.toast .tt').map(t => t.textContent).slice(-1)[0]
  const ok = async () => { await wait(120); $('.modal .btn-primary, .modal .btn-danger').click(); await wait(800) }
  const go = async (name, extra = {}) => { await router.push({ name, ...extra }); await wait(350) }
  const R = { roles: {}, flows: {} }
  const names = ['home', 'search', 'summary', 'laws', 'law-form', 'content', 'versions', 'edits', 'topics', 'plants', 'worklist', 'verify', 'latest', 'vhistory']
  for (const role of ['Admin', 'Verifier', 'Farmer', 'Public']) {
    await setRole(role)
    const menu = $$('#sidebar .subnav.is-current a.nav').map(a => a.textContent.trim()); const denied = []; const broken = []
    for (const n of names) {
      try { await go(n) } catch (e) { broken.push(`${n}(${e.message})`); continue }
      if (/ไม่มีสิทธิ์/.test($('main').innerText.slice(0, 300))) denied.push(n)
      else if (router.currentRoute.value.name !== n || !$('main h1')) broken.push(n)
    }
    await go('law', { params: { id: 'L1' } })
    R.roles[role] = { menu: menu.join(' | '), denied: denied.join(','), lawTabs: $$('.tab').map(t => t.textContent).join(','), broken: broken.join(',') }
  }
  await setRole('Admin'); const F = R.flows
  await go('home'); type($('#hero-q'), 'ข้าว'); $('.hero form').dispatchEvent(new Event('submit', { cancelable: true })); await wait(1000)
  F.search = `${router.currentRoute.value.name} · ${$('main h2')?.textContent} · ${$$('.result h3').length}`
  mbtn('ดูรายละเอียด').click(); await wait(400); F.sidebarActiveOnLaw = $('#sidebar .nav[aria-current="page"]')?.textContent
  const tabs = []; for (const t of $$('.tab')) { t.click(); await wait(150); tabs.push($('.tab[aria-selected="true"]').textContent) } F.tabs = tabs.join(',')
  await go('law-form'); $('main form').dispatchEvent(new Event('submit', { cancelable: true })); await wait(150); F.formValidation = $('.banner.err .bt')?.textContent
  type($('#lw-name'), 'ประกาศทดสอบระบบ (ตัวอย่าง)'); type($('#lw-type'), 'ประกาศ'); type($('#lw-status'), 'ใช้บังคับ'); type($('#lw-source'), 'ทดสอบ')
  $('main form').dispatchEvent(new Event('submit', { cancelable: true })); await wait(800); F.createLaw = `${router.currentRoute.value.name} · ${$$('main tbody tr').length} · ${lastToast()}`
  await go('versions', { query: { law: 'L2' } }); mbtn('สร้างเวอร์ชันใหม่').click(); await wait(150)
  type($('#vf-pub'), '2026-11-01'); type($('#vf-eff'), '2026-12-01'); type($('#vf-text'), $('#vf-text').value + '\n\nมาตรา 5  ทดสอบเพิ่มมาตรา'); type($('#vf-note'), 'ทดสอบ')
  $('main form[novalidate]').dispatchEvent(new Event('submit', { cancelable: true })); await ok(); F.newVersion = `${$$('.tl-item').length} · ${lastToast()}`
  mbtn('เทียบกับฉบับที่ 2').click(); await wait(100); F.compare = $('.cmp b')?.textContent
  // Demo data (VITE_LAW_USE_MOCK=true) or the Spring Boot backend: the "simulate failure" switches work only with demo data.
  const backend = !(await import('/src/subsystems/law-repository/services/lawRepositoryApi.js')).LAW_USE_MOCK
  R.mode = backend ? 'backend' : 'demo data'
  await go('content', { query: { law: 'L4' } })
  if (backend) {
    F.saveFail = 'skipped (backend)'
    type($('#ct-text'), $('#ct-text').value + ' แก้ไข'); $('main form').dispatchEvent(new Event('submit', { cancelable: true })); await ok(); F.saveOk = lastToast()
    F.searchError = F.searchRetry = 'skipped (backend)'
  } else {
    $('.simbox').open = true; const saveChk = $$('.simbox input[type=checkbox]')[1]; saveChk.click(); await wait(50)
    type($('#ct-text'), $('#ct-text').value + ' แก้ไข'); $('main form').dispatchEvent(new Event('submit', { cancelable: true })); await ok(); F.saveFail = `${lastToast()} · keptInput=${$('#ct-text').value.endsWith('แก้ไข')}`
    saveChk.click(); await wait(50); $('main form').dispatchEvent(new Event('submit', { cancelable: true })); await ok(); F.saveOk = lastToast()
    const searchChk = $$('.simbox input[type=checkbox]')[0]; searchChk.click(); await go('search'); $('main form').dispatchEvent(new Event('submit', { cancelable: true })); await wait(1000)
    F.searchError = $('main .state h3')?.textContent; searchChk.click(); mbtn('ลองใหม่อีกครั้ง').click(); await wait(1000); F.searchRetry = $('main h2')?.textContent
  }
  await go('search'); type($('#q-plant'), 'กล้วยไม้'); $('main form').dispatchEvent(new Event('submit', { cancelable: true })); await wait(1000); F.emptyResult = $('main .state h3')?.textContent
  await go('plants', { query: { law: 'L3' } }); type($('#pl-id'), 'plt-000450'); mbtn('ตรวจสอบ').click(); await wait(1000); F.plantFound = $('main .banner.ok .bt')?.textContent
  $('main form[novalidate]').dispatchEvent(new Event('submit', { cancelable: true })); await wait(800); F.plantLink = `${$$('main tbody tr').length} · ${lastToast()}`
  mbtn('ยกเลิกการเชื่อมโยง').click(); await ok(); F.plantUnlink = `${$$('main tbody tr').length} · ${lastToast()}`
  type($('#pl-id'), 'PLT-999'); mbtn('ตรวจสอบ').click(); await wait(1000); F.plantNotFound = $('main .banner.err .bt')?.textContent
  await go('topics'); type($('#tp-name'), 'หัวข้อทดสอบ'); $('#tp-name').closest('form').dispatchEvent(new Event('submit', { cancelable: true })); await wait(800); F.topicAdd = `${$('#h-tsel')?.textContent} · ${lastToast()}`
  $('#tp-law').closest('form').dispatchEvent(new Event('submit', { cancelable: true })); await wait(800); F.topicLink = `${$$('main tbody tr').length} · ${lastToast()}`
  mbtn('นำออก').click(); await ok(); F.topicUnlink = `${$$('main tbody tr').length} · ${lastToast()}`
  mbtn('แก้ไขชื่อหัวข้อ').click(); await wait(100); type($('#tp-rename'), 'หัวข้อทดสอบ 2'); $('#tp-rename').closest('form').dispatchEvent(new Event('submit', { cancelable: true })); await wait(800); F.topicRename = `${$('#h-tsel')?.textContent} · ${lastToast()}`
  await setRole('Verifier'); await go('verify', { query: { law: 'L3', target: 'main' } })
  $('main aside form').dispatchEvent(new Event('submit', { cancelable: true })); await wait(100); F.verifyValidation = $$('main aside .errmsg').map(e => e.textContent).join(',')
  $('input[value=pass]').click(); await wait(50); $('main aside form').dispatchEvent(new Event('submit', { cancelable: true })); await ok()
  F.verify = `${$('#h-rev')?.parentElement.querySelector('.vs')?.textContent} · ${lastToast()}`
  await setRole('Farmer'); await go('summary', { query: { law: 'L1', ver: 2 } }); F.oldSummary = $('main .banner .bt')?.textContent
  await go('summary', { query: { law: 'L3' } }); F.noVerifiedSummary = $('main .banner .bt')?.textContent
  await go('laws'); F.deniedPage = $('main .state h3')?.textContent
  await setRole('Admin'); await go('home')
  R.flows.crumb = $('.crumbbar [aria-current="page"]:not(a)')?.textContent
  R.overflow = document.documentElement.scrollWidth > innerWidth
  R.errors = errs
  window.__SMOKE = R
  console.log(JSON.stringify(R, null, 1))
})()
