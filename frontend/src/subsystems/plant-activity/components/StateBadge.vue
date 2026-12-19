<script setup>
/* State of a requirement (kind="requirement") or of one version (kind="version"). Text + colour. */
import { computed } from 'vue'
import { REQUIREMENT_STATE, VERSION_STATE } from '@/subsystems/plant-activity/config/lookups'

const props = defineProps({ value: { type: String, required: true }, kind: { type: String, default: 'version' } })
const s = computed(() => (props.kind === 'requirement' ? REQUIREMENT_STATE : VERSION_STATE)[props.value] || { label: props.value, badge: 'b-neu' })
</script>

<template>
  <span :class="['badge', s.badge]" :title="s.help || null">{{ s.label }}</span>
</template>
