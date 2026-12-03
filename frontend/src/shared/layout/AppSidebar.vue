<script setup>
/* Global sidebar (Sidebar Kit): platform brand, 10 subsystems, menus of the current subsystem by role,
   user profile at the bottom. Dark teal; 296px, rail 76px on desktop, off-canvas below 1024px.
   Menus come from each subsystem's navigation.js and are filtered by permission (useShell). */
import { computed, nextTick, watch } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import UserProfile from '@/shared/layout/UserProfile.vue'
import PrototypeTools from '@/shared/layout/PrototypeTools.vue'
import { PLATFORM_NAME, PLATFORM_SUB, SUBSYSTEMS } from '@/shared/config/platform'
import { layout, isWide, toggleRail } from '@/shared/composables/useLayout'
import { useShell } from '@/shared/layout/useShell'

const { route, router, registry, activeSubsystem, activeModule, moduleOf, groupsOf, homeOf, homeLinkOf } = useShell()

const rail = computed(() => layout.rail && isWide.value)
const groups = computed(() => groupsOf(activeSubsystem.value))
const activeRoute = computed(() => {
  const inNav = groups.value.some(g => g.items.some(i => i.route === route.name))
  const parent = activeModule.value?.parentRoute?.[route.name]
  return !inNav && parent ? parent : route.name
})
const tip = label => (rail.value ? label : null)
const brandHome = computed(() => homeLinkOf(registry.defaultIndex))

function pickSubsystem (i) {
  if (i === activeSubsystem.value && route.name !== 'forbidden') { layout.subsystemExpanded = !layout.subsystemExpanded; return }
  layout.subsystemExpanded = true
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
      <span class="sb-label">ระบบในแพลตฟอร์ม</span>
      <nav aria-label="ระบบในแพลตฟอร์ม">
        <template v-for="(s, i) in SUBSYSTEMS" :key="s.name">
          <button type="button" :class="['ss', { 'is-active': i === activeSubsystem }]" :title="tip(s.name)"
                  :aria-current="i === activeSubsystem ? 'true' : null"
                  :aria-expanded="i === activeSubsystem ? layout.subsystemExpanded : null"
                  :aria-controls="i === activeSubsystem ? `subnav-${i}` : null" @click="pickSubsystem(i)">
            <AppIcon :name="s.icon" :size="18" /><span class="lbl">{{ s.name }}</span>
            <AppIcon v-if="i === activeSubsystem" name="chevron-down" :size="16" class="chev" />
          </button>
          <div v-if="i === activeSubsystem && layout.subsystemExpanded" :id="`subnav-${i}`" class="subnav">
            <p v-if="!moduleOf(i)" class="subnav-empty">เมนูภายในของระบบนี้กำหนดโดยทีมของระบบนั้น และจะแสดงที่ตำแหน่งนี้เมื่อเชื่อมต่อแพลตฟอร์ม</p>
            <p v-else-if="!groups.length" class="subnav-empty">บทบาทของคุณไม่มีสิทธิ์ใช้งานระบบนี้</p>
            <template v-else>
              <nav v-for="g in groups" :key="g.label" class="navgroup" :aria-label="g.label">
                <span class="gl">{{ g.label }}</span>
                <RouterLink v-for="it in g.items" :key="it.route" class="nav" :to="{ name: it.route }" :title="tip(it.label)"
                            :aria-current="it.route === activeRoute ? 'page' : null">
                  <AppIcon :name="it.icon" :size="18" /><span class="lbl">{{ it.label }}</span>
                </RouterLink>
              </nav>
            </template>
          </div>
        </template>
      </nav>
    </div>

    <div class="side-foot">
      <RouterLink class="nav" :to="{ name: 'design-system' }" :title="tip('Design System ของแพลตฟอร์ม')" :aria-current="route.name === 'design-system' ? 'page' : null">
        <AppIcon name="grid" :size="18" /><span class="lbl">Design System ของแพลตฟอร์ม</span>
      </RouterLink>
      <PrototypeTools />
      <div class="demo-note" :title="tip('ข้อมูลสาธิต')"><AppIcon name="alert-circle" :size="16" /><span>ข้อมูลทั้งหมดเป็นข้อมูลตัวอย่างเพื่อการสาธิต ไม่ใช่ข้อมูลกฎหมายทางการ</span></div>
      <UserProfile :rail="rail" />
    </div>
  </aside>
</template>
