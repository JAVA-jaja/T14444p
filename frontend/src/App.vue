<script setup>
/* Platform shell: sidebar + header + breadcrumb bar + content.
   Pages with meta.layout === 'blank' (the login page) are shown without the shell.
   Access is checked by the route guard (src/shared/auth/guard.js). This file knows no subsystem:
   subsystems come from the registry in src/subsystems/index.js. */
import { computed, nextTick, provide, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import AppSidebar from '@/shared/layout/AppSidebar.vue'
import AppHeader from '@/shared/layout/AppHeader.vue'
import BreadcrumbBar from '@/shared/layout/BreadcrumbBar.vue'
import ToastHost from '@/shared/ui/ToastHost.vue'
import ConfirmDialog from '@/shared/ui/ConfirmDialog.vue'
import { layout, isWide, breadcrumbs } from '@/shared/composables/useLayout'
import { SUBSYSTEM_MODULES, DEFAULT_SUBSYSTEM } from '@/subsystems'

const route = useRoute()
const main = ref(null)
provide('subsystemRegistry', { modules: SUBSYSTEM_MODULES, defaultIndex: DEFAULT_SUBSYSTEM })

const blank = computed(() => route.meta.layout === 'blank')
/* Keep a subsystem's parent page (e.g. its data loader) mounted while moving between its child pages. */
const viewKey = computed(() => (route.matched.length > 1 ? route.matched[0].path : route.name))

watch(() => route.fullPath, () => { layout.navOpen = false })
/* A subsystem may ask for its own reading layout (ui in src/subsystems/index.js); it is set on <html> so dialogs follow it too. */
watch(() => SUBSYSTEM_MODULES[route.meta.subsystem]?.ui, ui => {
  if (ui) document.documentElement.dataset.ui = ui
  else delete document.documentElement.dataset.ui
}, { immediate: true })
// New page (not just new filters in the URL): reset crumbs, scroll to top, move focus to the content.
watch(() => [route.name, route.params.id, route.params.index].join('|'), async () => {
  breadcrumbs.value = null
  await nextTick()
  window.scrollTo(0, 0)
  main.value?.focus({ preventScroll: true })
})
const onKey = e => { if (e.key === 'Escape' && layout.navOpen) layout.navOpen = false }
</script>

<template>
  <RouterView v-if="blank" />
  <div v-else :class="['app', { rail: layout.rail && isWide, 'nav-open': layout.navOpen }]" @keydown="onKey">
    <AppSidebar />
    <div class="scrim" @click="layout.navOpen = false" />
    <div class="main">
      <AppHeader />
      <BreadcrumbBar />
      <main ref="main" class="content" tabindex="-1">
        <RouterView :key="viewKey" />
      </main>
    </div>
  </div>
  <ConfirmDialog />
  <ToastHost />
</template>
