<script setup>
/* Platform home — shown at "/" when no subsystem is registered yet (fresh shared shell),
   and reachable from the brand when a role has no subsystem home of its own. Lists the 10 subsystems. */
import { computed, inject } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import { PLATFORM_NAME, PLATFORM_SUB, SUBSYSTEMS } from '@/shared/config/platform'
import { useSession } from '@/shared/auth/session'

const { user } = useSession()
const registry = inject('subsystemRegistry', { modules: {} })
const cards = computed(() => SUBSYSTEMS.map((s, i) => ({ ...s, i, ready: !!registry.modules[i], to: registry.modules[i] ? { name: registry.modules[i].home } : { name: 'subsystem', params: { index: i } } })))
</script>

<template>
  <PageHeader :title="PLATFORM_NAME" :sub="`${PLATFORM_SUB} · สวัสดี ${user.name}`" :crumbs="[{ label: 'หน้าแรกของแพลตฟอร์ม' }]" />
  <div class="quick">
    <RouterLink v-for="c in cards" :key="c.name" class="qcard" :to="c.to">
      <span class="ib"><AppIcon :name="c.icon" :size="24" /></span>
      <h3>{{ c.name }}</h3>
      <span class="t2">{{ c.ready ? 'พร้อมใช้งาน' : 'อยู่ระหว่างพัฒนาโดยทีมของระบบ' }}</span>
      <span class="go">ไปที่ระบบ <AppIcon name="chevron-right" :size="16" /></span>
    </RouterLink>
  </div>
</template>
