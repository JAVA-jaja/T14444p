<script setup>
/* U8: list of requirements → add a new one, or open one to see / edit it. Filter by text, state and jurisdiction. */
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import DemoDataNotice from '@/subsystems/plant-activity/components/PlantDataNotice.vue'
import StateBadge from '@/subsystems/plant-activity/components/StateBadge.vue'
import PermitBadge from '@/subsystems/plant-activity/components/PermitBadge.vue'
import { plantAdminApi } from '@/subsystems/plant-activity/services/plantCheckApi'
import { plantRegistryApi } from '@/shared/services/plantRegistryApi'
import { JURISDICTION, REQUIREMENT_STATE, activityLabel } from '@/subsystems/plant-activity/config/lookups'
import { useDetailQuery } from '@/shared/composables/useDetailQuery'
import { fmtD } from '@/shared/utils/format'

const route = useRoute()
const router = useRouter()
const { link: openReq } = useDetailQuery('req')
const rows = ref(null)
const error = ref('')
const q = ref('')
const jur = ref('')
const state = computed({
  get: () => String(route.query.state || ''),
  set: v => router.replace({ query: v ? { state: v } : {} })
})
async function load () {
  error.value = ''; rows.value = null
  try { rows.value = await plantAdminApi.listRequirements() } catch (e) { error.value = e.message || 'ไม่สามารถโหลดรายการข้อกำหนดได้' }
}
onMounted(() => { load(); plantRegistryApi.listPlants().catch(() => {}) }) // names for nameOf(); on failure the plantId is shown

const SHOWN = 4 // plants listed as tags; the rest are in the pop-up
const plantName = id => plantRegistryApi.nameOf(id)
const shown = computed(() => (rows.value || []).filter(r =>
  (!q.value.trim() || `${r.code} ${r.title} ${r.plantIds.map(plantName).join(' ')}`.toLowerCase().includes(q.value.trim().toLowerCase())) &&
  (!jur.value || r.jurisdiction === jur.value) && (!state.value || r.state === state.value)))
</script>

<template>
  <PageHeader title="จัดการข้อกำหนด" sub="ข้อกำหนดที่ใช้ตรวจสอบกิจกรรมของเกษตรกร · เลือกรายการเพื่อดูหรือแก้ไข"
              :crumbs="[{ label: 'หน้าหลัก', to: { name: 'plant.home' } }, { label: 'จัดการข้อกำหนด' }]">
    <template #actions><BaseButton icon="plus" :to="{ name: 'plant.requirement-form' }">เพิ่มข้อกำหนด</BaseButton></template>
  </PageHeader>
  <DemoDataNotice />

  <div class="toolbar">
    <FormField id="rq-q" label="ค้นหา" style="flex:2 1 260px">
      <div class="inwrap"><AppIcon name="search" /><input id="rq-q" v-model="q" class="input" placeholder="รหัส ชื่อข้อกำหนด หรือชื่อพืช"></div>
    </FormField>
    <FormField id="rq-state" label="สถานะ" style="flex:1 1 180px">
      <select id="rq-state" v-model="state" class="select"><option value="">ทุกสถานะ</option><option v-for="(s, k) in REQUIREMENT_STATE" :key="k" :value="k">{{ s.label }}</option></select>
    </FormField>
    <FormField id="rq-jur" label="เขตอำนาจ" style="flex:1 1 180px">
      <select id="rq-jur" v-model="jur" class="select"><option value="">ทั้งหมด</option><option v-for="(l, k) in JURISDICTION" :key="k" :value="k">{{ l }}</option></select>
    </FormField>
  </div>

  <StateBlock v-if="error" kind="error" title="ไม่สามารถโหลดรายการข้อกำหนดได้" :message="error"><BaseButton icon="refresh" @click="load">ลองอีกครั้ง</BaseButton></StateBlock>
  <StateBlock v-else-if="!rows" kind="loading" title="กำลังโหลด…" />
  <StateBlock v-else-if="!shown.length" :title="rows.length ? 'ไม่พบข้อกำหนดที่ตรงกับตัวกรอง' : 'ยังไม่มีข้อกำหนดในระบบ'" :message="rows.length ? 'ลองเปลี่ยนคำค้นหรือตัวกรอง' : 'เริ่มจากปุ่ม “เพิ่มข้อกำหนด”'" />
  <div v-else class="tbl-wrap cards">
    <table class="tbl cards">
      <thead><tr><th>ข้อกำหนด</th><th>ใช้กับ</th><th>ผลด้านการขออนุญาต</th><th>สถานะ</th><th>ฉบับที่ใช้อยู่</th><th>การดำเนินการ</th></tr></thead>
      <tbody>
        <tr v-for="r in shown" :key="r.id">
          <td class="name" data-label="ข้อกำหนด">{{ r.code }} · {{ r.title }}<div><span class="tag">{{ JURISDICTION[r.jurisdiction] }}</span></div></td>
          <td data-label="ใช้กับ">
            <span v-if="!r.plantIds.length" class="nil">ยังไม่ได้กำหนด</span>
            <template v-else><div class="stack s8"><div class="tags"><span v-for="p in r.plantIds.slice(0, SHOWN)" :key="p" class="tag plant">{{ plantName(p) }}</span><span v-if="r.plantIds.length > SHOWN" class="tag plant" :title="r.plantIds.map(plantName).join(', ')">+{{ r.plantIds.length - SHOWN }}</span></div>
              <div class="tags"><span v-for="a in r.activities" :key="a" class="tag">{{ activityLabel(a) }}</span></div></div></template>
          </td>
          <td data-label="ผลด้านการขออนุญาต"><PermitBadge :value="r.permit" /></td>
          <td data-label="สถานะ">
            <div class="stack" style="gap:4px;align-items:flex-start"><StateBadge kind="requirement" :value="r.state" /><span v-if="r.draftNo" class="badge b-warn">มีร่างฉบับที่ {{ r.draftNo }}</span><span v-if="r.lawAlerts?.length" class="badge b-err" :title="r.lawAlerts.map(a => `${a.lawId} ${a.message}`).join('\n')">กฎหมายที่อ้างอิงเปลี่ยน · ต้องตรวจทาน</span></div>
          </td>
          <td data-label="ฉบับที่ใช้อยู่" class="num"><template v-if="r.inUseNo">ฉบับที่ {{ r.inUseNo }} · {{ fmtD(r.inUseFrom) }}</template><span v-else class="nil">ไม่มี</span></td>
          <td>
            <div class="row" style="gap:4px;flex-wrap:nowrap">
              <BaseButton variant="ghost" icon="pencil" :to="{ name: 'plant.requirement-form', params: { id: r.id } }">แก้ไข</BaseButton>
              <BaseButton variant="outline" icon="eye" :to="openReq(r.id)">ดู</BaseButton>
            </div>
          </td>
        </tr>
      </tbody>
    </table>
  </div>
  <p class="cap t2">กิจกรรมมี 4 แบบคงที่ตามขอบเขตระบบ (เก็บเมล็ดไว้ใช้เอง แลกเปลี่ยน ขาย ส่งออก) · ข้อมูลพืชและพันธุ์อ่านจากทะเบียนพันธุ์พืช</p>
</template>
