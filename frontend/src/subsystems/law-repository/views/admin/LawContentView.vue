<script setup>
/* 3.2 Admin: full text and dates of the selected version. */
import { computed, nextTick, reactive, ref, watch } from 'vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import LawSelect from '@/subsystems/law-repository/components/LawSelect.vue'
import VersionBadge from '@/subsystems/law-repository/components/VersionBadge.vue'
import VerificationBadge from '@/subsystems/law-repository/components/VerificationBadge.vue'
import { useLawQuery } from '@/subsystems/law-repository/composables/useLawQuery'
import { toast, confirmDialog, saveFailed } from '@/shared/composables/useFeedback'
import { currentVersion, versionsDesc, verificationStatus, actions } from '@/subsystems/law-repository/store/repository'
import { fmtD, fmtNum } from '@/shared/utils/format'

const { lawId, law, setQuery, route } = useLawQuery()
const cur = computed(() => currentVersion(law.value))
const verNo = computed(() => { const n = Number(route.query.ver); return law.value.versions.some(v => v.no === n) ? n : cur.value.no })
const version = computed(() => law.value.versions.find(v => v.no === verNo.value))

const form = reactive({ publishedOn: '', effectiveOn: '', content: '' })
const err = ref({})
const resetForm = () => { Object.assign(form, { publishedOn: version.value.publishedOn, effectiveOn: version.value.effectiveOn, content: version.value.content }); err.value = {} }
watch(() => [lawId.value, verNo.value], resetForm, { immediate: true })

function validate () {
  const e = {}
  const text = form.content.trim()
  if (!form.publishedOn) e.publishedOn = 'กรุณาระบุวันที่ประกาศ'
  if (!form.effectiveOn) e.effectiveOn = 'กรุณาระบุวันที่มีผลใช้บังคับ'
  else if (form.publishedOn && form.effectiveOn < form.publishedOn) e.effectiveOn = 'วันที่มีผลใช้บังคับต้องไม่ก่อนวันที่ประกาศ'
  if (!text) e.content = 'กรุณากรอกเนื้อหากฎหมาย'
  else if (text.length < 40) e.content = 'เนื้อหาสั้นเกินไป กรุณาตรวจสอบว่ากรอกครบถ้วน'
  return e
}

async function submit () {
  err.value = validate()
  if (Object.keys(err.value).length) { await nextTick(); document.querySelector('.has-err input, .has-err textarea')?.focus(); return }
  const text = form.content.trim()
  const ok = await confirmDialog({
    title: 'ยืนยันการบันทึกเนื้อหา', icon: 'save', okLabel: 'ยืนยันและบันทึก',
    intro: 'เนื้อหาจะถูกบันทึกในเวอร์ชันที่เลือก และสถานะการตรวจสอบของเวอร์ชันนี้จะเปลี่ยนเป็น “รอตรวจสอบ”',
    rows: [['กฎหมาย', law.value.name], ['เวอร์ชัน', `ฉบับที่ ${verNo.value}${verNo.value === cur.value.no ? ' (ฉบับปัจจุบัน)' : ' (ฉบับเก่า)'}`],
      ['วันที่ประกาศ / มีผลใช้บังคับ', `${fmtD(form.publishedOn)} / ${fmtD(form.effectiveOn)}`], ['ความยาวเนื้อหา', `${fmtNum(text.length)} ตัวอักษร`]]
  })
  if (!ok) return
  try {
    await actions.saveVersionContent(law.value.id, verNo.value, { publishedOn: form.publishedOn, effectiveOn: form.effectiveOn, content: text })
    toast('ok', 'บันทึกเนื้อหาแล้ว', `${law.value.name} · ฉบับที่ ${verNo.value}`)
  } catch (e) { saveFailed(e) }
}
function cancel () { resetForm(); toast('info', 'ยกเลิกการแก้ไขแล้ว', 'เนื้อหากลับเป็นข้อมูลที่บันทึกล่าสุด') }
</script>

<template>
  <PageHeader title="จัดการเนื้อหากฎหมาย" sub="เพิ่มหรือแก้ไขข้อความกฎหมายฉบับเต็มของเวอร์ชันที่เลือก"
              :crumbs="[{ label: 'หน้าหลัก', to: { name: 'home' } }, { label: 'จัดการข้อมูลกฎหมาย', to: { name: 'laws' } }, { label: 'จัดการเนื้อหากฎหมาย' }]" />

  <form class="card" novalidate style="gap:20px" @submit.prevent="submit">
    <fieldset class="fsec">
      <legend>กฎหมายและเวอร์ชัน</legend>
      <div class="grid2">
        <FormField id="ct-law" label="เลือกกฎหมาย" required><LawSelect id="ct-law" :model-value="lawId" @update:model-value="id => setQuery({ law: id, ver: undefined })" /></FormField>
        <FormField id="ct-ver" label="เวอร์ชันที่ต้องการบันทึกเนื้อหา" required help="หากข้อกำหนดสำคัญเปลี่ยน ให้สร้างเวอร์ชันใหม่ที่หน้า “จัดการเวอร์ชันกฎหมาย”">
          <select id="ct-ver" class="select" :value="verNo" @change="setQuery({ ver: Number($event.target.value) })">
            <option v-for="v in versionsDesc(law)" :key="v.no" :value="v.no">ฉบับที่ {{ v.no }}{{ v.no === cur.no ? ' (ฉบับปัจจุบัน)' : ' (ฉบับเก่า)' }}</option>
          </select>
        </FormField>
      </div>
      <div class="row" style="gap:8px">
        <VersionBadge :law="law" :no="verNo" />
        <span class="cap t2">{{ version.previousNo ? `ต่อจากฉบับที่ ${version.previousNo}` : 'ฉบับแรก' }}</span>
        <VerificationBadge :status="verificationStatus(law.id, 'version', verNo).status" />
      </div>
    </fieldset>
    <fieldset class="fsec">
      <legend>วันที่ของเวอร์ชัน</legend>
      <div class="grid2">
        <FormField id="ct-pub" label="วันที่ประกาศ" required :error="err.publishedOn"><input id="ct-pub" v-model="form.publishedOn" class="input" type="date"></FormField>
        <FormField id="ct-eff" label="วันที่มีผลใช้บังคับ" required :error="err.effectiveOn" help="ต้องไม่ก่อนวันที่ประกาศ"><input id="ct-eff" v-model="form.effectiveOn" class="input" type="date"></FormField>
      </div>
    </fieldset>
    <fieldset class="fsec">
      <legend>เนื้อหากฎหมายฉบับเต็ม</legend>
      <FormField id="ct-text" label="ข้อความกฎหมาย" required :error="err.content"><textarea id="ct-text" v-model="form.content" class="textarea legal" /></FormField>
      <span class="cap t2 num">{{ fmtNum(form.content.length) }} ตัวอักษร</span>
    </fieldset>
    <div class="form-foot">
      <BaseButton variant="outline" icon="x" @click="cancel">ยกเลิกการแก้ไข</BaseButton>
      <BaseButton type="submit" icon="save">บันทึกเนื้อหา</BaseButton>
    </div>
  </form>
</template>
