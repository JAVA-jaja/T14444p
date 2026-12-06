<script setup>
/* 3.6 / 3.7 Verification history, newest first. Separate from the edit history. */
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import LawSelect from '@/subsystems/law-repository/components/LawSelect.vue'
import VerificationTable from '@/subsystems/law-repository/components/VerificationTable.vue'
import { repo } from '@/subsystems/law-repository/store/repository'
import { TARGET_LABEL } from '@/subsystems/law-repository/config/lookups'

const route = useRoute()
const router = useRouter()
const f = computed(() => ({ law: route.query.law || '', type: route.query.type || '', res: route.query.res || '' }))
const set = (k, v) => router.replace({ query: { ...route.query, [k]: v || undefined } })
const records = computed(() => repo.verifications
  .filter(v => (!f.value.law || v.lawId === f.value.law) && (!f.value.res || v.result === f.value.res) && (!f.value.type || v.target === f.value.type))
  .sort((a, b) => b.verifiedAt.localeCompare(a.verifiedAt)))
</script>

<template>
  <PageHeader title="ประวัติการตรวจสอบความถูกต้อง" sub="บันทึกผลการตรวจสอบเรียงจากล่าสุด แยกจากประวัติการแก้ไขข้อมูล"
              :crumbs="[{ label: 'หน้าหลัก', to: { name: 'home' } }, { label: 'ประวัติการตรวจสอบ' }]" />
  <div class="toolbar">
    <FormField id="vh-law" label="กฎหมาย" style="flex:2 1 280px"><LawSelect id="vh-law" all-label="ทุกกฎหมาย" :model-value="f.law" @update:model-value="v => set('law', v)" /></FormField>
    <FormField id="vh-type" label="ประเภทข้อมูล" style="flex:1 1 180px">
      <select id="vh-type" class="select" :value="f.type" @change="set('type', $event.target.value)"><option value="">ทุกประเภท</option><option v-for="(l, k) in TARGET_LABEL" :key="k" :value="k">{{ l }}</option></select>
    </FormField>
    <FormField id="vh-res" label="ผลการตรวจสอบ" style="flex:1 1 160px">
      <select id="vh-res" class="select" :value="f.res" @change="set('res', $event.target.value)"><option value="">ทุกผล</option><option value="pass">ผ่าน</option><option value="fail">ไม่ผ่าน</option></select>
    </FormField>
  </div>
  <template v-if="records.length">
    <p class="cap t2 num">{{ records.length }} รายการ</p>
    <VerificationTable :records="records" />
  </template>
  <StateBlock v-else title="ยังไม่มีประวัติการตรวจสอบ" :message="f.law ? 'กฎหมายที่เลือกยังไม่เคยได้รับการตรวจสอบความถูกต้อง' : 'ไม่มีรายการที่ตรงกับตัวกรอง'" />
</template>
