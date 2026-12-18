<script setup>
/* "ฉบับปัจจุบัน · ฉบับที่ n" or "ฉบับเก่า · ฉบับที่ n". `forSummary` labels it as the summary of that version. */
import { computed } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import { currentVersion } from '@/subsystems/law-repository/store/repository'

const props = defineProps({
  law: { type: Object, required: true },
  no: { type: Number, required: true },
  forSummary: Boolean
})
const isCurrent = computed(() => props.no === currentVersion(props.law).no)
const prefix = computed(() => (props.forSummary ? 'สรุปของ' : ''))
</script>

<template>
  <span v-if="isCurrent" class="ver cur"><AppIcon name="check" :size="14" />{{ prefix }}ฉบับปัจจุบัน · ฉบับที่ {{ no }}</span>
  <span v-else class="ver old"><AppIcon name="history" :size="14" />{{ prefix }}ฉบับเก่า · ฉบับที่ {{ no }}</span>
</template>
