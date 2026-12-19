<script setup>
/* Verification status: pass | pending | fail | none — icon + text, never colour alone. */
import AppIcon from '@/shared/ui/AppIcon.vue'
import { VERIFICATION_STATUS } from '@/subsystems/law-repository/config/lookups'

defineProps({
  status: { type: String, required: true },
  extra: { type: String, default: '' },
  label: { type: String, default: '' } // overrides the default label (e.g. "ผ่าน")
})
</script>

<template>
  <span :class="['vs', status]"><AppIcon :name="VERIFICATION_STATUS[status].icon" :size="16" />{{ label || VERIFICATION_STATUS[status].label }}<template v-if="extra"> · {{ extra }}</template></span>
</template>
