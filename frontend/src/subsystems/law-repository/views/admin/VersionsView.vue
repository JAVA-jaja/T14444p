<script setup>
/* 3.2 Admin: minor edit of an existing version, or a new version linked to the previous one.
   The admin chooses which — the system does not decide. */
import { computed, nextTick, reactive, ref, watch } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import LawSelect from '@/subsystems/law-repository/components/LawSelect.vue'
import VersionBadge from '@/subsystems/law-repository/components/VersionBadge.vue'
import VersionTimeline from '@/subsystems/law-repository/components/VersionTimeline.vue'
import { useLawQuery } from '@/subsystems/law-repository/composables/useLawQuery'
import { toast, confirmDialog, saveFailed } from '@/shared/composables/useFeedback'
import { currentVersion, actions } from '@/subsystems/law-repository/store/repository'
import { useLawReader } from '@/subsystems/law-repository/composables/useLawReader'
import { fmtD, fmtNum } from '@/shared/utils/format'

const { lawId, law, setQuery, router } = useLawQuery()
const cur = computed(() => currentVersion(law.value))
const mode = ref(null) // null | 'edit' | 'new'
const editNo = ref(null)
const form = reactive({ publishedOn: '', effectiveOn: '', content: '', changeNote: '' })
const err = ref({})
const editVersion = computed(() => law.value.versions.find(v => v.no === editNo.value))

watch(lawId, () => close())
function close () { mode.value = null; editNo.value = null; err.value = {} }
function openEdit (no) {
  const v = law.value.versions.find(x => x.no === no)
  Object.assign(form, { publishedOn: v.publishedOn, effectiveOn: v.effectiveOn, content: v.content, changeNote: '' })
  mode.value = 'edit'; editNo.value = no; err.value = {}
}
function openNew () {
  const c = cur.value
  Object.assign(form, { publishedOn: '', effectiveOn: '', content: c.content.replace(`ฉบับที่ ${c.no}`, `ฉบับที่ ${c.no + 1}`), changeNote: '' })
  mode.value = 'new'; editNo.value = null; err.value = {}
}

function validate () {
  const e = {}
  const text = form.content.trim()
  if (!form.publishedOn) e.publishedOn = 'กรุณาระบุวันที่ประกาศ'
  if (!form.effectiveOn) e.effectiveOn = 'กรุณาระบุวันที่มีผลใช้บังคับ'
  else if (form.publishedOn && form.effectiveOn < form.publishedOn) e.effectiveOn = 'วันที่มีผลใช้บังคับต้องไม่ก่อนวันที่ประกาศ'
  if (!text) e.content = mode.value === 'new' ? 'กรุณากรอกเนื้อหากฎหมายฉบับเต็ม' : 'กรุณากรอกเนื้อหากฎหมาย'
  else if (mode.value === 'new' && text === cur.value.content) e.content = 'เนื้อหาเหมือนฉบับปัจจุบันทุกตัวอักษร หากไม่มีการเปลี่ยนแปลงไม่ต้องสร้างเวอร์ชันใหม่'
  if (!form.changeNote.trim()) e.changeNote = mode.value === 'new' ? 'กรุณาระบุสาระสำคัญที่เปลี่ยน' : 'กรุณาระบุสิ่งที่แก้ไข'
  return e
}

async function submit () {
  err.value = validate()
  if (Object.keys(err.value).length) { await nextTick(); document.querySelector('.has-err input, .has-err textarea')?.focus(); return }
  const data = { publishedOn: form.publishedOn, effectiveOn: form.effectiveOn, content: form.content.trim(), changeNote: form.changeNote.trim() }
  const l = law.value, c = cur.value
  if (mode.value === 'edit') {
    const ok = await confirmDialog({ title: 'ยืนยันการแก้ไขเล็กน้อย', icon: 'pencil', okLabel: 'ยืนยันและบันทึก', intro: 'แก้ไขในฉบับเดิมโดยไม่สร้างเวอร์ชันใหม่ ตามที่คุณเลือก',
      rows: [['กฎหมาย', l.name], ['เวอร์ชัน', `ฉบับที่ ${editNo.value}`], ['สิ่งที่แก้ไข', data.changeNote]] })
    if (!ok) return
    try { await actions.editVersionMinor(l.id, editNo.value, data); toast('ok', 'บันทึกการแก้ไขแล้ว', `ฉบับที่ ${editNo.value} · รอตรวจสอบซ้ำ`); close() } catch (e) { saveFailed(e) }
  } else {
    const ok = await confirmDialog({ title: 'ยืนยันการบันทึกเวอร์ชันใหม่', icon: 'git-branch', okLabel: 'ยืนยันและบันทึกเวอร์ชันใหม่',
      intro: `เวอร์ชันใหม่จะเป็นฉบับปัจจุบัน และฉบับที่ ${c.no} จะกลายเป็นฉบับเก่า โปรดตรวจสอบก่อนยืนยัน`,
      rows: [['กฎหมาย', l.name], ['เวอร์ชันใหม่', `ฉบับที่ ${c.no + 1}`], ['เชื่อมโยงกับฉบับก่อนหน้า', `ฉบับที่ ${c.no}`],
        ['วันที่ประกาศ / มีผลใช้บังคับ', `${fmtD(data.publishedOn)} / ${fmtD(data.effectiveOn)}`], ['เนื้อหาฉบับเต็ม', `${fmtNum(data.content.length)} ตัวอักษร`], ['สาระสำคัญที่เปลี่ยน', data.changeNote]] })
    if (!ok) return
    try { const r = await actions.createVersion(l.id, data); toast('ok', `สร้างฉบับที่ ${r?.no ?? c.no + 1} แล้ว`, 'เวอร์ชันใหม่อยู่ในรายการที่ต้องตรวจสอบ และยังไม่มีสรุปที่ตรวจสอบแล้ว'); close() } catch (e) { saveFailed(e) }
  }
}
const { readLaw } = useLawReader()
const readVersion = no => router.push(readLaw(law.value.id, no))
</script>

<template>
  <PageHeader title="จัดการเวอร์ชันกฎหมาย" :crumbs="[{ label: 'หน้าหลัก', to: { name: 'home' } }, { label: 'จัดการข้อมูลกฎหมาย', to: { name: 'laws' } }, { label: 'จัดการเวอร์ชันกฎหมาย' }]">
    <template #actions>
      <BaseButton variant="outline" icon="pencil" @click="openEdit(cur.no)">แก้ไขฉบับปัจจุบัน (เล็กน้อย)</BaseButton>
      <BaseButton icon="plus" @click="openNew">สร้างเวอร์ชันใหม่</BaseButton>
    </template>
  </PageHeader>

  <div class="card tight">
    <FormField id="vm-law" label="เลือกกฎหมาย" required><LawSelect id="vm-law" :model-value="lawId" @update:model-value="id => setQuery({ law: id })" /></FormField>
  </div>
  <InfoBanner title="ผู้ดูแลระบบเป็นผู้เลือกประเภทการเปลี่ยนแปลง" message="แก้ไขเล็กน้อย (พิมพ์ผิด จัดรูปแบบ) → แก้ในฉบับเดิม · ข้อกำหนดสำคัญเปลี่ยน → สร้างเวอร์ชันใหม่ที่เชื่อมโยงกับฉบับก่อนหน้า ระบบไม่ตัดสินใจแทน" />

  <form v-if="mode" class="card" novalidate style="border:2px solid var(--olive)" @submit.prevent="submit">
    <div class="row">
      <h2 v-if="mode === 'edit'">แก้ไขเล็กน้อย: ฉบับที่ {{ editNo }}</h2>
      <h2 v-else>สร้างเวอร์ชันใหม่: ฉบับที่ {{ cur.no + 1 }}</h2>
      <VersionBadge v-if="mode === 'edit'" :law="law" :no="editNo" />
      <span class="spacer" />
      <button type="button" class="icon-btn" aria-label="ปิดแบบฟอร์ม" @click="close"><AppIcon name="x" /></button>
    </div>
    <InfoBanner v-if="mode === 'edit'" title="ใช้สำหรับการแก้ไขที่ไม่เปลี่ยนสาระสำคัญ" message="เช่น แก้คำพิมพ์ผิด จัดรูปแบบ หรือแก้วันที่ที่บันทึกผิด การแก้ไขจะถูกบันทึกในประวัติการแก้ไข และข้อมูลจะกลับเป็น “รอตรวจสอบ”" />
    <div v-else class="row" style="gap:8px"><AppIcon name="link" :size="16" /><span class="t2">เชื่อมโยงกับฉบับก่อนหน้า: <b>ฉบับที่ {{ cur.no }}</b> (ฉบับปัจจุบัน) — เมื่อบันทึก ฉบับที่ {{ cur.no }} จะกลายเป็นฉบับเก่า</span></div>
    <div class="grid2">
      <FormField id="vf-pub" label="วันที่ประกาศ" required :error="err.publishedOn"><input id="vf-pub" v-model="form.publishedOn" class="input" type="date"></FormField>
      <FormField id="vf-eff" label="วันที่มีผลใช้บังคับ" required :error="err.effectiveOn"><input id="vf-eff" v-model="form.effectiveOn" class="input" type="date"></FormField>
    </div>
    <FormField id="vf-text" :label="mode === 'new' ? 'เนื้อหากฎหมายฉบับเต็มของเวอร์ชันใหม่' : 'เนื้อหากฎหมายฉบับเต็ม'" required :error="err.content" :help="mode === 'new' ? 'เริ่มจากเนื้อหาฉบับปัจจุบัน แก้ไขส่วนที่เปลี่ยนแปลง' : ''">
      <textarea id="vf-text" v-model="form.content" class="textarea legal" />
    </FormField>
    <FormField id="vf-note" :label="mode === 'new' ? 'สาระสำคัญที่เปลี่ยน' : 'สิ่งที่แก้ไข'" required :error="err.changeNote">
      <input id="vf-note" v-model="form.changeNote" class="input" :placeholder="mode === 'new' ? 'เช่น ปรับหลักเกณฑ์การยื่นคำขอ' : 'เช่น แก้คำพิมพ์ผิดในมาตรา 4'">
    </FormField>
    <div class="actions" style="justify-content:flex-end">
      <BaseButton variant="outline" @click="close">ยกเลิก</BaseButton>
      <BaseButton type="submit" :icon="mode === 'new' ? 'git-branch' : 'save'">{{ mode === 'new' ? 'ตรวจทานและบันทึกเวอร์ชันใหม่' : 'บันทึกการแก้ไข' }}</BaseButton>
    </div>
  </form>

  <section class="card" style="padding:0;gap:0" aria-label="รายการเวอร์ชัน">
    <VersionTimeline :law="law" manage @read="readVersion" @edit="openEdit" />
  </section>
</template>
