<script setup>
import { computed } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import { APPLICATION_STATUS_META } from '../constants/applicationMeta'

const props = defineProps({
  status: { type: String, required: true }
})

const meta = computed(() => APPLICATION_STATUS_META[props.status] || {
  label: props.status || 'ไม่ระบุ',
  badgeClass: 'b-neu',
  icon: 'info'
})
</script>

<template>
  <span :class="['badge', meta.badgeClass]">
    <AppIcon :name="meta.icon" :size="14" />
    {{ meta.label }}
  </span>
</template>
