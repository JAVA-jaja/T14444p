<script setup>
/* Breadcrumb bar under the header. Pages set the trail through <PageHeader :crumbs>. */
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import AppIcon from '@/shared/ui/AppIcon.vue'
import { breadcrumbs } from '@/shared/composables/useLayout'
import { PLATFORM_NAME, SUBSYSTEMS } from '@/shared/config/platform'
import { useShell } from '@/shared/layout/useShell'

const route = useRoute()
const { registry, activeSubsystem, homeOf, homeLinkOf } = useShell()
const other = computed(() => (route.name === 'subsystem' ? SUBSYSTEMS[Number(route.params.index)] : null))
/* Home icon → home of the subsystem on screen (or the default subsystem on platform pages). */
const homeIndex = computed(() => (homeOf(activeSubsystem.value) ? activeSubsystem.value : registry.defaultIndex))
const homeLink = computed(() => homeLinkOf(homeIndex.value))
const homeLabel = computed(() => (SUBSYSTEMS[homeIndex.value] ? `หน้าหลักของ${SUBSYSTEMS[homeIndex.value].name}` : 'หน้าแรกของแพลตฟอร์ม'))
</script>

<template>
  <div class="crumbbar">
    <nav v-if="other" class="crumbs" aria-label="เส้นทางของหน้า">
      <span>{{ PLATFORM_NAME }}</span><AppIcon name="chevron-right" :size="14" /><span aria-current="page">{{ other.name }}</span>
    </nav>
    <nav v-else class="crumbs" aria-label="เส้นทางของหน้า">
      <RouterLink :to="homeLink" :aria-label="homeLabel"><AppIcon name="home" :size="16" /></RouterLink>
      <AppIcon name="chevron-right" :size="14" />
      <template v-for="(c, i) in (breadcrumbs || [{ label: 'หน้าหลัก' }])" :key="i">
        <template v-if="i < (breadcrumbs || []).length - 1">
          <RouterLink :to="c.to">{{ c.label }}</RouterLink><AppIcon name="chevron-right" :size="14" />
        </template>
        <span v-else aria-current="page">{{ c.label }}</span>
      </template>
    </nav>
  </div>
</template>
