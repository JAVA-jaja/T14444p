<script setup>
/* Data notice of ระบบคลังกฎหมายและมาตรฐาน. Without the backend: demo data in the browser. With the backend the demo laws
   were removed (2026-12-06): the laws are real texts imported from สำนักงานคณะกรรมการกฤษฎีกา or entered by an Admin,
   but plant names still come from the demo plant registry — so the notice stays for that part. */
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import { LAW_USE_MOCK } from '@/subsystems/law-repository/services/lawRepositoryApi'

const message = LAW_USE_MOCK
  ? 'ข้อมูลในระบบนี้เป็นข้อมูลตัวอย่างเพื่อการสาธิต ไม่ใช่ตัวบทกฎหมายทางการ ยังไม่ได้เชื่อมต่อ API ของระบบ'
  : 'ตัวบทกฎหมายในคลังเป็นข้อมูลจริงที่นำเข้าจากสำนักงานคณะกรรมการกฤษฎีกา (searchlaw.ocs.go.th) หรือที่ผู้ดูแลระบบบันทึก ควรดูผลการตรวจสอบความถูกต้องประกอบ · ชื่อพืชยังมาจากทะเบียนพืชจำลอง (ข้อมูลสาธิต)'
const title = LAW_USE_MOCK ? 'ข้อมูลสาธิต' : 'ข้อมูลพืชยังเป็นข้อมูลสาธิต'
</script>

<template>
  <InfoBanner class="demo-banner no-print" tone="warn" icon="alert-circle" :title="title" :message="message" />
</template>
