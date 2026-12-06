<script setup>
/* Badge for a law whose text was taken from a government source (Office of the Council of State). It says where the
   text comes from only; it is not a verification result. */
import { computed } from 'vue'
import { hostOf, isOfficialText } from '@/subsystems/law-repository/lib/officialSource'

const props = defineProps({ law: { type: Object, default: null } })
const show = computed(() => isOfficialText(props.law))
</script>

<template>
  <span v-if="show" class="badge b-sage" :title="`ข้อความตัวบทนำเข้าจาก ${hostOf(law.sourceUrl)} · ไม่ใช่ผลการตรวจสอบความถูกต้องของสรุป`">ตัวบทจากแหล่งทางราชการ</span>
</template>
