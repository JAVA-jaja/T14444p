<script setup>
/* Global header: menu button (mobile), platform brand (mobile), current subsystem, demo tag, user menu. */
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '@/shared/ui/AppIcon.vue'
import { PLATFORM_NAME, PLATFORM_SUB, SUBSYSTEMS, USER_MANAGEMENT_SUBSYSTEM } from '@/shared/config/platform'
import { useSession } from '@/shared/auth/session'
import { layout } from '@/shared/composables/useLayout'
import { useShell } from '@/shared/layout/useShell'

const route = useRoute()
const router = useRouter()
const { user, signOut } = useSession()
const { registry, activeSubsystem, homeLinkOf } = useShell()
const menuOpen = ref(false)
const wrap = ref(null)
/* Current subsystem; platform pages without one show the platform name instead. */
const current = computed(() => SUBSYSTEMS[activeSubsystem.value] || { icon: 'grid', name: PLATFORM_NAME })
const platformHome = computed(() => homeLinkOf(registry.defaultIndex))

async function toggleMenu () {
  menuOpen.value = !menuOpen.value
  if (menuOpen.value) { await nextTick(); wrap.value?.querySelector('.pm-link')?.focus() }
}
function go (to) { menuOpen.value = false; router.push(to) }
function logout () { menuOpen.value = false; signOut(); router.replace({ name: 'login' }) }
const onDocClick = e => { if (menuOpen.value && !wrap.value?.contains(e.target)) menuOpen.value = false }
const onKey = e => { if (e.key === 'Escape' && menuOpen.value) { menuOpen.value = false; wrap.value?.querySelector('.profile')?.focus() } }
onMounted(() => { document.addEventListener('click', onDocClick); document.addEventListener('keydown', onKey) })
onBeforeUnmount(() => { document.removeEventListener('click', onDocClick); document.removeEventListener('keydown', onKey) })
</script>

<template>
  <header class="hdr">
    <button type="button" class="menu-btn" aria-label="เปิดเมนู" aria-controls="sidebar" @click="layout.navOpen = true"><AppIcon name="menu" :size="24" /></button>
    <RouterLink class="plat" :to="platformHome">
      <span class="logo"><AppIcon name="leaf" :size="24" /></span>
      <span class="pname"><b>{{ PLATFORM_NAME }}</b><small>{{ PLATFORM_SUB }}</small></span>
    </RouterLink>
    <span class="divider" aria-hidden="true" />
    <span class="subsys"><AppIcon :name="current.icon" :size="18" /><span>{{ current.name }}</span></span>
    <span class="grow" />
    <span class="demo-tag" title="ข้อมูลสาธิต"><AppIcon name="alert-circle" :size="14" /><span class="dt-txt">ข้อมูลสาธิต</span></span>
    <div ref="wrap" class="profile-wrap">
      <button type="button" class="profile" aria-haspopup="true" :aria-expanded="menuOpen" :aria-label="`เมนูผู้ใช้: ${user.name}`" @click="toggleMenu">
        <span class="avatar">{{ user.name.charAt(0) }}</span>
        <span class="ptxt"><b>{{ user.name }}</b><small>{{ user.roleLabel }}</small></span>
        <AppIcon name="chevron-down" :size="16" />
      </button>
      <div v-if="menuOpen" class="pmenu" role="menu">
        <div class="pm-head">
          <span class="avatar">{{ user.name.charAt(0) }}</span>
          <div class="stack" style="gap:0"><b>{{ user.name }}</b><span class="cap t2">{{ user.roleLabel }}</span></div>
        </div>
        <div class="pm-sec">
          <span class="lbl">บัญชีผู้ใช้</span>
          <button type="button" class="pm-link" role="menuitem" @click="go({ name: 'subsystem', params: { index: USER_MANAGEMENT_SUBSYSTEM } })">
            <AppIcon name="users" :size="18" />ข้อมูลบัญชีและสิทธิ์ (ระบบจัดการผู้ใช้งาน)
          </button>
          <button type="button" class="pm-link" role="menuitem" @click="logout"><AppIcon name="arrow-left" :size="18" />ออกจากระบบ</button>
        </div>
        <div class="pm-sec">
          <span class="lbl">สำหรับทีมพัฒนา</span>
          <button type="button" class="pm-link" role="menuitem" @click="go({ name: 'design-system' })"><AppIcon name="grid" :size="18" />Design System ของแพลตฟอร์ม</button>
        </div>
      </div>
    </div>
  </header>
</template>
