<script setup>
/* U6: one saved check as a pop-up, shown from its snapshot (not re-evaluated). */
import { ref, watch } from 'vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import DetailDialog from '@/shared/ui/DetailDialog.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import CheckResultPanel from './CheckResultPanel.vue'
import PermitBadge from './PermitBadge.vue'
import { useDetailQuery } from '@/shared/composables/useDetailQuery'
import { plantCheckApi } from '@/subsystems/plant-activity/services/plantCheckApi'
import { activityLabel } from '@/subsystems/plant-activity/config/lookups'
import { fmtDT } from '@/shared/utils/format'

const props = defineProps({ id: { type: String, required: true } })
const { close } = useDetailQuery('record')
const record = ref(null)
const error = ref(null)
async function load () {
  const id = props.id
  error.value = null; record.value = null
  try { const r = await plantCheckApi.getMyCheck(id); if (id === props.id) record.value = r } catch (e) { if (id === props.id) error.value = e }
}
watch(() => props.id, load, { immediate: true })
</script>

<template>
  <DetailDialog title="รายละเอียดผลการตรวจสอบ" :sub="record ? `บันทึกเมื่อ ${fmtDT(record.savedAt)}` : ''" @close="close">
    <template v-if="record" #tags>
      <span class="tag">{{ record.result.input.plantName }}</span><span class="tag">{{ activityLabel(record.result.input.activity) }}</span>
      <span v-if="record.result.input.countryName" class="tag">{{ record.result.input.countryName }}</span><PermitBadge :value="record.result.overall" />
    </template>
    <StateBlock v-if="error" :kind="error.status === 404 ? 'empty' : 'error'"
                :title="error.status === 404 ? 'ไม่พบผลการตรวจสอบที่เลือก' : 'ไม่สามารถแสดงข้อมูลประวัติได้'"
                :message="error.status === 404 ? 'รายการนี้ไม่มีอยู่ในประวัติการตรวจสอบของคุณ' : 'กรุณาลองใหม่อีกครั้ง'">
      <BaseButton v-if="error.status !== 404" icon="refresh" @click="load">ลองใหม่อีกครั้ง</BaseButton>
    </StateBlock>
    <StateBlock v-else-if="!record" kind="loading" title="กำลังโหลดผลการตรวจสอบ…" />
    <template v-else>
      <InfoBanner tone="neu" icon="history" title="แสดงตามข้อมูล ณ วันที่เรียกดูผล" message="ผลนี้บันทึกพร้อมเวอร์ชันของข้อกำหนดที่ใช้ในขณะนั้น จะไม่เปลี่ยนแม้ข้อกำหนดถูกแก้ไขภายหลัง" />
      <CheckResultPanel :result="record.result" />
    </template>
    <template v-if="record" #actions>
      <BaseButton variant="ghost" icon="chevron-right" :to="{ name: 'plant.history-detail', params: { id: record.id } }">เปิดเต็มหน้า</BaseButton>
      <BaseButton icon="file-text" :to="{ name: 'plant.print', params: { id: record.id } }">พิมพ์ผล</BaseButton>
    </template>
  </DetailDialog>
</template>
