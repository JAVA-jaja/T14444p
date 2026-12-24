<script setup>
import { computed } from 'vue'
import { getCertStatusMeta } from '../services/certificateService'

const props = defineProps({
  status: { type: String, required: true }
})

const meta = computed(() => getCertStatusMeta(props.status))
</script>

<template>
  <span :class="['badge', meta.badgeClass]">{{ meta.label }}</span>
</template>
