<script setup>
/* FR6 Admin: plain-language summary of the selected version (sections: title + body).
   Saving sets the summary back to “รอตรวจสอบ” until a verifier checks it again. */
import { computed, nextTick, ref, watch } from 'vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import LawSelect from '@/subsystems/law-repository/components/LawSelect.vue'
import VersionBadge from '@/subsystems/law-repository/components/VersionBadge.vue'
import VerificationBadge from '@/subsystems/law-repository/components/VerificationBadge.vue'
import { useLawQuery } from '@/subsystems/law-repository/composables/useLawQuery'
import { toast, confirmDialog, saveFailed } from '@/shared/composables/useFeedback'
import { currentVersion, versionsDesc, summaryOf, verificationStatus, actions } from '@/subsystems/law-repository/store/repository'
import { fmtDT } from '@/shared/utils/format'

const { lawId, law, setQuery, route } = useLawQuery()
const cur = computed(() => currentVersion(law.value))
const verNo = computed(() => { const n = Number(route.query.ver); return law.value.versions.some(v => v.no === n) ? n : cur.value.no })
const saved = computed(() => summaryOf(law.value.id, verNo.value))

const sections = ref([])
const err = ref({})
const blankSection = () => ({ title: '', body: '' })
const resetForm = () => {
  sections.value = saved.value ? saved.value.sections.map(s => ({ ...s })) : [blankSection()]
  err.value = {}
}
watch(() => [lawId.value, verNo.value], resetForm, { immediate: true })

function add () { sections.value.push(blankSection()); nextTick(() => document.getElementById(`sm-title-${sections.value.length - 1}`)?.focus()) }
function remove (i) { sections.value.splice(i, 1); err.value = {} }
function move (i, d) { const s = sections.value; [s[i], s[i + d]] = [s[i + d], s[i]] }

function validate () {
  const e = {}
  const seen = new Set()
  if (!sections.value.length) e.list = 'สรุปต้องมีอย่างน้อย 1 หัวข้อ'
  sections.value.forEach((s, i) => {
    const t = s.title.trim()
    if (!t) e[`t${i}`] = 'กรุณากรอกชื่อหัวข้อ'
    else if (seen.has(t)) e[`t${i}`] = 'ชื่อหัวข้อซ้ำกับหัวข้อก่อนหน้า'
    seen.add(t)
    if (!s.body.trim()) e[`b${i}`] = 'กรุณากรอกเนื้อหาของหัวข้อนี้'
  })
  return e
}

async function submit () {
  err.value = validate()
  if (Object.keys(err.value).length) { await nextTick(); document.querySelector('.has-err input, .has-err textarea')?.focus(); return }
  const clean = sections.value.map(s => ({ title: s.title.trim(), body: s.body.trim() }))
  const ok = await confirmDialog({
    title: saved.value ? 'ยืนยันการแก้ไขสรุป' : 'ยืนยันการเพิ่มสรุป', icon: 'save', okLabel: 'ยืนยันและบันทึก',
    intro: 'สรุปจะถูกบันทึกในเวอร์ชันที่เลือก และสถานะการตรวจสอบของสรุปนี้จะเปลี่ยนเป็น “รอตรวจสอบ”',
    rows: [['กฎหมาย', law.value.name], ['เวอร์ชัน', `ฉบับที่ ${verNo.value}${verNo.value === cur.value.no ? ' (ฉบับปัจจุบัน)' : ' (ฉบับเก่า)'}`],
      ['จำนวนหัวข้อ', `${clean.length} หัวข้อ`]]
  })
  if (!ok) return
  try {
    await actions.saveSummary(law.value.id, verNo.value, { sections: clean })
    toast('ok', 'บันทึกสรุปแล้ว', `${law.value.name} · ฉบับที่ ${verNo.value}`)
  } catch (e) { saveFailed(e) }
}
function cancel () { resetForm(); toast('info', 'ยกเลิกการแก้ไขแล้ว', 'สรุปกลับเป็นข้อมูลที่บันทึกล่าสุด') }
</script>

<template>
  <PageHeader title="จัดการสรุปกฎหมาย" sub="เพิ่มหรือแก้ไขสรุปภาษาง่ายของเวอร์ชันที่เลือก แบ่งเป็นหัวข้อ"
              :crumbs="[{ label: 'หน้าหลัก', to: { name: 'home' } }, { label: 'จัดการข้อมูลกฎหมาย', to: { name: 'laws' } }, { label: 'จัดการสรุปกฎหมาย' }]" />

  <form class="card" novalidate style="gap:20px" @submit.prevent="submit">
    <fieldset class="fsec">
      <legend>กฎหมายและเวอร์ชัน</legend>
      <div class="grid2">
        <FormField id="sm-law" label="เลือกกฎหมาย" required><LawSelect id="sm-law" :model-value="lawId" @update:model-value="id => setQuery({ law: id, ver: undefined })" /></FormField>
        <FormField id="sm-ver" label="เวอร์ชันที่ต้องการสรุป" required help="แต่ละเวอร์ชันมีสรุปของตัวเอง ผู้อ่านเลือกอ่านสรุปฉบับเก่าได้">
          <select id="sm-ver" class="select" :value="verNo" @change="setQuery({ ver: Number($event.target.value) })">
            <option v-for="v in versionsDesc(law)" :key="v.no" :value="v.no">ฉบับที่ {{ v.no }}{{ v.no === cur.no ? ' (ฉบับปัจจุบัน)' : ' (ฉบับเก่า)' }}</option>
          </select>
        </FormField>
      </div>
      <div class="row" style="gap:8px">
        <VersionBadge :law="law" :no="verNo" />
        <template v-if="saved">
          <VerificationBadge :status="verificationStatus(law.id, 'summary', verNo).status" />
          <span class="cap t2">บันทึกล่าสุด {{ fmtDT(saved.updatedAt) }}</span>
        </template>
        <span v-else class="cap t2">เวอร์ชันนี้ยังไม่มีสรุป</span>
      </div>
    </fieldset>

    <fieldset class="fsec">
      <legend>หัวข้อของสรุป ({{ sections.length }})</legend>
      <p v-if="err.list" class="cap" style="color:var(--err)" role="alert">{{ err.list }}</p>
      <div v-for="(s, i) in sections" :key="i" class="card" style="gap:12px;padding:16px">
        <div class="row" style="justify-content:space-between;gap:8px">
          <strong>หัวข้อที่ {{ i + 1 }}</strong>
          <div class="row" style="gap:4px">
            <BaseButton variant="ghost" :disabled="i === 0" :aria-label="`เลื่อนหัวข้อที่ ${i + 1} ขึ้น`" @click="move(i, -1)">↑</BaseButton>
            <BaseButton variant="ghost" :disabled="i === sections.length - 1" :aria-label="`เลื่อนหัวข้อที่ ${i + 1} ลง`" @click="move(i, 1)">↓</BaseButton>
            <BaseButton variant="ghost" icon="trash" :disabled="sections.length === 1" @click="remove(i)">ลบหัวข้อ</BaseButton>
          </div>
        </div>
        <FormField :id="`sm-title-${i}`" label="ชื่อหัวข้อ" required :error="err[`t${i}`]" help="เช่น ใครต้องปฏิบัติ · ต้องทำอะไร · บทลงโทษ">
          <input :id="`sm-title-${i}`" v-model="s.title" class="input" maxlength="120">
        </FormField>
        <FormField :id="`sm-body-${i}`" label="เนื้อหา" required :error="err[`b${i}`]">
          <textarea :id="`sm-body-${i}`" v-model="s.body" class="textarea" rows="4" />
        </FormField>
      </div>
      <div><BaseButton variant="outline" icon="plus" @click="add">เพิ่มหัวข้อ</BaseButton></div>
    </fieldset>

    <div class="form-foot">
      <BaseButton variant="outline" icon="x" @click="cancel">ยกเลิกการแก้ไข</BaseButton>
      <BaseButton type="submit" icon="save">บันทึกสรุป</BaseButton>
    </div>
  </form>
</template>
