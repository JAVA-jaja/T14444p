<script setup>
/* U8: add a requirement (creates draft version 1) or edit the requirement's draft.
   Published versions are read-only — DraftGate offers to create a draft first. */
import { computed, nextTick, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import DemoDataNotice from '@/subsystems/plant-activity/components/PlantDataNotice.vue'
import DraftGate from '@/subsystems/plant-activity/components/DraftGate.vue'
import { toast, saveFailed } from '@/shared/composables/useFeedback'
import { plantAdminApi } from '@/subsystems/plant-activity/services/plantCheckApi'
import { useAdminRequirement } from '@/subsystems/plant-activity/composables/useAdminRequirement'
import { JURISDICTION, PERMIT } from '@/subsystems/plant-activity/config/lookups'

const router = useRouter()
const { id, detail, loading, error, draft } = useAdminRequirement({ fromParams: true })
const isNew = computed(() => !id.value)
const PERMITS = ['required', 'conditional', 'not_required']

const blank = () => ({ title: '', jurisdiction: 'TH', permit: '', checksVarietyStatus: false, conditions: '', plainSummary: '', effectiveFrom: '', note: '' })
const form = reactive(blank())
watch(draft, d => { Object.assign(form, blank(), d ? { title: d.title, jurisdiction: d.jurisdiction, permit: d.permit, checksVarietyStatus: d.checksVarietyStatus, conditions: d.conditions, plainSummary: d.plainSummary || '', effectiveFrom: d.effectiveFrom, note: d.note } : {}) }, { immediate: true })

const err = ref({})
const saving = ref(false)
const errCount = computed(() => Object.keys(err.value).length)
const hasDestRows = computed(() => draft.value?.applicability.length && form.jurisdiction !== draft.value.jurisdiction)

function validate () {
  const e = {}
  if (!form.title.trim()) e.title = 'กรุณากรอกชื่อข้อกำหนด'
  if (!form.jurisdiction) e.jurisdiction = 'กรุณาเลือกเขตอำนาจ'
  if (!form.permit) e.permit = 'กรุณาเลือกผลด้านการขออนุญาต'
  if (!form.conditions.trim()) e.conditions = 'กรุณากรอกรายละเอียดเงื่อนไข'
  return e
}

async function submit () {
  err.value = validate()
  if (errCount.value) { await nextTick(); document.querySelector('.has-err input, .has-err select, .has-err textarea')?.focus(); return }
  const data = { ...form, title: form.title.trim(), conditions: form.conditions.trim(), plainSummary: form.plainSummary.trim(), note: form.note.trim() }
  saving.value = true
  try {
    if (isNew.value) {
      const { id: newId } = await plantAdminApi.createRequirement(data)
      toast('ok', 'เพิ่มข้อกำหนดแล้ว (ร่างฉบับที่ 1)', 'ขั้นต่อไป: กำหนดชนิดพืชและกิจกรรมที่ข้อกำหนดนี้ใช้')
      router.push({ name: 'plant.relations', query: { id: newId } })
    } else {
      await plantAdminApi.updateDraft(id.value, data)
      toast('ok', `บันทึกร่างฉบับที่ ${draft.value.no} แล้ว`, 'ร่างจะยังไม่ถูกใช้ตรวจสอบจนกว่าจะเผยแพร่')
      router.push({ name: 'plant.requirement', params: { id: id.value } })
    }
  } catch (e) { saveFailed(e) } finally { saving.value = false }
}
const title = computed(() => (isNew.value ? 'เพิ่มข้อกำหนด' : 'แก้ไขข้อกำหนด'))
const crumbs = computed(() => [{ label: 'หน้าหลัก', to: { name: 'plant.home' } }, { label: 'จัดการข้อกำหนด', to: { name: 'plant.requirements' } }, { label: title.value }])
</script>

<template>
  <PageHeader :title="title" :sub="isNew ? 'ข้อกำหนดใหม่จะเป็นร่างฉบับที่ 1 จนกว่าจะเผยแพร่ · ช่องที่มี * จำเป็นต้องกรอก' : (detail ? `${detail.code} · ช่องที่มี * จำเป็นต้องกรอก` : '')" :crumbs="crumbs" />
  <DemoDataNotice />

  <StateBlock v-if="error" kind="error" title="ไม่พบข้อมูลข้อกำหนด" :message="error"><BaseButton icon="arrow-left" :to="{ name: 'plant.requirements' }">กลับไปรายการข้อกำหนด</BaseButton></StateBlock>
  <StateBlock v-else-if="loading" kind="loading" title="กำลังโหลด…" />
  <DraftGate v-else-if="isNew || detail" :detail="detail" :bypass="isNew" @update:detail="d => (detail = d)">
    <template #default>
      <InfoBanner v-if="errCount" tone="err" icon="alert-circle" :title="`กรุณาแก้ไขข้อมูล ${errCount} ช่อง`" message="ตรวจสอบช่องที่มีข้อความสีแดงด้านล่าง" />
      <form class="card" novalidate style="max-width:880px;gap:20px" @submit.prevent="submit">
        <fieldset class="fsec">
          <legend>ข้อมูลข้อกำหนด</legend>
          <p class="fsec-d">ข้อความที่เกษตรกรเห็นในผลการตรวจสอบ</p>
          <FormField id="rq-title" label="ชื่อข้อกำหนด" required :error="err.title">
            <input id="rq-title" v-model="form.title" class="input" placeholder="เช่น การจำหน่ายเมล็ดพันธุ์ข้าว" :aria-invalid="!!err.title">
          </FormField>
          <div class="grid2">
            <FormField id="rq-jur" label="เขตอำนาจ" required :error="err.jurisdiction" help="ข้อกำหนดของประเทศปลายทางใช้กับกิจกรรมส่งออกเท่านั้น">
              <select id="rq-jur" v-model="form.jurisdiction" class="select"><option v-for="(l, k) in JURISDICTION" :key="k" :value="k">{{ l }}</option></select>
            </FormField>
            <FormField id="rq-permit" label="ผลด้านการขออนุญาต" required :error="err.permit">
              <select id="rq-permit" v-model="form.permit" class="select" :aria-invalid="!!err.permit"><option value="">เลือกผล</option><option v-for="k in PERMITS" :key="k" :value="k">{{ PERMIT[k].label }}</option></select>
            </FormField>
          </div>
          <InfoBanner v-if="hasDestRows" tone="warn" icon="alert-circle" title="เปลี่ยนเขตอำนาจแล้ว ต้องตรวจความสัมพันธ์พืชและกิจกรรมอีกครั้ง"
                      message="กฎหมายไทยไม่ใช้ประเทศปลายทาง ส่วนข้อกำหนดของประเทศปลายทางต้องเป็นกิจกรรมส่งออกและระบุประเทศ" />
          <FormField id="rq-cond" label="รายละเอียดเงื่อนไข" required :error="err.conditions" help="สรุปเงื่อนไขจากตัวบท อ้างเลขมาตราได้ (เช่น มาตรา 33) · เกษตรกรกดเลขมาตราเพื่อดูถ้อยคำจริงได้">
            <textarea id="rq-cond" v-model="form.conditions" class="textarea" placeholder="สิ่งที่เกษตรกรต้องปฏิบัติตาม" :aria-invalid="!!err.conditions" />
          </FormField>
          <FormField id="rq-plain" label="สรุปง่าย ๆ สำหรับเกษตรกร (ไม่บังคับ)" help="หนึ่งบรรทัดต่อหนึ่งกรณี เช่น “แลกเปลี่ยนใช้เอง ไม่ได้หวังกำไร → ไม่ต้องขออนุญาต” · ใช้คำง่าย ๆ และต้องตรงกับรายละเอียดเงื่อนไขและตัวบท · แสดงบนสุดของผลการตรวจสอบ และตรวจทานพร้อมฉบับนี้">
            <textarea id="rq-plain" v-model="form.plainSummary" class="textarea" rows="4" placeholder="กรณีที่ 1 → ต้องทำอะไร&#10;กรณีที่ 2 → ต้องทำอะไร" />
          </FormField>
          <label class="check"><input v-model="form.checksVarietyStatus" type="checkbox">แสดงสถานะการขึ้นทะเบียน / การคุ้มครองพันธุ์จากทะเบียนพันธุ์พืช เมื่อใช้ข้อกำหนดนี้</label>
        </fieldset>
        <fieldset class="fsec">
          <legend>เวอร์ชัน</legend>
          <div class="grid2">
            <FormField id="rq-eff" label="วันที่มีผลบังคับใช้" help="ต้องกำหนดก่อนเผยแพร่ · แก้ได้ที่หน้าจัดการเวอร์ชันด้วย">
              <input id="rq-eff" v-model="form.effectiveFrom" class="input" type="date">
            </FormField>
            <FormField id="rq-note" label="หมายเหตุการเปลี่ยนแปลง" help="เช่น ปรับเงื่อนไขตามประกาศฉบับใหม่">
              <input id="rq-note" v-model="form.note" class="input">
            </FormField>
          </div>
        </fieldset>
        <p v-if="isNew" class="cap t2">หลังบันทึก: กำหนดพืชและกิจกรรม → เอกสาร → แหล่งอ้างอิง → เผยแพร่</p>
        <div class="form-foot">
          <BaseButton variant="outline" :to="isNew ? { name: 'plant.requirements' } : { name: 'plant.requirement', params: { id } }">ยกเลิก</BaseButton>
          <BaseButton type="submit" :icon="saving ? 'loader' : 'save'" :icon-spin="saving" :disabled="saving">{{ isNew ? 'เพิ่มข้อกำหนด' : 'บันทึกร่าง' }}</BaseButton>
        </div>
      </form>
    </template>
    <template #readonly>
      <BaseButton variant="outline" icon="eye" :to="{ name: 'plant.requirement', params: { id } }">ดูฉบับที่เผยแพร่แล้ว</BaseButton>
    </template>
  </DraftGate>
</template>
