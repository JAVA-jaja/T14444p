<script setup>
/* 3.3 Edit history: who, when, type, details (before/after). Separate from verification history. */
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import LawSelect from '@/subsystems/law-repository/components/LawSelect.vue'
import EditHistoryTable from '@/subsystems/law-repository/components/EditHistoryTable.vue'
import { repo } from '@/subsystems/law-repository/store/repository'

const route = useRoute()
const router = useRouter()
const lawFilter = computed(() => route.query.law || '')
const edits = computed(() => repo.edits.filter(e => !lawFilter.value || e.lawId === lawFilter.value).sort((a, b) => b.editedAt.localeCompare(a.editedAt)))
const setLaw = id => router.replace({ query: id ? { law: id } : {} })
</script>

<template>
  <PageHeader title="ประวัติการแก้ไข" sub="บันทึกการเปลี่ยนแปลงข้อมูลกฎหมายโดยผู้ดูแลระบบ คลิกแถวเพื่อดูรายละเอียดก่อนและหลังแก้ไข"
              :crumbs="[{ label: 'หน้าหลัก', to: { name: 'home' } }, { label: 'ประวัติการแก้ไข' }]" />
  <InfoBanner title="ประวัติการแก้ไข ≠ ประวัติการตรวจสอบ" message="หน้านี้แสดงเฉพาะการแก้ไขข้อมูล ผลการตรวจสอบความถูกต้องดูได้ที่หน้า “ประวัติการตรวจสอบ”" />
  <div class="toolbar">
    <FormField id="eh-law" label="กรองตามกฎหมาย" style="flex:1 1 320px"><LawSelect id="eh-law" all-label="ทุกกฎหมาย" :model-value="lawFilter" @update:model-value="setLaw" /></FormField>
    <BaseButton variant="ghost" icon="history" :to="{ name: 'vhistory' }">ไปที่ประวัติการตรวจสอบ</BaseButton>
  </div>
  <EditHistoryTable v-if="edits.length" :edits="edits" />
  <StateBlock v-else title="ยังไม่มีประวัติการแก้ไข" message="กฎหมายที่เลือกยังไม่เคยถูกแก้ไข" />
</template>
