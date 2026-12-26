<script setup>
/* U1–U5, U7: choose plant + activity → extra information (only when relevant) → result, save, print. */
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import StepIndicator from '@/shared/ui/StepIndicator.vue'
import ChoiceCardGroup from '@/shared/ui/ChoiceCardGroup.vue'
import DemoDataNotice from '@/subsystems/plant-activity/components/PlantDataNotice.vue'
import PrintLayout from '@/shared/ui/PrintLayout.vue'
import CheckResultPanel from '@/subsystems/plant-activity/components/CheckResultPanel.vue'
import CountryPicker from '@/subsystems/plant-activity/components/CountryPicker.vue'
import { plantCheckApi, PLANT_CHECK_USE_MOCK } from '@/subsystems/plant-activity/services/plantCheckApi'
import { plantRegistryApi } from '@/shared/services/plantRegistryApi'
import { countryApi } from '@/shared/services/countryApi'
import { toast, saveFailed } from '@/shared/composables/useFeedback'
import { flow, asksVariety, needsDetails, resetFlow, confirmSelection, runCheck, saveResult } from '@/subsystems/plant-activity/composables/useCheckFlow'
import { ACTIVITIES, activityLabel, DISCLAIMER, VARIETY_UNKNOWN } from '@/subsystems/plant-activity/config/lookups'

const SYSTEM = 'ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม'
const plants = ref(null); const plantsError = ref(false)
const countries = ref([]); const varieties = ref([])
const err = ref({})
const saving = ref(false)

async function loadPlants () {
  plantsError.value = false; plants.value = null
  try { plants.value = await plantCheckApi.listPlants() } catch { plantsError.value = true }
}
onMounted(async () => {
  if (flow.step === 'result' && !flow.result && !flow.busy) resetFlow() // stale state from an earlier visit
  await loadPlants()
  countries.value = await countryApi.list().catch(() => [])
})
const varietiesLoaded = ref(false)
watch(() => [flow.step, flow.plantId, asksVariety()], async () => {
  if (flow.step !== 'details' || !asksVariety()) return
  varietiesLoaded.value = false
  varieties.value = await plantRegistryApi.listVarieties(flow.plantId).catch(() => [])
  varietiesLoaded.value = true
}, { immediate: true })
const varietyHelp = computed(() => flow.needsVariety
  ? 'ข้อกำหนดของพืชและกิจกรรมนี้แตกต่างตามพันธุ์ เลือกจากรายการพันธุ์ในทะเบียนพันธุ์พืช'
  : 'ไม่บังคับ · ข้อกำหนดบางข้อขึ้นกับว่าพันธุ์นี้ขึ้นทะเบียนหรือได้รับความคุ้มครองหรือไม่ เลือกพันธุ์เพื่อให้ระบบแสดงสถานะจากทะเบียนพันธุ์พืช')

const plantOptions = computed(() => (plants.value || []).map(p => ({ value: p.plantId, label: p.name, description: `รหัสพืช ${p.plantId}`, icon: 'leaf' })))
const plantName = computed(() => plants.value?.find(p => p.plantId === flow.plantId)?.name || flow.plantId)
const steps = computed(() => [
  { key: 'select', label: 'เลือกชนิดพืชและกิจกรรม' },
  { key: 'details', label: 'ระบุข้อมูลเพิ่มเติม', skipped: flow.step === 'result' && !needsDetails() },
  { key: 'result', label: 'ผลการตรวจสอบ' }
])
const focusErr = async () => { await nextTick(); document.querySelector('.has-err select, .has-err input, [aria-invalid="true"] input')?.focus() }

async function next () {
  const e = {}
  if (!flow.plantId) e.plantId = 'กรุณาเลือกชนิดพืช'
  if (!flow.activity) e.activity = 'กรุณาเลือกกิจกรรม'
  err.value = e
  if (Object.keys(e).length) return focusErr()
  await confirmSelection()
}
async function check () {
  const e = {}
  if (flow.activity === 'export' && !flow.countryCode) e.countryCode = 'กรุณาระบุประเทศปลายทาง'
  err.value = e
  if (Object.keys(e).length) return focusErr()
  await runCheck()
}
function backToSelect () { flow.step = 'select'; err.value = {} }
function backFromResult () { flow.step = needsDetails() ? 'details' : 'select'; flow.result = null; flow.error = null }
function startOver () { resetFlow(); err.value = {} }
async function save () {
  saving.value = true
  try { const id = await saveResult(); toast('ok', 'บันทึกผลการตรวจสอบแล้ว', `ดูได้ที่ประวัติการตรวจสอบ · รายการ ${id}`) } catch (e) { saveFailed(e) } finally { saving.value = false }
}
const print = () => window.print()
</script>

<template>
  <PageHeader title="ตรวจสอบข้อกำหนด" sub="เลือกชนิดพืชและกิจกรรม แล้วระบบจะแสดงข้อกำหนด เงื่อนไข และเอกสารที่ต้องเตรียม"
              :crumbs="[{ label: 'หน้าหลัก', to: { name: 'plant.home' } }, { label: 'ตรวจสอบข้อกำหนด' }]" />
  <DemoDataNotice />
  <StepIndicator class="no-print" :steps="steps" :current="flow.step" />

  <!-- ขั้นที่ 1 · U1 -->
  <template v-if="flow.step === 'select'">
    <StateBlock v-if="plantsError" kind="error" title="ไม่สามารถโหลดรายการชนิดพืชได้" message="ไม่สามารถเชื่อมต่อระบบทะเบียนพันธุ์พืชได้ในขณะนี้ กรุณาลองใหม่อีกครั้ง">
      <BaseButton icon="refresh" @click="loadPlants">ลองใหม่อีกครั้ง</BaseButton>
    </StateBlock>
    <StateBlock v-else-if="!plants" kind="loading" title="กำลังโหลดรายการชนิดพืช…" />
    <StateBlock v-else-if="!plants.length" kind="empty" title="ยังไม่มีพืชให้เลือก" message="ระบบทะเบียนพันธุ์พืชยังไม่มีพันธุ์พืชที่ใช้ตรวจสอบได้" />
    <form v-else class="card" novalidate @submit.prevent="next">
      <fieldset :class="['fsec', { 'has-err': err.plantId }]">
        <legend>1. เลือกชนิดพืชที่ต้องการตรวจสอบ<span class="req">*</span></legend>
        <p class="fsec-d">รายการชนิดพืชจากระบบทะเบียนพันธุ์พืช</p>
        <ChoiceCardGroup v-model="flow.plantId" name="plant" label="ชนิดพืช" :options="plantOptions" :invalid="!!err.plantId" />
        <span v-if="err.plantId" class="errmsg"><AppIcon name="alert-circle" :size="14" />{{ err.plantId }}</span>
      </fieldset>
      <fieldset :class="['fsec', { 'has-err': err.activity }]">
        <legend>2. เลือกกิจกรรมที่ต้องการตรวจสอบ<span class="req">*</span></legend>
        <ChoiceCardGroup v-model="flow.activity" name="activity" label="กิจกรรม" :options="ACTIVITIES" :invalid="!!err.activity" />
        <span v-if="err.activity" class="errmsg"><AppIcon name="alert-circle" :size="14" />{{ err.activity }}</span>
      </fieldset>
      <InfoBanner v-if="flow.error" tone="err" icon="alert-circle" title="ดำเนินการต่อไม่สำเร็จ" :message="flow.error.message" />
      <div class="form-foot">
        <BaseButton type="submit" :icon="flow.busy ? 'loader' : 'chevron-right'" :icon-spin="flow.busy" :disabled="flow.busy">ถัดไป</BaseButton>
      </div>
    </form>
  </template>

  <!-- ขั้นที่ 2 · U2 (only fields that apply) -->
  <form v-else-if="flow.step === 'details'" class="card" novalidate @submit.prevent="check">
    <dl class="kv" style="background:var(--subtle);border-radius:8px;padding:12px">
      <div><dt>ชนิดพืช</dt><dd>{{ plantName }}</dd></div>
      <div><dt>กิจกรรม</dt><dd>{{ activityLabel(flow.activity) }}</dd></div>
    </dl>
    <FormField v-if="flow.activity === 'export'" id="pc-country" label="ประเทศปลายทาง" required :error="err.countryCode" help="ใช้ตรวจสอบข้อกำหนดของประเทศปลายทาง">
      <CountryPicker id="pc-country" v-model="flow.countryCode" :countries="countries" :invalid="!!err.countryCode" />
    </FormField>
    <InfoBanner v-if="asksVariety() && varietiesLoaded && !varieties.length" tone="info" icon="info"
                title="ทะเบียนพันธุ์พืชยังไม่มีรายชื่อพันธุ์ของพืชนี้"
                :message="`จึงเลือกพันธุ์ของ${plantName}ไม่ได้ ระบบจะตรวจต่อโดยไม่ระบุพันธุ์ ควรตรวจกับกรมวิชาการเกษตรว่าพันธุ์ที่ใช้ได้รับความคุ้มครองหรือไม่`" />
    <FormField v-else-if="asksVariety()" id="pc-variety" label="พันธุ์พืช" :help="varietyHelp">
      <select id="pc-variety" v-model="flow.varietyId" class="select">
        <option value="">{{ flow.needsVariety ? 'เลือกพันธุ์พืช' : 'เลือกพันธุ์ (ไม่บังคับ)' }}</option>
        <option v-for="v in varieties" :key="v.varietyId" :value="v.varietyId">{{ v.name }}</option>
        <option :value="VARIETY_UNKNOWN">ไม่ทราบพันธุ์</option>
      </select>
    </FormField>
    <InfoBanner v-if="flow.needsVariety && (!flow.varietyId || flow.varietyId === VARIETY_UNKNOWN)" tone="warn" icon="alert-circle"
                title="ยังไม่ได้ระบุพันธุ์" message="ตรวจสอบต่อได้ แต่ผลอาจไม่ครบทุกข้อกำหนดที่แตกต่างตามพันธุ์" />
    <div class="form-foot">
      <BaseButton variant="outline" icon="arrow-left" @click="backToSelect">ย้อนกลับ</BaseButton>
      <BaseButton type="submit" icon="search">ตรวจสอบข้อกำหนด</BaseButton>
    </div>
  </form>

  <!-- ขั้นที่ 3 · U3–U4, U5, U7 -->
  <template v-else>
    <StateBlock v-if="flow.busy" kind="loading" title="กำลังตรวจสอบข้อกำหนด…" message="ระบบกำลังจับคู่ข้อกำหนดตามชนิดพืชและกิจกรรมที่เลือก" />
    <StateBlock v-else-if="flow.error" kind="error" title="ไม่สามารถแสดงผลการตรวจสอบได้" :message="flow.error.message || 'เกิดข้อผิดพลาด กรุณาลองใหม่อีกครั้ง'">
      <BaseButton variant="outline" icon="arrow-left" @click="backFromResult">ย้อนกลับไปแก้ไข</BaseButton>
      <BaseButton icon="refresh" @click="runCheck">ลองใหม่อีกครั้ง</BaseButton>
    </StateBlock>
    <PrintLayout v-else-if="flow.result" :demo="PLANT_CHECK_USE_MOCK" :system="SYSTEM" title="ผลการตรวจสอบข้อกำหนด" :note="DISCLAIMER">
      <div class="actions no-print" style="justify-content:flex-end">
        <BaseButton variant="ghost" icon="arrow-left" @click="backFromResult">แก้ไขข้อมูล</BaseButton>
        <BaseButton variant="outline" icon="refresh" @click="startOver">ตรวจสอบรายการใหม่</BaseButton>
        <BaseButton variant="outline" icon="file-text" @click="print">พิมพ์ผล</BaseButton>
        <BaseButton v-if="!flow.savedId" :icon="saving ? 'loader' : 'save'" :icon-spin="saving" :disabled="saving" @click="save">บันทึกผลการตรวจสอบ</BaseButton>
        <BaseButton v-else variant="secondary" icon="history" :to="{ name: 'plant.history-detail', params: { id: flow.savedId } }">บันทึกแล้ว · ดูในประวัติ</BaseButton>
      </div>
      <CheckResultPanel :result="flow.result" />
    </PrintLayout>
  </template>
</template>
