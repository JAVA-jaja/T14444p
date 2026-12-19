<script setup>
/* U10: documents the farmer must prepare for a requirement (name, note, mandatory or not, issuing agency; in order).
   Edits the draft version. The issuing agency belongs to the document, so it is the same in every requirement that uses it. */
import { nextTick, ref, watch } from 'vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import FormField from '@/shared/ui/FormField.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import DemoDataNotice from '@/subsystems/plant-activity/components/PlantDataNotice.vue'
import RequirementPicker from '@/subsystems/plant-activity/components/RequirementPicker.vue'
import DraftGate from '@/subsystems/plant-activity/components/DraftGate.vue'
import { toast, saveFailed, confirmDialog } from '@/shared/composables/useFeedback'
import { plantAdminApi } from '@/subsystems/plant-activity/services/plantCheckApi'
import { useAdminRequirement } from '@/subsystems/plant-activity/composables/useAdminRequirement'
import { hostOf, isGovernmentHost } from '@/subsystems/plant-activity/lib/citations'

const { id, detail, loading, error, draft } = useAdminRequirement()
const docs = ref([])
const err = ref({})
const saving = ref(false)
watch(draft, d => {
  docs.value = (d?.documents || []).map(x => ({ key: Math.random(), ...x, mandatory: x.mandatory !== false, issuingAgency: x.issuingAgency || '', formUrl: x.formUrl || '' }))
  err.value = {}
}, { immediate: true })

async function add () {
  docs.value.push({ key: Math.random(), name: '', note: '', mandatory: true, issuingAgency: '', formUrl: '' })
  await nextTick(); document.getElementById(`doc-name-${docs.value.length - 1}`)?.focus()
}
const remove = i => docs.value.splice(i, 1)
const move = (i, d) => { const [x] = docs.value.splice(i, 1); docs.value.splice(i + d, 0, x) }

function validate () {
  const e = {}
  docs.value.forEach((d, i) => {
    const n = d.name.trim()
    if (!n) e[i] = 'กรุณาระบุชื่อเอกสาร หรือลบรายการนี้'
    else if (docs.value.some((x, j) => j < i && x.name.trim() === n)) e[i] = 'ชื่อเอกสารซ้ำกับรายการก่อนหน้า'
    const u = d.formUrl.trim()
    if (u && !(/^https?:\/\//i.test(u) && isGovernmentHost(hostOf(u)))) e[`f${i}`] = 'ต้องเป็นหน้าเว็บของหน่วยงานรัฐ (ที่อยู่ลงท้ายด้วย .go.th)'
  })
  return e
}
async function save () {
  err.value = validate()
  if (Object.keys(err.value).length) { await nextTick(); document.querySelector('.has-err input, input[aria-invalid="true"]')?.focus(); return }
  if (!docs.value.length) {
    const ok = await confirmDialog({ title: 'บันทึกโดยไม่มีเอกสาร?', icon: 'alert-circle', okLabel: 'บันทึกโดยไม่มีเอกสาร',
      intro: 'ยังไม่ได้ระบุรายการเอกสารที่จำเป็น เกษตรกรจะเห็นข้อความว่าไม่มีข้อมูลเอกสารที่เกี่ยวข้อง ตรวจสอบก่อนบันทึก' })
    if (!ok) return
  }
  saving.value = true
  try {
    detail.value = await plantAdminApi.updateDocuments(id.value, docs.value.map(({ name, note, mandatory, issuingAgency, formUrl }) => ({ name, note, mandatory, issuingAgency: issuingAgency.trim(), formUrl: formUrl.trim() })))
    toast('ok', `บันทึกรายการเอกสารในร่างฉบับที่ ${draft.value.no} แล้ว`, `${docs.value.length} รายการ`)
  } catch (e) { saveFailed(e) } finally { saving.value = false }
}
</script>

<template>
  <PageHeader title="จัดการเอกสารที่จำเป็น" sub="เอกสารที่เกษตรกรต้องเตรียมตามข้อกำหนด แสดงในผลการตรวจสอบตามลำดับนี้"
              :crumbs="[{ label: 'หน้าหลัก', to: { name: 'plant.home' } }, { label: 'จัดการเอกสารที่จำเป็น' }]" />
  <DemoDataNotice />
  <RequirementPicker v-model="id" id="doc-req" />

  <StateBlock v-if="!id" title="เลือกข้อกำหนดที่ต้องการกำหนดเอกสาร" />
  <StateBlock v-else-if="error" kind="error" title="ไม่พบข้อมูลข้อกำหนด" :message="error" />
  <StateBlock v-else-if="loading || !detail" kind="loading" title="กำลังโหลด…" />
  <DraftGate v-else :detail="detail" @update:detail="d => (detail = d)">
    <template #default>
      <div class="card" style="max-width:880px">
        <StateBlock v-if="!docs.length" title="ยังไม่มีรายการเอกสาร" message="เพิ่มเอกสารที่เกษตรกรต้องเตรียม เช่น ใบรับรองสุขอนามัยพืช" />
        <ol v-else class="stack" style="gap:12px;margin:0;padding:0;list-style:none">
          <li v-for="(d, i) in docs" :key="d.key" :class="['doc-row', { 'has-err': err[i] }]">
            <span class="num doc-no">{{ i + 1 }}</span>
            <div class="grid2" style="flex:1">
              <FormField :id="`doc-name-${i}`" label="ชื่อเอกสาร" required :error="err[i]"><input :id="`doc-name-${i}`" v-model="d.name" class="input" :aria-invalid="!!err[i]"></FormField>
              <FormField :id="`doc-note-${i}`" label="หมายเหตุ" help="เช่น ฉบับจริงหรือสำเนา ใครเป็นผู้ขอ"><input :id="`doc-note-${i}`" v-model="d.note" class="input"></FormField>
              <FormField :id="`doc-agency-${i}`" label="หน่วยงานที่ออกเอกสาร" help="ไม่บังคับ · ใช้กับเอกสารชื่อนี้ในทุกข้อกำหนด"><input :id="`doc-agency-${i}`" v-model="d.issuingAgency" class="input"></FormField>
              <FormField :id="`doc-form-${i}`" label="ลิงก์แบบฟอร์มทางราชการ" help="ไม่บังคับ · หน้าเว็บของหน่วยงานรัฐที่มีแบบฟอร์มนี้ (.go.th) · ใช้กับเอกสารชื่อนี้ในทุกข้อกำหนด" :error="err[`f${i}`]"><input :id="`doc-form-${i}`" v-model="d.formUrl" class="input" type="url" inputmode="url" placeholder="https://….go.th/…" :aria-invalid="!!err[`f${i}`]"></FormField>
              <label class="check" style="align-self:end;padding-bottom:10px"><input v-model="d.mandatory" type="checkbox"> จำเป็นต้องใช้</label>
            </div>
            <div class="row" style="gap:4px;flex-wrap:nowrap;align-self:center">
              <BaseButton variant="ghost" size="sm" :disabled="i === 0" @click="move(i, -1)">ขึ้น</BaseButton>
              <BaseButton variant="ghost" size="sm" :disabled="i === docs.length - 1" @click="move(i, 1)">ลง</BaseButton>
              <BaseButton variant="ghost" size="sm" icon="trash" :aria-label="`ลบเอกสารที่ ${i + 1}`" @click="remove(i)">ลบ</BaseButton>
            </div>
          </li>
        </ol>
        <div class="form-foot" style="justify-content:space-between">
          <BaseButton variant="outline" icon="plus" @click="add">เพิ่มเอกสาร</BaseButton>
          <BaseButton :icon="saving ? 'loader' : 'save'" :icon-spin="saving" :disabled="saving" @click="save">บันทึกรายการเอกสาร</BaseButton>
        </div>
      </div>
    </template>
    <template #readonly="{ latest }">
      <section class="card" style="max-width:880px">
        <h3>เอกสารในฉบับที่ {{ latest.no }}</h3>
        <p v-if="!latest.documents.length" class="t2">ยังไม่มีรายการเอกสาร</p>
        <ol v-else class="doclist"><li v-for="d in latest.documents" :key="d.name">{{ d.name }}<span v-if="d.mandatory === false" class="badge b-neu" style="margin-left:6px">ไม่บังคับ</span><span v-if="d.issuingAgency" class="cap t2"> · ออกโดย {{ d.issuingAgency }}</span><span v-if="d.note" class="cap t2"> — {{ d.note }}</span><a v-if="d.formUrl" :href="d.formUrl" target="_blank" rel="noopener" class="cap" style="margin-left:6px">แบบฟอร์ม ({{ hostOf(d.formUrl) }}) <AppIcon name="external-link" :size="14" /></a></li></ol>
      </section>
    </template>
  </DraftGate>
</template>

<style scoped>
.doc-row{display:flex;gap:12px;align-items:flex-start;border:1px solid var(--border);border-radius:12px;padding:12px}
.doc-no{width:28px;height:28px;border-radius:99px;background:var(--olive-bg);display:grid;place-items:center;font-weight:600;flex:none;margin-top:28px}
@media (max-width:720px){.doc-row{flex-wrap:wrap}}
</style>
