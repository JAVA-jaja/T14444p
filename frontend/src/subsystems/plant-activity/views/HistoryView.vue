<script setup>
/* U6: the signed-in farmer's saved checks (own records only — filtered by the API). */
import { onMounted, ref } from 'vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import DemoDataNotice from '@/subsystems/plant-activity/components/PlantDataNotice.vue'
import PermitBadge from '@/subsystems/plant-activity/components/PermitBadge.vue'
import { plantCheckApi } from '@/subsystems/plant-activity/services/plantCheckApi'
import { activityLabel } from '@/subsystems/plant-activity/config/lookups'
import { useDetailQuery } from '@/shared/composables/useDetailQuery'
import { fmtDT } from '@/shared/utils/format'

const { link: openRecord } = useDetailQuery('record')
const rows = ref(null)
const failed = ref(false)
async function load () {
  failed.value = false; rows.value = null
  try { rows.value = await plantCheckApi.listMyChecks() } catch { failed.value = true }
}
onMounted(load)
</script>

<template>
  <PageHeader title="ประวัติการตรวจสอบ" sub="ผลการตรวจสอบที่คุณบันทึกไว้ แสดงตามข้อมูล ณ วันที่เรียกดูผล"
              :crumbs="[{ label: 'หน้าหลัก', to: { name: 'plant.home' } }, { label: 'ประวัติการตรวจสอบ' }]">
    <template #actions><BaseButton icon="clipboard-check" :to="{ name: 'plant.check' }">ตรวจสอบข้อกำหนด</BaseButton></template>
  </PageHeader>
  <DemoDataNotice />

  <StateBlock v-if="failed" kind="error" title="ไม่สามารถแสดงข้อมูลประวัติได้" message="ไม่สามารถเชื่อมต่อระบบได้ในขณะนี้ กรุณาลองใหม่อีกครั้ง">
    <BaseButton icon="refresh" @click="load">ลองใหม่อีกครั้ง</BaseButton>
  </StateBlock>
  <StateBlock v-else-if="!rows" kind="loading" title="กำลังโหลดประวัติการตรวจสอบ…" />
  <StateBlock v-else-if="!rows.length" title="ยังไม่มีข้อมูลประวัติการตรวจสอบ" message="เมื่อคุณตรวจสอบข้อกำหนดและกดบันทึกผล รายการจะแสดงที่นี่">
    <BaseButton icon="clipboard-check" :to="{ name: 'plant.check' }">เริ่มตรวจสอบข้อกำหนด</BaseButton>
  </StateBlock>
  <template v-else>
    <p class="cap t2 num">{{ rows.length }} รายการ</p>
    <div class="tbl-wrap cards">
      <table class="tbl cards">
        <thead><tr><th>วันที่เรียกดูผล</th><th>ชนิดพืช</th><th>กิจกรรม</th><th>ผลการตรวจสอบ</th><th><span class="sr">การดำเนินการ</span></th></tr></thead>
        <tbody>
          <tr v-for="h in rows" :key="h.id">
            <td data-label="วันที่เรียกดูผล" class="num strong">{{ fmtDT(h.result.checkedAt) }}</td>
            <td class="name" data-label="ชนิดพืช">{{ h.result.input.plantName }}<div v-if="h.result.input.varietyName" class="cap t2" style="font-weight:400">{{ h.result.input.varietyName }}</div></td>
            <td data-label="กิจกรรม"><div class="tags"><span class="tag">{{ activityLabel(h.result.input.activity) }}</span><span v-if="h.result.input.countryName" class="tag">{{ h.result.input.countryName }}</span></div></td>
            <td data-label="ผลการตรวจสอบ"><PermitBadge :value="h.result.overall" /></td>
            <td>
              <div class="row" style="gap:4px;flex-wrap:nowrap">
                <BaseButton variant="outline" icon="eye" :to="openRecord(h.id)">ดูรายละเอียด</BaseButton>
                <BaseButton variant="ghost" icon="file-text" :to="{ name: 'plant.print', params: { id: h.id } }">พิมพ์</BaseButton>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </template>
</template>
