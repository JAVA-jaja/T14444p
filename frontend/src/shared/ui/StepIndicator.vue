<script setup>
/* Step indicator for multi-step flows. `steps`: [{ key, label, skipped? }]; `current`: key of the current step. */
import { computed } from 'vue'
import AppIcon from './AppIcon.vue'

const props = defineProps({
  steps: { type: Array, required: true },
  current: { type: String, required: true }
})
const idx = computed(() => props.steps.findIndex(s => s.key === props.current))
const stateOf = i => (props.steps[i].skipped ? 'skipped' : i < idx.value ? 'done' : i === idx.value ? 'current' : 'todo')
</script>

<template>
  <ol class="steps" aria-label="ขั้นตอน">
    <li v-for="(s, i) in steps" :key="s.key" :class="['step', stateOf(i)]" :aria-current="stateOf(i) === 'current' ? 'step' : null">
      <span class="num"><AppIcon v-if="stateOf(i) === 'done'" name="check" :size="14" /><template v-else>{{ i + 1 }}</template></span>
      <span class="lbl">{{ s.label }}<small v-if="s.skipped"> (ไม่ต้องระบุ)</small></span>
    </li>
  </ol>
</template>
