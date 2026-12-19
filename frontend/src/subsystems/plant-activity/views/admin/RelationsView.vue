<script setup>
/* U9: which plants (plantId from the plant registry), varieties, activities and destination countries the
   requirement applies to. Edits the draft version. Activities are the 4 fixed ones; countries = platform list. */
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import DemoDataNotice from '@/subsystems/plant-activity/components/PlantDataNotice.vue'
import RequirementPicker from '@/subsystems/plant-activity/components/RequirementPicker.vue'
import DraftGate from '@/subsystems/plant-activity/components/DraftGate.vue'
import CountryPicker from '@/subsystems/plant-activity/components/CountryPicker.vue'
import VersionContent from '@/subsystems/plant-activity/components/VersionContent.vue'
import { toast, saveFailed } from '@/shared/composables/useFeedback'
import { plantAdminApi } from '@/subsystems/plant-activity/services/plantCheckApi'
import { useAdminRequirement } from '@/subsystems/plant-activity/composables/useAdminRequirement'
import { loadRegistry, loadVarieties, registry } from '@/subsystems/plant-activity/composables/useRegistry'
import { ACTIVITIES, JURISDICTION } from '@/subsystems/plant-activity/config/lookups'

const { id, detail, loading, error, draft } = useAdminRequirement()
onMounted(loadRegistry)

const rows = ref([])
const err = ref({})
const saving = ref(false)
const isDest = computed(() => draft.value?.jurisdiction === 'DEST')
const toRow = a => ({ key: Math.random(), plantId: a.plantId, allVarieties: !a.varietyIds, varietyIds: a.varietyIds ? [...a.varietyIds] : [], activities: [...a.activities], countries: [...(a.countries || [])] })
watch(draft, d => {
  rows.value = (d?.applicability || []).map(toRow)
  rows.value.forEach(r => loadVarieties(r.plantId))
  err.value = {}
}, { immediate: true })

function addRow () { rows.value.push(toRow({ plantId: '', activities: isDest.value ? ['export'] : [], varietyIds: null, countries: [] })) }
function removeRow (i) { rows.value.splice(i, 1) }
const plantOptions = i => (registry.plants || []).filter(p => !rows.value.some((r, j) => j !== i && r.plantId === p.plantId))
function onPlant (r) { r.varietyIds = []; r.allVarieties = true; loadVarieties(r.plantId) }
const toggle = (list, v) => { const i = list.indexOf(v); if (i < 0) list.push(v); else list.splice(i, 1) }

function validate () {
  const e = {}
  if (!rows.value.length) e.all = 'กรุณากำหนดชนิดพืชและกิจกรรมอย่างน้อย 1 รายการ'
  rows.value.forEach((r, i) => {
    const m = []
    if (!r.plantId) m.push('เลือกชนิดพืช')
    if (!r.activities.length) m.push('เลือกกิจกรรมอย่างน้อย 1 กิจกรรม')
    if (!r.allVarieties && !r.varietyIds.length) m.push('เลือกพันธุ์อย่างน้อย 1 พันธุ์ หรือเลือก “ทุกพันธุ์”')
    if (isDest.value && !r.countries.length) m.push('เลือกประเทศปลายทางอย่างน้อย 1 ประเทศ')
    if (m.length) e[i] = `กรุณา${m.join(' · ')}`
  })
  return e
}
async function save () {
  err.value = validate()
  if (Object.keys(err.value).length) { await nextTick(); document.querySelector('.rel-row.has-err select, .rel-err')?.focus?.(); return }
  saving.value = true
  try {
    detail.value = await plantAdminApi.updateApplicability(id.value, rows.value.map(r => ({
      plantId: r.plantId, activities: isDest.value ? ['export'] : r.activities,
      varietyIds: r.allVarieties ? null : r.varietyIds, countries: isDest.value ? r.countries : null
    })))
    toast('ok', `บันทึกความสัมพันธ์ในร่างฉบับที่ ${draft.value.no} แล้ว`, `${rows.value.length} ชนิดพืช`)
  } catch (e) { saveFailed(e) } finally { saving.value = false }
}
</script>

<template>
  <PageHeader title="จัดการความสัมพันธ์พืชและกิจกรรม" sub="กำหนดว่าข้อกำหนดใช้กับชนิดพืช พันธุ์ กิจกรรม และประเทศปลายทางใด"
              :crumbs="[{ label: 'หน้าหลัก', to: { name: 'plant.home' } }, { label: 'จัดการความสัมพันธ์พืชและกิจกรรม' }]" />
  <DemoDataNotice />
  <RequirementPicker v-model="id" id="rel-req" />

  <StateBlock v-if="!id" title="เลือกข้อกำหนดที่ต้องการกำหนดความสัมพันธ์" message="ชนิดพืชและพันธุ์อ่านจากทะเบียนพันธุ์พืช กิจกรรมมี 4 แบบคงที่" />
  <StateBlock v-else-if="error" kind="error" title="ไม่พบข้อมูลข้อกำหนด" :message="error" />
  <StateBlock v-else-if="loading || !detail" kind="loading" title="กำลังโหลด…" />
  <DraftGate v-else :detail="detail" @update:detail="d => (detail = d)">
    <template #default>
      <InfoBanner v-if="isDest" tone="info" icon="info" :title="`ข้อกำหนดนี้เป็น${JURISDICTION.DEST}`" message="ใช้กับกิจกรรมส่งออกเท่านั้น และต้องระบุประเทศปลายทางของแต่ละชนิดพืช" />
      <InfoBanner v-if="registry.failed" tone="err" icon="alert-circle" title="ไม่สามารถโหลดรายการชนิดพืชจากทะเบียนพันธุ์พืชได้" message="ลองรีเฟรชหน้าอีกครั้ง" />
      <p v-if="err.all" class="rel-err errmsg" tabindex="-1" role="alert">{{ err.all }}</p>

      <div v-for="(r, i) in rows" :key="r.key" :class="['card', 'rel-row', { 'has-err': err[i] }]">
        <div class="row"><h3>ชนิดพืชที่ {{ i + 1 }}</h3><span class="spacer" />
          <BaseButton variant="ghost" size="sm" icon="trash" @click="removeRow(i)">ลบรายการนี้</BaseButton></div>
        <div class="grid2">
          <FormField :id="`rel-plant-${i}`" label="ชนิดพืช (จากทะเบียนพันธุ์พืช)" required>
            <select :id="`rel-plant-${i}`" v-model="r.plantId" class="select" @change="onPlant(r)">
              <option value="">เลือกชนิดพืช</option>
              <option v-for="p in plantOptions(i)" :key="p.plantId" :value="p.plantId">{{ p.name }} ({{ p.plantId }})</option>
            </select>
          </FormField>
          <fieldset class="fsec" style="border:0;padding:0;margin:0">
            <legend class="cap" style="font-weight:600">กิจกรรม *</legend>
            <div class="opts">
              <label v-for="a in ACTIVITIES" :key="a.value" class="check">
                <input type="checkbox" :checked="r.activities.includes(a.value)" :disabled="isDest" @change="toggle(r.activities, a.value)">{{ a.label }}
              </label>
            </div>
          </fieldset>
        </div>
        <fieldset v-if="r.plantId" class="fsec" style="border:0;padding:0;margin:0">
          <legend class="cap" style="font-weight:600">พันธุ์พืช</legend>
          <div class="opts">
            <label class="check"><input v-model="r.allVarieties" type="radio" :name="`rel-allv-${i}`" :value="true">ทุกพันธุ์</label>
            <label class="check"><input v-model="r.allVarieties" type="radio" :name="`rel-allv-${i}`" :value="false" :disabled="!registry.varieties[r.plantId]?.length">เฉพาะบางพันธุ์</label>
          </div>
          <p v-if="!registry.varieties[r.plantId]?.length" class="cap t2">ทะเบียนพันธุ์พืชยังไม่มีพันธุ์ของพืชนี้ จึงใช้กับทุกพันธุ์</p>
          <div v-else-if="!r.allVarieties" class="opts">
            <label v-for="v in registry.varieties[r.plantId]" :key="v.varietyId" class="check">
              <input type="checkbox" :checked="r.varietyIds.includes(v.varietyId)" @change="toggle(r.varietyIds, v.varietyId)">{{ v.name }}
            </label>
          </div>
          <p v-if="!r.allVarieties" class="cap t2">เมื่อเลือกเฉพาะบางพันธุ์ เกษตรกรจะต้องระบุพันธุ์ตอนตรวจสอบ</p>
        </fieldset>
        <fieldset v-if="isDest" class="fsec" style="border:0;padding:0;margin:0">
          <legend class="cap" style="font-weight:600"><label :for="`rel-ctry-${i}`">ประเทศปลายทาง *</label></legend>
          <CountryPicker :id="`rel-ctry-${i}`" v-model="r.countries" multiple :countries="registry.countries || []" :invalid="!!err[i] && !r.countries.length" />
        </fieldset>
        <p v-if="err[i]" class="errmsg" role="alert">{{ err[i] }}</p>
      </div>

      <div class="form-foot" style="justify-content:space-between">
        <BaseButton variant="outline" icon="plus" @click="addRow">เพิ่มชนิดพืช</BaseButton>
        <BaseButton :icon="saving ? 'loader' : 'save'" :icon-spin="saving" :disabled="saving" @click="save">บันทึกความสัมพันธ์</BaseButton>
      </div>
    </template>
    <template #readonly="{ latest }">
      <VersionContent :version="latest" />
    </template>
  </DraftGate>
</template>
