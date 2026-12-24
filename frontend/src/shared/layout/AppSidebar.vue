<script setup>
/* Global sidebar (Sidebar Kit): platform brand, 10 subsystems, each with its menu for the current role (all open;
   a long menu shows its first items and a "see all" button). The user menu is in the header (AppHeader). Dark teal; 296px, rail 76px on desktop, off-canvas below 1024px.
   Menus come from each subsystem's navigation.js and are filtered by permission (useShell). */
import { computed, nextTick, reactive, watch } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import PrototypeTools from '@/shared/layout/PrototypeTools.vue'
import { PLATFORM_NAME, PLATFORM_SUB, SUBSYSTEMS } from '@/shared/config/platform'
import { layout, isWide, toggleRail, setSubsystemOpen, setAllSubsystemsOpen } from '@/shared/composables/useLayout'
import { useShell } from '@/shared/layout/useShell'

const { route, router, registry, activeSubsystem, activeModule, moduleOf, groupsOf, homeOf, homeLinkOf } = useShell()

const rail = computed(() => layout.rail && isWide.value)
const groups = computed(() => groupsOf(activeSubsystem.value))
const activeRoute = computed(() => {
  const inNav = groups.value.some(g => g.items.some(i => i.route === route.name))
  const parent = activeModule.value?.parentRoute?.[route.name]
  return !inNav && parent ? parent : route.name
})
/* ---------- menus of every system ---------- */
const SHOWN = 4 // items shown of a long menu before "ดูทั้งหมด"; the current system always shows all of its menu
const showAll = reactive({})
const isActive = i => i === activeSubsystem.value
const isOpen = i => (rail.value ? isActive(i) : !layout.closedSubsystems.includes(i))
const menus = computed(() => SUBSYSTEMS.map((_, i) => {
  const all = groupsOf(i)
  const total = all.reduce((n, g) => n + g.items.length, 0)
  const long = !isActive(i) && total > SHOWN + 1
  let left = long && !showAll[i] ? SHOWN : total
  const shown = all.map(g => { const items = g.items.slice(0, left); left -= items.length; return { ...g, items } }).filter(g => g.items.length)
  return { groups: shown, total, long }
}))
const allIndexes = SUBSYSTEMS.map((_, i) => i)
const allClosed = computed(() => layout.closedSubsystems.length === allIndexes.length)

const tip = label => (rail.value ? label : null)
const brandHome = computed(() => ({ name: 'platform-home' }))

function pickSubsystem (i) {
  if (isActive(i) && route.name !== 'forbidden') { setSubsystemOpen(i, !isOpen(i)); return }
  setSubsystemOpen(i, true)
  router.push(moduleOf(i) ? { name: homeOf(i) } : { name: 'subsystem', params: { index: i } })
}

// keep the selected menu item in view
watch(() => route.fullPath, async () => { await nextTick(); document.querySelector('#sidebar .nav[aria-current="page"]')?.scrollIntoView({ block: 'nearest' }) })
</script>

<template>
  <aside id="sidebar" class="sidebar" aria-label="เมนูแพลตฟอร์ม">
    <div class="sb-top">
      <RouterLink class="sb-brand" :to="brandHome" :title="tip(PLATFORM_NAME)">
        <span class="logo"><AppIcon name="leaf" :size="24" /></span>
        <span class="nm"><b>{{ PLATFORM_NAME }}</b><small>{{ PLATFORM_SUB }}</small></span>
      </RouterLink>
      <button type="button" class="sb-toggle rail-btn" :aria-label="rail ? 'ขยายเมนูด้านข้าง' : 'ย่อเมนูด้านข้าง'" :aria-pressed="rail" :title="rail ? 'ขยายเมนู' : 'ย่อเมนู'" @click="toggleRail">
        <AppIcon :name="rail ? 'chevron-right' : 'chevron-left'" :size="18" />
      </button>
      <button v-if="!isWide" type="button" class="sb-toggle" aria-label="ปิดเมนู" @click="layout.navOpen = false"><AppIcon name="x" :size="18" /></button>
    </div>

    <div class="sb-scroll">
      <div v-if="!rail" class="sb-head">
        <span class="sb-label">ระบบในแพลตฟอร์ม</span>
        <button type="button" class="sb-all" @click="setAllSubsystemsOpen(allIndexes, allClosed)">{{ allClosed ? 'กางทั้งหมด' : 'ย่อทั้งหมด' }}</button>
      </div>
      <nav aria-label="ระบบในแพลตฟอร์ม">
        <template v-for="(s, i) in SUBSYSTEMS" :key="s.name">
          <div class="ss-row">
            <button type="button" :class="['ss', { 'is-active': isActive(i) }]" :title="tip(s.name)" :aria-current="isActive(i) ? 'true' : null" @click="pickSubsystem(i)">
              <AppIcon :name="s.icon" :size="18" /><span class="lbl">{{ s.name }}</span>
            </button>
            <button v-if="!rail" type="button" class="ss-fold" :aria-expanded="isOpen(i)" :aria-controls="`subnav-${i}`"
                    :aria-label="`${isOpen(i) ? 'ย่อ' : 'กาง'}เมนู${s.name}`" @click="setSubsystemOpen(i, !isOpen(i))"><AppIcon name="chevron-down" :size="16" /></button>
          </div>
          <div v-if="isOpen(i)" :id="`subnav-${i}`" :class="['subnav', { 'is-current': isActive(i) }]">
            <p v-if="!moduleOf(i)" class="subnav-empty">เมนูภายในของระบบนี้กำหนดโดยทีมของระบบนั้น และจะแสดงที่ตำแหน่งนี้เมื่อเชื่อมต่อแพลตฟอร์ม</p>
            <p v-else-if="!menus[i].total" class="subnav-empty">บทบาทของคุณไม่มีสิทธิ์ใช้งานระบบนี้</p>
            <template v-else>
              <nav v-for="g in menus[i].groups" :key="g.label" class="navgroup" :aria-label="`${s.name}: ${g.label}`">
                <span class="gl">{{ g.label }}</span>
                <RouterLink v-for="it in g.items" :key="it.route" class="nav" :to="{ name: it.route }" :title="tip(it.label)"
                            :aria-current="isActive(i) && it.route === activeRoute ? 'page' : null">
                  <AppIcon :name="it.icon" :size="18" /><span class="lbl">{{ it.label }}</span>
                </RouterLink>
              </nav>
              <button v-if="menus[i].long" type="button" class="sb-more" :aria-expanded="!!showAll[i]" @click="showAll[i] = !showAll[i]">
                <AppIcon name="chevron-down" :size="16" />{{ showAll[i] ? 'แสดงน้อยลง' : `ดูทั้งหมด (${menus[i].total} เมนู)` }}
              </button>
            </template>
          </div>
        </template>
      </nav>
    </div>

    <div class="side-foot">
      <PrototypeTools />
      <div v-if="!route.meta.realData" class="demo-note" :title="tip('ข้อมูลสาธิต')"><AppIcon name="alert-circle" :size="16" /><span>ข้อมูลทั้งหมดเป็นข้อมูลตัวอย่างเพื่อการสาธิต ไม่ใช่ข้อมูลกฎหมายทางการ</span></div>
    </div>
  </aside>
</template>

<style scoped>
.sb-head{display:flex;align-items:center;justify-content:space-between;gap:8px}
.sb-all,.sb-more{background:none;border:0;color:var(--sb-label);font:inherit;font-size:13px;cursor:pointer;border-radius:var(--r-md);min-height:32px;padding:4px 10px}
.sb-all:hover,.sb-more:hover{background:var(--sb-hover)}
.sb-more{display:flex;align-items:center;gap:8px;width:100%;min-height:36px;text-align:left}
.sb-more svg{transition:transform .15s}
.sb-more[aria-expanded="true"] svg{transform:rotate(180deg)}
.ss-row{display:flex;align-items:stretch;gap:2px}
.ss-row .ss{flex:1;min-width:0}
.ss-fold{flex:none;width:36px;display:grid;place-items:center;background:none;border:0;border-radius:var(--r-md);color:var(--sb-icon);cursor:pointer}
.ss-fold:hover{background:var(--sb-hover)}
.ss-fold svg{transition:transform .15s}
.ss-fold[aria-expanded="true"] svg{transform:rotate(180deg)}
.subnav{margin-bottom:12px}
.side-foot:not(:has(*)){display:none} /* the tools and the demo note show only with demo data */
</style>
