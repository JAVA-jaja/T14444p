// Permission smoke test for both subsystems (paste into the browser console on a fresh page, or fetch + eval).
// For every demo role: sidebar menus of each subsystem, and opening every route by URL path
// (router.push with the path = same check as typing the URL). Compares with the agreed permission table.
(async () => {
  const app = document.querySelector('#root').__vue_app__; const router = app.config.globalProperties.$router
  const wait = ms => new Promise(r => setTimeout(r, ms)); const $ = s => document.querySelector(s); const $$ = s => [...document.querySelectorAll(s)]
  const errs = []; const oe = console.error, ow = console.warn
  console.error = (...a) => { errs.push(a.map(String).join(' ').slice(0, 160)); oe(...a) }; console.warn = (...a) => { errs.push('W:' + a.map(String).join(' ').slice(0, 160)); ow(...a) }
  const setRole = async r => { const s = $('#role'); s.value = r; s.dispatchEvent(new Event('change')); await wait(120) }
  // Sign in first when the app shows the login page. Needs demo login: VITE_DEMO_LOGIN=true in frontend/.env.local.
  if (router.currentRoute.value.name === 'login') {
    const fill = (id, v) => { const e = document.getElementById(id); e.value = v; e.dispatchEvent(new Event('input')) }
    fill('username', 'admin'); fill('password', 'demo')
    document.querySelector('.login-form').dispatchEvent(new Event('submit', { cancelable: true })); await wait(1600)
  }

  const LAW = { home: '/law', search: '/law/search', law: '/law/laws/L1', summary: '/law/summary', laws: '/law/admin/laws', import: '/law/admin/import', 'law-form': '/law/admin/laws/form', content: '/law/admin/content', versions: '/law/admin/versions', edits: '/law/admin/edits', topics: '/law/admin/topics', plants: '/law/admin/plants', worklist: '/law/verification/worklist', verify: '/law/verification/verify', latest: '/law/verification/latest', vhistory: '/law/verification/history' }
  const PLANT = { 'plant.home': '/plant', 'plant.check': '/plant/check', 'plant.history': '/plant/history', 'plant.history-detail': '/plant/history/H1', 'plant.print': '/plant/print/H1', 'plant.requirements': '/plant/admin/requirements', 'plant.requirement-form': '/plant/admin/requirements/form', 'plant.requirement': '/plant/admin/requirements/R1', 'plant.relations': '/plant/admin/relations', 'plant.documents': '/plant/admin/documents', 'plant.references': '/plant/admin/references', 'plant.versions': '/plant/admin/versions', 'plant.publish': '/plant/admin/publish' }
  const LAW_MANAGE = ['laws', 'import', 'law-form', 'content', 'versions', 'topics', 'plants']
  const PLANT_FARMER = ['plant.check', 'plant.history', 'plant.history-detail', 'plant.print']
  const PLANT_ADMIN = ['plant.requirements', 'plant.requirement-form', 'plant.requirement', 'plant.relations', 'plant.documents', 'plant.references', 'plant.versions', 'plant.publish']
  const ALL_PLANT = Object.keys(PLANT)
  const EXPECT_DENIED = {
    Admin: [...PLANT_FARMER],
    Verifier: [...LAW_MANAGE, 'edits', ...ALL_PLANT],
    Farmer: [...LAW_MANAGE, 'edits', 'worklist', 'verify', ...PLANT_ADMIN],
    Public: [...LAW_MANAGE, 'edits', 'worklist', 'verify', 'summary', ...ALL_PLANT]
  }
  const EXPECT_MENU = {
    Admin: { law: 14, plant: 7 }, Verifier: { law: 6, plant: 0 }, Farmer: { law: 5, plant: 3 }, Public: { law: 4, plant: 0 }
  }
  const R = { roles: {}, problems: [] }
  const menuOf = async i => {
    if (!$(`#subnav-${i}`)) { $$('#sidebar .ss')[i].click(); await wait(400) } // already open → don't collapse it
    const open = $(`#subnav-${i}`)
    return { items: open ? $$(`#subnav-${i} a.nav`).map(a => a.textContent.trim()) : [], note: open?.querySelector('.subnav-empty')?.textContent || '' }
  }
  for (const role of ['Admin', 'Verifier', 'Farmer', 'Public']) {
    await setRole(role)
    await router.push('/law'); await wait(300)
    const lawMenu = await menuOf(9); const plantMenu = await menuOf(4)
    const denied = []; const wrongPage = []
    for (const [name, path] of Object.entries({ ...LAW, ...PLANT })) {
      await router.push(path); await wait(250)
      const cur = router.currentRoute.value
      if (cur.name === 'forbidden') { denied.push(name); if (!/403/.test($('main').innerText)) wrongPage.push(name + '(no 403 text)') } else if (cur.name !== name) wrongPage.push(`${name}→${String(cur.name)}`)
    }
    const exp = EXPECT_DENIED[role]
    const missingDeny = exp.filter(n => !denied.includes(n)); const extraDeny = denied.filter(n => !exp.includes(n))
    R.roles[role] = { lawMenu: lawMenu.items.length, plantMenu: plantMenu.items.length, plantNote: plantMenu.note, plantItems: plantMenu.items.join(' | '), denied: denied.length, opened: Object.keys({ ...LAW, ...PLANT }).length - denied.length }
    if (lawMenu.items.length !== EXPECT_MENU[role].law) R.problems.push(`${role}: law menu ${lawMenu.items.length} ≠ ${EXPECT_MENU[role].law}`)
    if (plantMenu.items.length !== EXPECT_MENU[role].plant) R.problems.push(`${role}: plant menu ${plantMenu.items.length} ≠ ${EXPECT_MENU[role].plant}`)
    if (missingDeny.length) R.problems.push(`${role}: should be denied but opened: ${missingDeny}`)
    if (extraDeny.length) R.problems.push(`${role}: denied but should open: ${extraDeny}`)
    if (wrongPage.length) R.problems.push(`${role}: wrong page: ${wrongPage}`)
  }
  // role switch while on a page the new role may not open → 403, and back again when allowed
  await setRole('Admin'); await router.push('/law/admin/laws'); await wait(300)
  await setRole('Farmer'); await wait(300); const afterSwitch = router.currentRoute.value.name
  await setRole('Admin'); await wait(300); const afterBack = router.currentRoute.value.name
  R.roleSwitch = `${afterSwitch} → ${afterBack}`
  if (afterSwitch !== 'forbidden' || afterBack !== 'laws') R.problems.push('role switch: ' + R.roleSwitch)
  await router.push('/law'); await wait(300)
  R.errors = errs
  window.__PERM = R
  console.log(JSON.stringify(R, null, 1))
})()
