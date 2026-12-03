<script setup>
/* Empty / loading / error / no-access state with a way forward (actions slot). */
import { computed } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'

const props = defineProps({
  kind: { type: String, default: 'empty' }, // empty | loading | error | lock | waiting
  title: { type: String, required: true },
  message: { type: String, default: '' }
})
const icon = computed(() => ({ loading: 'loader', error: 'alert-circle', lock: 'lock', waiting: 'clock' }[props.kind] || 'inbox'))
</script>

<template>
  <div :class="['state', { err: kind === 'error' }]" :role="kind === 'error' ? 'alert' : 'status'">
    <div class="circ"><AppIcon :name="icon" :size="28" :spin="kind === 'loading'" /></div>
    <h3>{{ title }}</h3>
    <p v-if="message">{{ message }}</p>
    <div v-if="$slots.default" class="actions"><slot /></div>
  </div>
</template>
