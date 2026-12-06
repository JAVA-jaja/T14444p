<script setup>
/* Dropdown of all laws, used by many admin / verification pages. */
import { repo } from '@/subsystems/law-repository/store/repository'

defineProps({
  id: { type: String, required: true },
  modelValue: { type: String, default: '' },
  allLabel: { type: String, default: '' } // when set, adds an "all laws" option with value ''
})
defineEmits(['update:modelValue'])
</script>

<template>
  <select :id="id" class="select" :value="modelValue" @change="$emit('update:modelValue', $event.target.value)">
    <option v-if="allLabel" value="">{{ allLabel }}</option>
    <option v-for="l in repo.laws" :key="l.id" :value="l.id">{{ l.name }}</option>
  </select>
</template>
