<script setup>
import { topicName } from '@/subsystems/law-repository/store/repository'

defineProps({ ids: { type: Array, required: true } })
</script>

<template>
  <div class="tags">
    <template v-if="ids.length"><span v-for="t in ids" :key="t" class="tag">{{ topicName(t) }}</span></template>
    <span v-else class="muted cap">ไม่มี</span>
  </div>
</template>
