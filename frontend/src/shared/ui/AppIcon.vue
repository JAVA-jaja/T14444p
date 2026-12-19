<script setup>
/* Line icon from the shared icon set (src/assets/icons.js). The SVG paths are static, trusted strings. */
import { computed } from 'vue'
import { ICONS } from '@/assets/icons'

const props = defineProps({
  name: { type: String, required: true },
  size: { type: [Number, String], default: 20 }, // 14 | 16 | 18 | 20 | 24 | 28
  spin: Boolean
})
const cls = computed(() => ['i', Number(props.size) !== 20 && `s${props.size}`, props.spin && 'spin'])
</script>

<template>
  <svg :class="cls" viewBox="0 0 24 24" aria-hidden="true" v-html="ICONS[name] || ''" />
</template>
