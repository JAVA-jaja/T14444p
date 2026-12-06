<script setup>
/* Permit outcome of a requirement: required | conditional | not_required | none (icon + text). */
import AppIcon from '@/shared/ui/AppIcon.vue'
import { PERMIT } from '@/subsystems/plant-activity/config/lookups'

defineProps({ value: { type: String, required: true } })
</script>

<template>
  <span :class="['badge', PERMIT[value].badge]" style="gap:4px"><AppIcon :name="PERMIT[value].icon" :size="14" />{{ PERMIT[value].label }}</span>
</template>
