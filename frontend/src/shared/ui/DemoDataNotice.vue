<script setup>
/* "ข้อมูลสาธิต" notice for pages that show mock data. Hidden automatically when the real API is used. */
import { USE_MOCK } from '@/shared/services/http'
import InfoBanner from './InfoBanner.vue'

defineProps({
  message: { type: String, default: 'ข้อมูลในหน้านี้เป็นข้อมูลตัวอย่างเพื่อการสาธิต ไม่ใช่ข้อกำหนดหรือข้อมูลกฎหมายจริง ยังไม่ได้เชื่อมต่อ API ของระบบ' }
})
</script>

<template>
  <InfoBanner v-if="USE_MOCK" class="demo-banner no-print" tone="warn" icon="alert-circle" title="ข้อมูลสาธิต" :message="message" />
</template>
