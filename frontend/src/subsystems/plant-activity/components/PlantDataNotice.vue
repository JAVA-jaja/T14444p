<script setup>
/* Data notice of ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม. Without the backend: demo data in the browser. With the backend
   the demo requirements were removed (2026-12-06): requirements are the ones an Admin enters, citing laws of the law
   repository. Plants/varieties come from ระบบทะเบียนพันธุ์พืช, whose
   starting rows are the team's examples, not checked against an official registry — so the notice stays for that part.
   The country list is real reference data (ISO 3166-1), so the notice does not call it demo data. */
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import { PLANT_REGISTRY_USE_MOCK } from '@/shared/services/plantRegistryApi'
import { PLANT_CHECK_USE_MOCK } from '@/subsystems/plant-activity/services/plantCheckApi'

const message = PLANT_CHECK_USE_MOCK
  ? 'ข้อมูลในหน้านี้เป็นข้อมูลตัวอย่างเพื่อการสาธิต ไม่ใช่ข้อกำหนดหรือข้อมูลกฎหมายจริง ยังไม่ได้เชื่อมต่อ API ของระบบ'
  : 'ข้อกำหนดในระบบบันทึกโดยผู้ดูแลระบบ อ้างอิงกฎหมายจริงในคลังกฎหมาย และต้องผ่านการตรวจทานก่อนเผยแพร่ · ' +
    (PLANT_REGISTRY_USE_MOCK ? 'ชนิดพืชและพันธุ์ยังเป็นข้อมูลสาธิต' : 'พันธุ์พืชมาจากระบบทะเบียนพันธุ์พืช ซึ่งยังไม่ได้ตรวจกับทะเบียนทางการ') +
    ' (รายชื่อประเทศเป็นข้อมูลจริงตาม ISO 3166-1)'
const title = PLANT_CHECK_USE_MOCK ? 'ข้อมูลสาธิต' : PLANT_REGISTRY_USE_MOCK ? 'ข้อมูลพืชยังเป็นข้อมูลสาธิต' : 'ข้อมูลพันธุ์พืชยังไม่ได้ตรวจกับทะเบียนทางการ'
</script>

<template>
  <InfoBanner class="demo-banner no-print" tone="warn" icon="alert-circle" :title="title" :message="message" />
</template>
