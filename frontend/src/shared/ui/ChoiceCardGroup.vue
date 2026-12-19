<script setup>
/* Radio buttons shown as cards (uses the .choice style). options: [{ value, label, description?, icon? }] */
import { useId } from 'vue'
import AppIcon from './AppIcon.vue'

defineProps({
  name: { type: String, required: true },
  options: { type: Array, required: true },
  modelValue: { type: [String, Number], default: '' },
  label: { type: String, required: true }, // accessible group name
  invalid: Boolean
})
defineEmits(['update:modelValue'])
/* The radio is named by its label only; the description is announced separately. Otherwise the name ends with
   the plant code, and Playwright codegen drops trailing digits ("… PLT-000502" was recorded as "… PLT-"). */
const uid = useId()
</script>

<template>
  <div class="choice-grid" role="radiogroup" :aria-label="label" :aria-invalid="invalid || null">
    <label v-for="(o, i) in options" :key="o.value" class="choice">
      <input type="radio" :name="name" :value="o.value" :checked="modelValue === o.value"
             :aria-labelledby="`${uid}-l${i}`" :aria-describedby="o.description ? `${uid}-d${i}` : null" @change="$emit('update:modelValue', o.value)">
      <span class="stack" style="gap:2px">
        <span :id="`${uid}-l${i}`" class="strong row" style="gap:6px;flex-wrap:nowrap"><AppIcon v-if="o.icon" :name="o.icon" :size="18" />{{ o.label }}</span>
        <span v-if="o.description" :id="`${uid}-d${i}`" class="cap t2">{{ o.description }}</span>
      </span>
    </label>
  </div>
</template>
