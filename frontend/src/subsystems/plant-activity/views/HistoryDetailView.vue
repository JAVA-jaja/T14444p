<script setup>
/* U6 detail + U7 print: one saved check, shown from its snapshot (not re-evaluated). */
import { onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import DemoDataNotice from '@/subsystems/plant-activity/components/PlantDataNotice.vue'
import PrintLayout from '@/shared/ui/PrintLayout.vue'
import CheckResultPanel from '@/subsystems/plant-activity/components/CheckResultPanel.vue'
import { plantCheckApi, PLANT_CHECK_USE_MOCK } from '@/subsystems/plant-activity/services/plantCheckApi'
import { DISCLAIMER } from '@/subsystems/plant-activity/config/lookups'
import { fmtDT } from '@/shared/utils/format'

const props = defineProps({ print: Boolean }) // true on /plant/print/:id
const route = useRoute()
const record = ref(null)
const error = ref(null)
async function load () {
  error.value = null; record.value = null
  try { record.value = await plantCheckApi.getMyCheck(route.params.id) } catch (e) { error.value = e }
}
onMounted(load)
// The same page instance is reused when only the id in the URL changes — load the new record.
watch(() => route.params.id, (id, old) => { if (id && id !== old) load() })
const doPrint = () => window.print()
</script>

<template>
  <PageHeader :title="props.print ? 'พิมพ์ผลการตรวจสอบ' : 'รายละเอียดผลการตรวจสอบ'" :sub="record ? `รายการ ${record.id} · บันทึกเมื่อ ${fmtDT(record.savedAt)}` : ''"
              :crumbs="[{ label: 'หน้าหลัก', to: { name: 'plant.home' } }, { label: 'ประวัติการตรวจสอบ', to: { name: 'plant.history' } }, { label: props.print ? 'พิมพ์ผลการตรวจสอบ' : 'รายละเอียด' }]">
    <template #actions>
      <BaseButton variant="outline" icon="arrow-left" :to="{ name: 'plant.history' }">กลับไปประวัติ</BaseButton>
      <BaseButton v-if="record" icon="file-text" @click="doPrint">{{ props.print ? 'สั่งพิมพ์' : 'พิมพ์ผล' }}</BaseButton>
    </template>
  </PageHeader>
  <DemoDataNotice />

  <StateBlock v-if="error" :kind="error.status === 404 ? 'empty' : 'error'"
              :title="error.status === 404 ? 'ไม่พบผลการตรวจสอบที่เลือก' : 'ไม่สามารถแสดงข้อมูลประวัติได้'"
              :message="error.status === 404 ? 'รายการนี้ไม่มีอยู่ในประวัติการตรวจสอบของคุณ จึงไม่สามารถแสดงหรือจัดเตรียมสำหรับพิมพ์ได้' : 'กรุณาลองใหม่อีกครั้ง'">
    <BaseButton v-if="error.status !== 404" icon="refresh" @click="load">ลองใหม่อีกครั้ง</BaseButton>
    <BaseButton variant="outline" icon="history" :to="{ name: 'plant.history' }">ไปที่ประวัติการตรวจสอบ</BaseButton>
  </StateBlock>
  <StateBlock v-else-if="!record" kind="loading" title="กำลังโหลดผลการตรวจสอบ…" />
  <PrintLayout :demo="PLANT_CHECK_USE_MOCK" v-else system="ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม" :title="`ผลการตรวจสอบข้อกำหนด · รายการ ${record.id}`" :note="DISCLAIMER">
    <InfoBanner v-if="props.print" class="no-print" icon="info" title="หน้าสำหรับพิมพ์" message="กด “สั่งพิมพ์” แล้วเลือกเครื่องพิมพ์ หรือเลือก “บันทึกเป็น PDF” ในหน้าต่างพิมพ์ของเบราว์เซอร์" />
    <InfoBanner v-else class="no-print" tone="neu" icon="history" title="แสดงตามข้อมูล ณ วันที่เรียกดูผล" message="ผลนี้บันทึกพร้อมเวอร์ชันของข้อกำหนดที่ใช้ในขณะนั้น จะไม่เปลี่ยนแม้ข้อกำหนดถูกแก้ไขภายหลัง" />
    <CheckResultPanel :result="record.result" />
  </PrintLayout>
</template>
