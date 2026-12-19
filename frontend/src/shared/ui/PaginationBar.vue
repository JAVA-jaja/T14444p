<script setup>
import { computed } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'

const props = defineProps({
  total: { type: Number, required: true },
  page: { type: Number, required: true },
  perPage: { type: Number, default: 10 }
})
const emit = defineEmits(['update:page'])
const pages = computed(() => Math.max(1, Math.ceil(props.total / props.perPage)))
const from = computed(() => (props.total ? (props.page - 1) * props.perPage + 1 : 0))
const to = computed(() => Math.min(props.total, props.page * props.perPage))
</script>

<template>
  <div class="pager">
    <span class="cap t2 num">แสดง {{ from }}–{{ to }} จาก {{ total }} รายการ</span>
    <div class="pg">
      <button type="button" :disabled="page <= 1" aria-label="หน้าก่อนหน้า" @click="emit('update:page', page - 1)"><AppIcon name="chevron-left" :size="16" /></button>
      <button v-for="n in pages" :key="n" type="button" :aria-current="n === page ? 'page' : null" @click="emit('update:page', n)">{{ n }}</button>
      <button type="button" :disabled="page >= pages" aria-label="หน้าถัดไป" @click="emit('update:page', page + 1)"><AppIcon name="chevron-right" :size="16" /></button>
    </div>
  </div>
</template>
