<script setup>
/* U12: versions of one requirement (newest first) — which one is used for checking today, create a draft from
   the latest version, set the draft's effective date and change note, discard the draft, look at old versions,
   set or take away the last day of use of the current version. */
import { computed, onMounted, reactive, ref, watch } from 'vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import DemoDataNotice from '@/subsystems/plant-activity/components/PlantDataNotice.vue'
import RequirementPicker from '@/subsystems/plant-activity/components/RequirementPicker.vue'
import StateBadge from '@/subsystems/plant-activity/components/StateBadge.vue'
import DetailDialog from '@/shared/ui/DetailDialog.vue'
import VersionContent from '@/subsystems/plant-activity/components/VersionContent.vue'
import { toast, saveFailed, confirmDialog } from '@/shared/composables/useFeedback'
import { plantAdminApi } from '@/subsystems/plant-activity/services/plantCheckApi'
import { useAdminRequirement } from '@/subsystems/plant-activity/composables/useAdminRequirement'
import { VERSION_STATE } from '@/subsystems/plant-activity/config/lookups'
import { fmtD, fmtDT } from '@/shared/utils/format'

const { id, detail, loading, error, draft, inUse, latest } = useAdminRequirement()
const references = ref([])
onMounted(async () => { references.value = await plantAdminApi.listReferences().catch(() => []) })

const open = ref(null) // version shown in full, in a pop-up
watch(detail, () => { open.value = null })
const form = reactive({ effectiveFrom: '', note: '' })
const ferr = ref('')
watch(draft, d => { form.effectiveFrom = d?.effectiveFrom || ''; form.note = d?.note || ''; ferr.value = '' }, { immediate: true })
const busy = ref('')

/* End of use: the current version stops being used after a date, without a new version (e.g. the law was repealed). */
const current = computed(() => detail.value?.versions.find(v => v.state === 'in_use' || v.state === 'ended') || null)
const end = reactive({ endsOn: '', note: '' })
const eerr = ref({})
watch(current, v => { end.endsOn = v?.endsOn || ''; end.note = v?.endNote || ''; eerr.value = {} }, { immediate: true })
async function saveEnd () {
  const v = current.value; const e = {}
  if (!end.endsOn) e.endsOn = 'กรุณาระบุวันสุดท้ายที่ใช้'
  else if (end.endsOn < v.effectiveFrom) e.endsOn = 'วันสิ้นสุดต้องไม่ก่อนวันที่มีผลบังคับใช้'
  if (!end.note.trim()) e.note = 'กรุณาระบุเหตุผล'
  eerr.value = e
  if (Object.keys(e).length) return
  const ok = await confirmDialog({ title: `สิ้นสุดการใช้ ${detail.value.code}?`, icon: 'alert-circle', okLabel: 'ยืนยันวันสิ้นสุด',
    intro: 'หลังวันสุดท้ายที่ใช้ เกษตรกรจะไม่เห็นข้อกำหนดนี้ในผลตรวจสอบ ผลที่บันทึกไว้แล้วไม่เปลี่ยน และยกเลิกวันสิ้นสุดภายหลังได้',
    rows: [['ข้อกำหนด', v.title], ['วันสุดท้ายที่ใช้', fmtD(end.endsOn)], ['เหตุผล', end.note.trim()]] })
  if (!ok) return
  busy.value = 'end'
  try { detail.value = await plantAdminApi.setEnd(id.value, { endsOn: end.endsOn, note: end.note }); toast('ok', 'บันทึกวันสิ้นสุดแล้ว', `ใช้ถึง ${fmtD(end.endsOn)}`) } catch (x) { saveFailed(x) } finally { busy.value = '' }
}
async function clearEnd () {
  busy.value = 'end'
  try { detail.value = await plantAdminApi.setEnd(id.value, { endsOn: '', note: '' }); toast('ok', 'ยกเลิกวันสิ้นสุดแล้ว', `ฉบับที่ ${current.value.no} ใช้ตรวจสอบต่อ`) } catch (x) { saveFailed(x) } finally { busy.value = '' }
}

async function createDraft () {
  busy.value = 'create'
  try {
    detail.value = await plantAdminApi.createDraft(id.value)
    toast('ok', `สร้างร่างฉบับที่ ${draft.value.no} แล้ว`, 'คัดลอกทุกส่วนจากฉบับล่าสุด แก้ไขได้จากหน้าจัดการแต่ละส่วน')
  } catch (e) { toast('err', 'สร้างร่างไม่สำเร็จ', e.message) } finally { busy.value = '' }
}
async function saveDates () {
  ferr.value = form.effectiveFrom ? '' : 'กรุณากำหนดวันที่มีผลบังคับใช้'
  if (ferr.value) return
  busy.value = 'save'
  try {
    detail.value = await plantAdminApi.updateDraft(id.value, { effectiveFrom: form.effectiveFrom, note: form.note })
    toast('ok', `บันทึกวันที่มีผลของร่างฉบับที่ ${draft.value.no} แล้ว`, `มีผล ${fmtD(form.effectiveFrom)}`)
  } catch (e) { saveFailed(e) } finally { busy.value = '' }
}
async function discard () {
  const no = draft.value.no
  const ok = await confirmDialog({ title: `ยกเลิกร่างฉบับที่ ${no}?`, danger: true, okLabel: 'ยกเลิกร่าง',
    intro: 'การแก้ไขทั้งหมดในร่างนี้จะหายไป ฉบับที่เผยแพร่แล้วไม่เปลี่ยน', rows: [['ข้อกำหนด', `${detail.value.code} · ${draft.value.title}`]] })
  if (!ok) return
  busy.value = 'discard'
  try { detail.value = await plantAdminApi.discardDraft(id.value); toast('ok', `ยกเลิกร่างฉบับที่ ${no} แล้ว`) } catch (e) { toast('err', 'ยกเลิกร่างไม่สำเร็จ', e.message) } finally { busy.value = '' }
}
const canDiscard = computed(() => draft.value && detail.value.versions.length > 1)
</script>

<template>
  <PageHeader title="จัดการเวอร์ชันและวันที่มีผลบังคับใช้" sub="ระบบใช้ฉบับที่เผยแพร่แล้วและถึงวันที่มีผลล่าสุดในการตรวจสอบ"
              :crumbs="[{ label: 'หน้าหลัก', to: { name: 'plant.home' } }, { label: 'จัดการเวอร์ชันและวันที่มีผลบังคับใช้' }]" />
  <DemoDataNotice />
  <RequirementPicker v-model="id" id="ver-req" />

  <StateBlock v-if="!id" title="เลือกข้อกำหนดเพื่อดูเวอร์ชัน" />
  <StateBlock v-else-if="error" kind="error" title="ไม่พบข้อมูลข้อกำหนด" :message="error" />
  <StateBlock v-else-if="loading || !detail" kind="loading" title="กำลังโหลด…" />
  <template v-else>
    <div class="card tight" style="flex-flow:row wrap;align-items:center;gap:16px 24px">
      <div><span class="ftag">ฉบับที่ใช้ตรวจสอบวันนี้</span><div><strong>{{ inUse ? `ฉบับที่ ${inUse.no} · มีผล ${fmtD(inUse.effectiveFrom)}` : 'ยังไม่มี (เกษตรกรจะไม่เห็นข้อกำหนดนี้)' }}</strong></div></div>
      <span class="spacer" />
      <BaseButton v-if="!draft" :icon="busy === 'create' ? 'loader' : 'file-plus'" :icon-spin="busy === 'create'" :disabled="!!busy" @click="createDraft">สร้างร่างฉบับที่ {{ latest.no + 1 }} จากฉบับล่าสุด</BaseButton>
      <BaseButton v-else icon="check-square" :to="{ name: 'plant.publish', query: { id } }">เผยแพร่ร่างฉบับที่ {{ draft.no }}</BaseButton>
    </div>

    <section v-if="draft" class="card" aria-labelledby="h-ver-draft" style="max-width:880px">
      <h2 id="h-ver-draft">วันที่มีผลบังคับใช้ของร่างฉบับที่ {{ draft.no }}</h2>
      <div class="grid2">
        <FormField id="ver-eff" label="วันที่มีผลบังคับใช้" required :error="ferr" help="ฉบับนี้จะถูกใช้ตรวจสอบตั้งแต่วันนี้ หลังเผยแพร่แล้ว">
          <input id="ver-eff" v-model="form.effectiveFrom" class="input" type="date" :aria-invalid="!!ferr">
        </FormField>
        <FormField id="ver-note" label="หมายเหตุการเปลี่ยนแปลง"><input id="ver-note" v-model="form.note" class="input" placeholder="เช่น ปรับตามประกาศฉบับใหม่"></FormField>
      </div>
      <div class="form-foot" style="justify-content:space-between">
        <BaseButton v-if="canDiscard" variant="ghost" icon="trash" :disabled="!!busy" @click="discard">ยกเลิกร่างนี้</BaseButton><span v-else />
        <BaseButton :icon="busy === 'save' ? 'loader' : 'save'" :icon-spin="busy === 'save'" :disabled="!!busy" @click="saveDates">บันทึกวันที่มีผล</BaseButton>
      </div>
    </section>
    <InfoBanner v-if="inUse && draft && form.effectiveFrom && form.effectiveFrom <= inUse.effectiveFrom" tone="warn" icon="alert-circle"
                title="วันที่มีผลของร่างไม่ช้ากว่าฉบับที่ใช้อยู่" :message="`ฉบับที่ใช้อยู่มีผลตั้งแต่ ${fmtD(inUse.effectiveFrom)} หลังเผยแพร่ ร่างนี้จะแทนที่ทันที`" />

    <section class="card" style="padding:0" aria-labelledby="h-ver-list">
      <h2 id="h-ver-list" style="padding:20px 24px 0">ประวัติเวอร์ชันของ {{ detail.code }}</h2>
      <ol class="timeline" style="list-style:none;margin:0;padding:0">
        <li v-for="v in detail.versions" :key="v.no" :class="['tl-item', { cur: v.state === 'in_use' }]">
          <span class="tl-dot" />
          <div class="stack" style="gap:6px">
            <div class="row" style="gap:8px"><strong>ฉบับที่ {{ v.no }}</strong><StateBadge :value="v.state" /></div>
            <span>{{ v.title }}</span>
            <span class="cap t2">มีผล {{ v.effectiveFrom ? fmtD(v.effectiveFrom) : 'ยังไม่ได้กำหนด' }}<template v-if="v.endsOn"> ถึง {{ fmtD(v.endsOn) }} ({{ v.endNote }})</template> ·
              {{ v.publishedAt ? `เผยแพร่ ${fmtDT(v.publishedAt)} โดย ${v.publishedBy}` : `สร้างเมื่อ ${fmtDT(v.createdAt)}` }}<template v-if="v.note"> · {{ v.note }}</template></span>
            <span class="cap t2">{{ VERSION_STATE[v.state].help }}</span>
          </div>
          <BaseButton variant="ghost" size="sm" icon="eye" @click="open = v">ดูรายละเอียด</BaseButton>
        </li>
      </ol>
    </section>
    <DetailDialog v-if="open" :title="`${detail.code} · ฉบับที่ ${open.no}`" @close="open = null">
      <template #tags><StateBadge :value="open.state" /></template>
      <VersionContent :version="open" :references="references" :edit-for="['draft', 'reviewed'].includes(open.state) ? id : ''" />
    </DetailDialog>

    <section v-if="current" class="card" aria-labelledby="h-ver-end" style="max-width:880px">
      <h2 id="h-ver-end">สิ้นสุดการใช้ข้อกำหนดนี้</h2>
      <p class="cap t2">ใช้เมื่อข้อกำหนดถูกยกเลิกโดยไม่มีฉบับใหม่มาแทน เช่น กฎหมายที่อ้างอิงถูกยกเลิก · มีผลกับฉบับที่ {{ current.no }}</p>
      <div class="grid2">
        <FormField id="ver-end" label="วันสุดท้ายที่ใช้" required :error="eerr.endsOn" help="วันถัดไปจะไม่ใช้ตรวจสอบแล้ว">
          <input id="ver-end" v-model="end.endsOn" class="input" type="date" :min="current.effectiveFrom" :aria-invalid="!!eerr.endsOn">
        </FormField>
        <FormField id="ver-end-note" label="เหตุผล" required :error="eerr.note"><input id="ver-end-note" v-model="end.note" class="input" placeholder="เช่น กฎหมายที่อ้างอิงถูกยกเลิก"></FormField>
      </div>
      <div class="form-foot" style="justify-content:space-between">
        <BaseButton v-if="current.endsOn" variant="ghost" icon="refresh" :disabled="!!busy" @click="clearEnd">ยกเลิกวันสิ้นสุด</BaseButton><span v-else />
        <BaseButton variant="outline" :icon="busy === 'end' ? 'loader' : 'save'" :icon-spin="busy === 'end'" :disabled="!!busy" @click="saveEnd">บันทึกวันสิ้นสุด</BaseButton>
      </div>
    </section>
  </template>
</template>
