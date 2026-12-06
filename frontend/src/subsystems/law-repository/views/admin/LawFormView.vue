<script setup>
/* 3.1 Admin: add a law or edit its main data (name, type, status, source). */
import { computed, nextTick, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import { toast, saveFailed } from '@/shared/composables/useFeedback'
import { repo, lawById, actions } from '@/subsystems/law-repository/store/repository'
import { LAW_TYPES, LAW_STATUSES } from '@/subsystems/law-repository/config/lookups'

const route = useRoute()
const router = useRouter()
const editing = computed(() => (route.params.id ? lawById(route.params.id) : null))
const isNew = computed(() => !editing.value)
const l = editing.value
const form = reactive({ name: l?.name || '', type: l?.type || '', status: l?.status || '', source: l?.source || '', sourceUrl: l?.sourceUrl || '', description: l?.description || '' })
const err = ref({})
const saving = ref(false)
const errCount = computed(() => Object.keys(err.value).length)

function validate () {
  const e = {}
  const name = form.name.trim()
  if (!name) e.name = 'กรุณากรอกชื่อกฎหมาย'
  else if (repo.laws.some(x => x.name === name && x.id !== editing.value?.id)) e.name = 'มีกฎหมายชื่อนี้ในระบบแล้ว'
  if (!form.type) e.type = 'กรุณาเลือกประเภทกฎหมาย'
  if (!form.status) e.status = 'กรุณาเลือกสถานะทางกฎหมาย'
  if (!form.source.trim()) e.source = 'กรุณาระบุแหล่งที่มา'
  if (form.sourceUrl.trim() && !/^https?:\/\/\S+\.\S+/.test(form.sourceUrl.trim())) e.sourceUrl = 'รูปแบบลิงก์ไม่ถูกต้อง ต้องขึ้นต้นด้วย http:// หรือ https://'
  return e
}

async function submit () {
  err.value = validate()
  if (errCount.value) { await nextTick(); document.querySelector('.has-err input, .has-err select')?.focus(); return }
  const data = { name: form.name.trim(), type: form.type, status: form.status, source: form.source.trim(), sourceUrl: form.sourceUrl.trim(), description: form.description.trim() }
  saving.value = true
  try {
    if (isNew.value) {
      await actions.createLaw(data)
      toast('ok', 'เพิ่มกฎหมายแล้ว', 'ขั้นต่อไป: บันทึกเนื้อหาฉบับเต็มที่หน้า “จัดการเนื้อหากฎหมาย”')
    } else {
      await actions.updateLaw(editing.value.id, data)
      toast('ok', 'บันทึกการแก้ไขแล้ว', `${data.name} · ข้อมูลหลักจะรอการตรวจสอบซ้ำ`)
    }
    router.push({ name: 'laws' })
  } catch (e) {
    saveFailed(e)
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <PageHeader :title="isNew ? 'เพิ่มกฎหมายใหม่' : 'แก้ไขข้อมูลกฎหมาย'" sub="ช่องที่มีเครื่องหมาย * จำเป็นต้องกรอก"
              :crumbs="[{ label: 'หน้าหลัก', to: { name: 'home' } }, { label: 'จัดการข้อมูลกฎหมาย', to: { name: 'laws' } }, { label: isNew ? 'เพิ่มกฎหมาย' : 'แก้ไขข้อมูลกฎหมาย' }]" />
  <InfoBanner v-if="errCount" tone="err" icon="alert-circle" :title="`กรุณาแก้ไขข้อมูล ${errCount} ช่อง`" message="ตรวจสอบช่องที่มีข้อความสีแดงด้านล่าง" />

  <form class="card" novalidate style="max-width:880px;gap:20px" @submit.prevent="submit">
    <fieldset class="fsec">
      <legend>ข้อมูลหลักของกฎหมาย</legend>
      <p class="fsec-d">ชื่อ ประเภท และสถานะที่แสดงในผลการค้นหา</p>
      <FormField id="lw-name" label="ชื่อกฎหมาย" required :error="err.name">
        <input id="lw-name" v-model="form.name" class="input" placeholder="เช่น ประกาศ เรื่อง ..." :aria-invalid="!!err.name" :aria-describedby="err.name ? 'lw-name-err' : null">
      </FormField>
      <div class="grid2">
        <FormField id="lw-type" label="ประเภทกฎหมาย" required :error="err.type">
          <select id="lw-type" v-model="form.type" class="select" :aria-invalid="!!err.type"><option value="">เลือกประเภทกฎหมาย</option><option v-for="t in LAW_TYPES" :key="t">{{ t }}</option></select>
        </FormField>
        <FormField id="lw-status" label="สถานะทางกฎหมาย" required :error="err.status">
          <select id="lw-status" v-model="form.status" class="select" :aria-invalid="!!err.status"><option value="">เลือกสถานะ</option><option v-for="s in LAW_STATUSES" :key="s">{{ s }}</option></select>
        </FormField>
      </div>
    </fieldset>
    <fieldset class="fsec">
      <legend>แหล่งที่มา</legend>
      <p class="fsec-d">ใช้อ้างอิงและเปิดเอกสารต้นฉบับ</p>
      <div class="grid2">
        <FormField id="lw-source" label="แหล่งที่มา" required :error="err.source"><input id="lw-source" v-model="form.source" class="input" placeholder="เช่น ราชกิจจานุเบกษา"></FormField>
        <FormField id="lw-url" label="ลิงก์เอกสารต้นฉบับ" :error="err.sourceUrl" help="ใช้สำหรับปุ่ม “เปิดแหล่งที่มาต้นฉบับ”"><input id="lw-url" v-model="form.sourceUrl" class="input" type="url" placeholder="https://"></FormField>
      </div>
    </fieldset>
    <fieldset class="fsec">
      <legend>ข้อมูลพื้นฐานเพิ่มเติม</legend>
      <FormField id="lw-desc" label="รายละเอียดโดยย่อ" help="เนื้อหาฉบับเต็ม เวอร์ชัน หัวข้อ และพืชที่เกี่ยวข้อง จัดการได้จากเมนูของแต่ละส่วน">
        <textarea id="lw-desc" v-model="form.description" class="textarea" placeholder="อธิบายว่ากฎหมายนี้เกี่ยวกับอะไร" />
      </FormField>
    </fieldset>
    <div class="form-foot">
      <BaseButton variant="outline" :to="{ name: 'laws' }">ยกเลิก</BaseButton>
      <BaseButton type="submit" :icon="saving ? 'loader' : 'save'" :icon-spin="saving" :disabled="saving">{{ isNew ? 'เพิ่มกฎหมาย' : 'บันทึกการแก้ไข' }}</BaseButton>
    </div>
  </form>
</template>
