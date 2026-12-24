<script setup>
/* Parent of every page of ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม: shows the page and its detail pop-ups.
   ?record=H1 → a saved check (farmer), ?req=R1 → a requirement (administrator),
   ?read=L1 → a law, only when ระบบคลังกฎหมายและมาตรฐาน is in this app (see services/lawCatalog.js). */
import { defineAsyncComponent } from 'vue'
import { useRoute } from 'vue-router'
import RecordDialog from '@/subsystems/plant-activity/components/RecordDialog.vue'
import RequirementDialog from '@/subsystems/plant-activity/components/RequirementDialog.vue'
import { useSession } from '@/shared/auth/session'

const route = useRoute()
const { can } = useSession()
const lawDialog = Object.values(import.meta.glob('/src/subsystems/law-repository/components/LawDetailDialog.vue'))[0]
const LawDialog = lawDialog ? defineAsyncComponent(lawDialog) : null
</script>

<template>
  <RouterView :key="route.name" />
  <RecordDialog v-if="can('plant.check') && route.query.record" :id="String(route.query.record)" />
  <RequirementDialog v-if="can('plant.manage') && route.query.req" :id="String(route.query.req)" />
  <component :is="LawDialog" v-if="LawDialog && route.query.read" />
</template>
