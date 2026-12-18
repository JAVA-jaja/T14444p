<script setup>
import { computed } from 'vue'
import { getStatusMeta } from '../services/plantService'

const props = defineProps({
  status: { type: String, required: true }
})

const meta = computed(() => getStatusMeta(props.status))
</script>

<template>
  <span :class="['badge', meta.badgeClass]">{{ meta.label }}</span>
</template>
