<script setup>
/* Radio buttons shown as cards (uses the .choice style). options: [{ value, label, description?, icon? }] */
import AppIcon from './AppIcon.vue'

defineProps({
  name: { type: String, required: true },
  options: { type: Array, required: true },
  modelValue: { type: [String, Number], default: '' },
  label: { type: String, required: true }, // accessible group name
  invalid: Boolean
})
defineEmits(['update:modelValue'])
</script>

<template>
  <div class="choice-grid" role="radiogroup" :aria-label="label" :aria-invalid="invalid || null">
    <label v-for="o in options" :key="o.value" class="choice">
      <input type="radio" :name="name" :value="o.value" :checked="modelValue === o.value" @change="$emit('update:modelValue', o.value)">
      <span class="stack" style="gap:2px">
        <span class="strong row" style="gap:6px;flex-wrap:nowrap"><AppIcon v-if="o.icon" :name="o.icon" :size="18" />{{ o.label }}</span>
        <span v-if="o.description" class="cap t2">{{ o.description }}</span>
      </span>
    </label>
  </div>
</template>
