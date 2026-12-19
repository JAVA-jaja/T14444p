<script setup>
/* Data notice of ระบบคลังกฎหมายและมาตรฐาน. Without the backend: demo data in the browser. With the backend the demo laws
   were removed (2026-12-06): the laws are real texts imported from สำนักงานคณะกรรมการกฤษฎีกา or entered by an Admin,
   plant names come from the platform's table of plants (6 plants the team prepared). */
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import { LAW_USE_MOCK } from '@/subsystems/law-repository/services/lawRepositoryApi'

const message = LAW_USE_MOCK
  ? 'ข้อมูลในระบบนี้เป็นข้อมูลตัวอย่างเพื่อการสาธิต ไม่ใช่ตัวบทกฎหมายทางการ ยังไม่ได้เชื่อมต่อ API ของระบบ'
  : 'ตัวบทกฎหมายในคลังเป็นข้อมูลจริงที่นำเข้าจากสำนักงานคณะกรรมการกฤษฎีกา (searchlaw.ocs.go.th) หรือที่ผู้ดูแลระบบบันทึก ควรดูผลการตรวจสอบความถูกต้องประกอบ · ชื่อพืชมาจากรายการพืชที่ทีมเตรียมไว้'
const title = LAW_USE_MOCK ? 'ข้อมูลสาธิต' : 'ที่มาของข้อมูล'
</script>

<template>
  <InfoBanner class="demo-banner no-print" tone="warn" icon="alert-circle" :title="title" :message="message" />
</template>
