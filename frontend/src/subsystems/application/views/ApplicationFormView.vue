<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import ChoiceCardGroup from '@/shared/ui/ChoiceCardGroup.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import FormField from '@/shared/ui/FormField.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import StepIndicator from '@/shared/ui/StepIndicator.vue'
import { useSession } from '@/shared/auth/session'
import { confirmDialog, saveFailed, toast } from '@/shared/composables/useFeedback'
import { fmtDT } from '@/shared/utils/format'
import ApplicationStatusBadge from '../components/ApplicationStatusBadge.vue'
import {
  APPLICATION_TYPES,
  CROP_TYPES,
  DOCUMENT_VERIFY_META,
  EDITABLE_STATUSES,
  REQUIRED_DOCUMENT_TYPES
} from '../constants/applicationMeta'
import {
  createApplication,
  getApplication,
  updateApplication,
  uploadApplicationFile
} from '../services/applicationApi'

const route = useRoute()
const router = useRouter()
const { user } = useSession()

const editId = computed(() => (route.params.id ? Number(route.params.id) : null))
const isEdit = computed(() => Boolean(editId.value))

const STEPS = [
  { key: 'applicant', label: 'ประเภทคำขอและผู้ยื่น' },
  { key: 'variety', label: 'ข้อมูลพันธุ์พืช' },
  { key: 'documents', label: 'แนบเอกสารประกอบ' },
  { key: 'review', label: 'ตรวจสอบและส่งคำขอ' }
]

const currentStep = ref('applicant')
const loading = ref(false)
const loadError = ref('')
const saving = ref(false)
const uploading = ref(false)
const existingApp = ref(null)

const form = reactive({
  ApplicationType: APPLICATION_TYPES[0].value,
  Applicant: {
    FullName: user.value?.name || '',
    Citizen_Id: '',
    Phone: '',
    Address: ''
  },
  PlantVarietyDetail: {
    CropType: '',
    VarietyNameTH: '',
    VarietyNameEN: '',
    OriginHistory: '',
    MorphologyTrait: '',
    PlantingLocation: ''
  },
  Documents: []
})

const selectedDocType = ref(REQUIRED_DOCUMENT_TYPES[0].type)
const fileInputEl = ref(null)
const replaceFileInputEl = ref(null)
const replaceDocIndex = ref(null)
const errors = reactive({})

const isRevisionMode = computed(() => existingApp.value?.CurrentStatus === 'NEED_REVISION')
const latestRevisionRemark = computed(() => {
  if (!isRevisionMode.value) return ''
  const logs = existingApp.value?.StatusLogs || []
  const revLog = [...logs].reverse().find(l => l.ToStatus === 'NEED_REVISION')
  return revLog?.Remark || 'กรุณาตรวจสอบและแก้ไขข้อมูลหรือเอกสารตามหมายเหตุของเจ้าหน้าที่'
})

async function loadExisting () {
  if (!editId.value) return
  loading.value = true
  loadError.value = ''
  try {
    const data = await getApplication(editId.value)
    if (!EDITABLE_STATUSES.includes(data.CurrentStatus)) {
      loadError.value = 'คำขอนี้ไม่อยู่ในสถานะที่สามารถแก้ไขได้'
      return
    }
    existingApp.value = data
    form.ApplicationType = data.ApplicationType || APPLICATION_TYPES[0].value
    Object.assign(form.Applicant, {
      FullName: data.Applicant?.FullName || '',
      Citizen_Id: data.Applicant?.Citizen_Id || '',
      Phone: data.Applicant?.Phone || '',
      Address: data.Applicant?.Address || ''
    })
    Object.assign(form.PlantVarietyDetail, {
      CropType: data.PlantVarietyDetail?.CropType || '',
      VarietyNameTH: data.PlantVarietyDetail?.VarietyNameTH || '',
      VarietyNameEN: data.PlantVarietyDetail?.VarietyNameEN || '',
      OriginHistory: data.PlantVarietyDetail?.OriginHistory || '',
      MorphologyTrait: data.PlantVarietyDetail?.MorphologyTrait || '',
      PlantingLocation: data.PlantVarietyDetail?.PlantingLocation || ''
    })
    form.Documents = Array.isArray(data.Documents) ? [...data.Documents] : []
  } catch (e) {
    loadError.value = e?.message || 'ไม่สามารถโหลดข้อมูลคำขอได้'
  } finally {
    loading.value = false
  }
}

onMounted(loadExisting)

function clearErrors () {
  for (const k of Object.keys(errors)) delete errors[k]
}

function validateStep (stepKey, strictSubmit = false) {
  clearErrors()
  if (stepKey === 'applicant') {
    if (!form.ApplicationType) errors.ApplicationType = 'กรุณาเลือกประเภทคำขอ'
    if (!form.Applicant.FullName.trim()) errors.FullName = 'กรุณากรอกชื่อ-นามสกุลผู้ยื่นคำขอ'
    const cid = form.Applicant.Citizen_Id.replace(/\D/g, '')
    if (!cid || cid.length !== 13) errors.Citizen_Id = 'กรุณากรอกเลขบัตรประจำตัวประชาชน 13 หลัก'
    if (!form.Applicant.Phone.trim()) errors.Phone = 'กรุณากรอกเบอร์โทรศัพท์ติดต่อ'
    if (!form.Applicant.Address.trim()) errors.Address = 'กรุณากรอกที่อยู่ติดต่อ'
  } else if (stepKey === 'variety') {
    if (!form.PlantVarietyDetail.CropType) errors.CropType = 'กรุณาเลือกชนิดพืช'
    if (!form.PlantVarietyDetail.VarietyNameTH.trim()) errors.VarietyNameTH = 'กรุณากรอกชื่อพันธุ์พืช (ภาษาไทย)'
    if (!form.PlantVarietyDetail.OriginHistory.trim()) errors.OriginHistory = 'กรุณากรอกประวัติความเป็นมา/แหล่งที่มาของพันธุ์'
    if (!form.PlantVarietyDetail.MorphologyTrait.trim()) errors.MorphologyTrait = 'กรุณาระบุลักษณะประจำพันธุ์'
    if (!form.PlantVarietyDetail.PlantingLocation.trim()) errors.PlantingLocation = 'กรุณาระบุสถานที่ปลูก/แปลงทดลอง'
  } else if (stepKey === 'documents' && strictSubmit) {
    const hasRejected = form.Documents.some(d => d.VerifyStatus === 'REJECTED')
    if (hasRejected) {
      errors.Documents = 'ยังมีเอกสารที่ไม่ผ่านการตรวจสอบ กรุณาอัปโหลดไฟล์ใหม่ทับไฟล์เดิมหรือลบออกก่อนส่งคำขอ'
      return false
    }
    const missing = REQUIRED_DOCUMENT_TYPES
      .filter(req => req.required && !form.Documents.some(d => d.FileType === req.type))
      .map(req => req.type)
    if (missing.length) {
      errors.Documents = `กรุณาแนบเอกสารที่จำเป็นให้ครบถ้วน: ${missing.join(', ')}`
    }
  }
  return Object.keys(errors).length === 0
}

function goStep (targetKey) {
  const currentIdx = STEPS.findIndex(s => s.key === currentStep.value)
  const targetIdx = STEPS.findIndex(s => s.key === targetKey)
  if (targetIdx > currentIdx && !validateStep(currentStep.value, false)) {
    toast('err', 'ข้อมูลยังไม่ครบถ้วน', 'กรุณากรอกข้อมูลที่จำเป็นในขั้นตอนนี้ให้ครบก่อน')
    return
  }
  clearErrors()
  currentStep.value = targetKey
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

function nextStep () {
  const idx = STEPS.findIndex(s => s.key === currentStep.value)
  if (idx < STEPS.length - 1) goStep(STEPS[idx + 1].key)
}

function prevStep () {
  const idx = STEPS.findIndex(s => s.key === currentStep.value)
  if (idx > 0) {
    clearErrors()
    currentStep.value = STEPS[idx - 1].key
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }
}

async function onFileSelected (e) {
  const file = e.target.files?.[0]
  if (!file) return
  if (file.size > 10 * 1024 * 1024) {
    toast('err', 'ไฟล์มีขนาดใหญ่เกินกำหนด', 'ขนาดไฟล์ต้องไม่เกิน 10 MB ต่อไฟล์')
    e.target.value = ''
    return
  }

  uploading.value = true
  try {
    const uploaded = await uploadApplicationFile(file)
    form.Documents.push({
      FileName: uploaded.fileName || file.name,
      FileUrl: uploaded.fileUrl || '',
      FileType: selectedDocType.value,
      VerifyStatus: 'PENDING',
      OfficerRemark: '',
      UploadedAt: uploaded.uploadedAt || new Date().toISOString()
    })
    delete errors.Documents
    toast('ok', 'อัปโหลดเอกสารสำเร็จ', file.name)
  } catch (err) {
    toast('err', 'อัปโหลดไฟล์ไม่สำเร็จ', err?.message || 'กรุณาลองใหม่อีกครั้ง')
  } finally {
    uploading.value = false
    if (fileInputEl.value) fileInputEl.value.value = ''
  }
}

function removeDocument (idx) {
  form.Documents.splice(idx, 1)
  delete errors.Documents
}

function triggerReplaceDocument (idx) {
  replaceDocIndex.value = idx
  replaceFileInputEl.value?.click()
}

async function onReplaceFileSelected (e) {
  const file = e.target.files?.[0]
  const idx = replaceDocIndex.value
  if (!file || idx === null || !form.Documents[idx]) return
  if (file.size > 10 * 1024 * 1024) {
    toast('err', 'ไฟล์มีขนาดใหญ่เกินกำหนด', 'ขนาดไฟล์ต้องไม่เกิน 10 MB ต่อไฟล์')
    e.target.value = ''
    return
  }

  uploading.value = true
  try {
    const uploaded = await uploadApplicationFile(file)
    const prev = form.Documents[idx]
    form.Documents[idx] = {
      ...prev,
      FileName: uploaded.fileName || file.name,
      FileUrl: uploaded.fileUrl || '',
      VerifyStatus: 'PENDING',
      OfficerRemark: '',
      UploadedAt: uploaded.uploadedAt || new Date().toISOString()
    }
    delete errors.Documents
    toast('ok', 'อัปโหลดไฟล์ใหม่ทับเรียบร้อยแล้ว', file.name)
  } catch (err) {
    toast('err', 'อัปโหลดไฟล์ไม่สำเร็จ', err?.message || 'กรุณาลองใหม่อีกครั้ง')
  } finally {
    uploading.value = false
    replaceDocIndex.value = null
    if (replaceFileInputEl.value) replaceFileInputEl.value.value = ''
  }
}

const checklistStatus = computed(() =>
  REQUIRED_DOCUMENT_TYPES.map(req => ({
    ...req,
    uploadedCount: form.Documents.filter(d => d.FileType === req.type).length
  }))
)

function buildPayload (submitNow) {
  return {
    ApplicationType: form.ApplicationType,
    Applicant: {
      FullName: form.Applicant.FullName.trim(),
      Citizen_Id: form.Applicant.Citizen_Id.replace(/\D/g, ''),
      Phone: form.Applicant.Phone.trim(),
      Address: form.Applicant.Address.trim()
    },
    PlantVarietyDetail: {
      CropType: form.PlantVarietyDetail.CropType,
      VarietyNameTH: form.PlantVarietyDetail.VarietyNameTH.trim(),
      VarietyNameEN: form.PlantVarietyDetail.VarietyNameEN.trim(),
      OriginHistory: form.PlantVarietyDetail.OriginHistory.trim(),
      MorphologyTrait: form.PlantVarietyDetail.MorphologyTrait.trim(),
      PlantingLocation: form.PlantVarietyDetail.PlantingLocation.trim()
    },
    Documents: form.Documents,
    submitNow
  }
}

async function saveDraft () {
  if (!validateStep('applicant', false)) {
    currentStep.value = 'applicant'
    toast('err', 'กรุณาระบุข้อมูลผู้ยื่นคำขอ', 'อย่างน้อยต้องกรอกประเภทคำขอและข้อมูลผู้ยื่นให้ครบก่อนบันทึกร่าง')
    return
  }
  saving.value = true
  try {
    const payload = buildPayload(false)
    const saved = isEdit.value
      ? await updateApplication(editId.value, payload)
      : await createApplication(payload)
    toast('ok', 'บันทึกแบบร่างเรียบร้อยแล้ว', `เลขที่คำขอ ${saved.ApplicationNo}`)
    router.push({ name: 'application.detail', params: { id: saved.Application_Id } })
  } catch (e) {
    saveFailed(e)
  } finally {
    saving.value = false
  }
}

async function submitApplication () {
  for (const step of ['applicant', 'variety', 'documents']) {
    if (!validateStep(step, true)) {
      currentStep.value = step
      toast('err', 'ข้อมูลยังไม่ครบถ้วน', 'กรุณาตรวจสอบข้อมูลและเอกสารที่จำเป็นก่อนยื่นคำขอ')
      return
    }
  }

  const confirmed = await confirmDialog({
    title: isRevisionMode.value ? 'ยืนยันการส่งคำขอแก้ไข' : 'ยืนยันการยื่นคำขอ',
    icon: 'check-circle',
    okLabel: isRevisionMode.value ? 'ส่งคำขอแก้ไข' : 'ยืนยันยื่นคำขอ',
    intro: 'กรุณาตรวจสอบสรุปคำขอก่อนส่งให้เจ้าหน้าที่พิจารณา',
    rows: [
      ['ประเภทคำขอ', form.ApplicationType],
      ['ชื่อพันธุ์พืช (ไทย)', form.PlantVarietyDetail.VarietyNameTH],
      ['ชนิดพืช', form.PlantVarietyDetail.CropType],
      ['ผู้ยื่นคำขอ', form.Applicant.FullName],
      ['จำนวนเอกสารแนบ', `${form.Documents.length} ไฟล์`]
    ]
  })
  if (!confirmed) return

  saving.value = true
  try {
    const payload = buildPayload(true)
    const saved = isEdit.value
      ? await updateApplication(editId.value, payload)
      : await createApplication(payload)
    toast(
      'ok',
      isRevisionMode.value ? 'ส่งคำขอแก้ไขเรียบร้อยแล้ว' : 'ยื่นคำขอเรียบร้อยแล้ว',
      `เลขที่คำขอ ${saved.ApplicationNo}`
    )
    router.push({ name: 'application.detail', params: { id: saved.Application_Id } })
  } catch (e) {
    saveFailed(e)
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <PageHeader
    :title="isEdit ? `แก้ไขคำขอ ${existingApp?.ApplicationNo || ''}` : 'ยื่นคำขอรับรองและขึ้นทะเบียนใหม่'"
    :sub="isRevisionMode ? 'แก้ไขข้อมูลและเอกสารตามหมายเหตุของเจ้าหน้าที่ แล้วส่งคำขอเข้าสู่ระบบอีกครั้ง' : 'กรอกข้อมูลคำขอ 4 ขั้นตอน สามารถบันทึกแบบร่างไว้แก้ไขภายหลังได้'"
    :crumbs="[
      { label: 'หน้าหลัก', to: '/' },
      { label: 'รายการคำขอ', to: { name: 'application.list' } },
      { label: isEdit ? 'แก้ไขคำขอ' : 'ยื่นคำขอใหม่' }
    ]"
  >
    <template #actions>
      <BaseButton variant="outline" icon="arrow-left" :to="isEdit ? { name: 'application.detail', params: { id: editId } } : { name: 'application.list' }">
        ย้อนกลับ
      </BaseButton>
    </template>
  </PageHeader>

  <DemoDataNotice />

  <StateBlock v-if="loading" kind="loading" title="กำลังโหลดข้อมูลคำขอ" />

  <StateBlock v-else-if="loadError" kind="error" title="ไม่สามารถแก้ไขคำขอได้" :message="loadError">
    <BaseButton variant="outline" icon="arrow-left" :to="{ name: 'application.list' }">กลับหน้ารายการ</BaseButton>
  </StateBlock>

  <template v-else>
    <InfoBanner
      v-if="isRevisionMode"
      tone="err"
      icon="alert-circle"
      title="คำขอนี้ถูกส่งกลับเพื่อแก้ไข (NEED_REVISION)"
      :message="latestRevisionRemark"
    />

    <section class="card">
      <StepIndicator :steps="STEPS" :current="currentStep" />

      <InfoBanner
        v-if="Object.keys(errors).length"
        tone="err"
        icon="alert-circle"
        :title="`กรุณาตรวจสอบข้อมูล (${Object.keys(errors).length} รายการ)`"
        :message="Object.values(errors)[0]"
      />

      <!-- Step 1: ประเภทคำขอและผู้ยื่น -->
      <div v-if="currentStep === 'applicant'" class="stack s16">
        <div class="stack s8">
          <h2>1. ประเภทคำขอและข้อมูลผู้ยื่นคำขอ</h2>
          <p class="cap t2">เลือกประเภทคำขอที่ต้องการยื่น และระบุข้อมูลผู้ยื่นคำขอให้ตรงกับบัตรประจำตัวประชาชน</p>
        </div>

        <FormField id="app-type-choice" label="ประเภทคำขอ" required :error="errors.ApplicationType">
          <ChoiceCardGroup
            v-model="form.ApplicationType"
            name="applicationType"
            label="เลือกประเภทคำขอ"
            :options="APPLICATION_TYPES"
            :invalid="Boolean(errors.ApplicationType)"
          />
        </FormField>

        <div class="grid2">
          <FormField id="ap-name" label="ชื่อ-นามสกุลผู้ยื่นคำขอ" required :error="errors.FullName">
            <input id="ap-name" v-model="form.Applicant.FullName" class="input" placeholder="เช่น นายสมชาย ใจดี">
          </FormField>
          <FormField id="ap-cid" label="เลขประจำตัวประชาชน (13 หลัก)" required :error="errors.Citizen_Id">
            <input id="ap-cid" v-model="form.Applicant.Citizen_Id" class="input" maxlength="13" placeholder="กรอกตัวเลข 13 หลัก">
          </FormField>
        </div>

        <div class="grid2">
          <FormField id="ap-phone" label="เบอร์โทรศัพท์ติดต่อ" required :error="errors.Phone">
            <input id="ap-phone" v-model="form.Applicant.Phone" class="input" placeholder="เช่น 081-234-5678">
          </FormField>
          <FormField id="ap-addr" label="ที่อยู่ติดต่อได้" required :error="errors.Address">
            <input id="ap-addr" v-model="form.Applicant.Address" class="input" placeholder="บ้านเลขที่ หมู่ ตำบล อำเภอ จังหวัด รหัสไปรษณีย์">
          </FormField>
        </div>
      </div>

      <!-- Step 2: ข้อมูลพันธุ์พืช -->
      <div v-else-if="currentStep === 'variety'" class="stack s16">
        <div class="stack s8">
          <h2>2. ข้อมูลพันธุ์พืช (Plant Variety Detail)</h2>
          <p class="cap t2">ระบุรายละเอียดพันธุ์พืช แหล่งที่มา และลักษณะประจำพันธุ์ที่ใช้ประกอบการพิจารณา</p>
        </div>

        <div class="grid3">
          <FormField id="pv-crop" label="ชนิดพืช" required :error="errors.CropType">
            <select id="pv-crop" v-model="form.PlantVarietyDetail.CropType" class="select">
              <option value="">เลือกชนิดพืช</option>
              <option v-for="c in CROP_TYPES" :key="c" :value="c">{{ c }}</option>
            </select>
          </FormField>
          <FormField id="pv-th" label="ชื่อพันธุ์พืช (ภาษาไทย)" required :error="errors.VarietyNameTH">
            <input id="pv-th" v-model="form.PlantVarietyDetail.VarietyNameTH" class="input" placeholder="เช่น ข้าวหอมปทุมทอง 69">
          </FormField>
          <FormField id="pv-en" label="ชื่อพันธุ์พืช (ภาษาอังกฤษ)" help="ไม่บังคับ หากมีชื่อสากลให้ระบุเพิ่มเติม">
            <input id="pv-en" v-model="form.PlantVarietyDetail.VarietyNameEN" class="input" placeholder="เช่น Hom Pathum Thong 69">
          </FormField>
        </div>

        <FormField id="pv-loc" label="สถานที่ปลูก / แปลงทดลอง" required :error="errors.PlantingLocation">
          <input id="pv-loc" v-model="form.PlantVarietyDetail.PlantingLocation" class="input" placeholder="ระบุตำบล อำเภอ จังหวัด ที่ตั้งแปลงปลูก">
        </FormField>

        <FormField id="pv-origin" label="ประวัติความเป็นมา / แหล่งที่มาของพันธุ์" required :error="errors.OriginHistory">
          <textarea
            id="pv-origin"
            v-model="form.PlantVarietyDetail.OriginHistory"
            class="textarea"
            rows="3"
            placeholder="อธิบายแหล่งที่มา วิธีการคัดเลือก หรือการผสมพันธุ์"
          />
        </FormField>

        <FormField id="pv-trait" label="ลักษณะประจำพันธุ์ / ลักษณะทางพฤกษศาสตร์" required :error="errors.MorphologyTrait">
          <textarea
            id="pv-trait"
            v-model="form.PlantVarietyDetail.MorphologyTrait"
            class="textarea"
            rows="3"
            placeholder="ระบุลักษณะเด่น ความสูง ทรงพุ่ม สีดอก/ผล อายุเก็บเกี่ยว ฯลฯ"
          />
        </FormField>
      </div>

      <!-- Step 3: แนบเอกสารประกอบ -->
      <div v-else-if="currentStep === 'documents'" class="stack s16">
        <div class="stack s8">
          <h2>3. แนบเอกสารประกอบคำขอ</h2>
          <p class="cap t2">อัปโหลดเอกสารตามรายการเช็กลิสต์ด้านล่าง (รองรับไฟล์ PDF, JPG, PNG ขนาดไม่เกิน 10 MB ต่อไฟล์)</p>
        </div>

        <div class="checklist-box">
          <div v-for="item in checklistStatus" :key="item.type" class="checklist-row">
            <div class="row" style="gap:8px;flex-wrap:nowrap">
              <AppIcon
                :name="item.uploadedCount > 0 ? 'check-circle' : (item.required ? 'alert-circle' : 'info')"
                :size="18"
                :style="{ color: item.uploadedCount > 0 ? 'var(--ok)' : (item.required ? 'var(--warn)' : 'var(--text-2)') }"
              />
              <div class="stack" style="gap:2px">
                <span class="strong">
                  {{ item.type }}
                  <span v-if="item.required" class="req">*</span>
                </span>
                <span class="cap t2">{{ item.hint }}</span>
              </div>
            </div>
            <span :class="['badge', item.uploadedCount > 0 ? 'b-ok' : (item.required ? 'b-warn' : 'b-neu')]">
              {{ item.uploadedCount > 0 ? `แนบแล้ว (${item.uploadedCount})` : (item.required ? 'จำเป็นต้องแนบ' : 'เพิ่มเติม') }}
            </span>
          </div>
        </div>

        <div class="upload-bar">
          <FormField id="doc-type" label="ประเภทเอกสารที่จะอัปโหลด" style="flex:1 1 280px">
            <select id="doc-type" v-model="selectedDocType" class="select">
              <option v-for="req in REQUIRED_DOCUMENT_TYPES" :key="req.type" :value="req.type">{{ req.type }}</option>
            </select>
          </FormField>
          <div class="stack" style="gap:6px">
            <label class="cap strong" for="doc-file">เลือกไฟล์เอกสาร</label>
              <input
              id="doc-file"
              ref="fileInputEl"
              type="file"
              accept=".pdf,.jpg,.jpeg,.png"
              :disabled="uploading"
              @change="onFileSelected"
            >
            <input
              ref="replaceFileInputEl"
              data-testid="replace-doc-file"
              type="file"
              accept=".pdf,.jpg,.jpeg,.png"
              hidden
              :disabled="uploading"
              @change="onReplaceFileSelected"
            >
          </div>
        </div>

        <div v-if="form.Documents.length" class="tbl-wrap">
          <table class="tbl">
            <thead>
              <tr>
                <th>ประเภทเอกสาร</th>
                <th>ชื่อไฟล์</th>
                <th>สถานะตรวจ</th>
                <th>อัปโหลดเมื่อ</th>
                <th style="text-align:right">ลบ</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="(doc, idx) in form.Documents" :key="`${doc.FileName}-${idx}`">
                <td>{{ doc.FileType }}</td>
                <td>
                  <div class="stack" style="gap:2px">
                    <span class="strong">{{ doc.FileName }}</span>
                    <span v-if="doc.OfficerRemark" class="cap" style="color:var(--err)">
                      หมายเหตุเจ้าหน้าที่: {{ doc.OfficerRemark }}
                    </span>
                  </div>
                </td>
                <td>
                  <span :class="['vs', (DOCUMENT_VERIFY_META[doc.VerifyStatus] || DOCUMENT_VERIFY_META.PENDING).vsClass]">
                    <AppIcon :name="(DOCUMENT_VERIFY_META[doc.VerifyStatus] || DOCUMENT_VERIFY_META.PENDING).icon" :size="14" />
                    {{ (DOCUMENT_VERIFY_META[doc.VerifyStatus] || DOCUMENT_VERIFY_META.PENDING).label }}
                  </span>
                </td>
                <td class="cap t2">{{ fmtDT(doc.UploadedAt) }}</td>
                <td style="text-align:right">
                  <div class="row" style="justify-content:flex-end;gap:6px">
                    <BaseButton
                      v-if="doc.VerifyStatus === 'REJECTED'"
                      variant="outline"
                      size="sm"
                      icon="upload"
                      :disabled="uploading"
                      @click="triggerReplaceDocument(idx)"
                    >
                      อัปโหลดทับ
                    </BaseButton>
                    <BaseButton variant="ghost" size="sm" icon="trash" @click="removeDocument(idx)">ลบ</BaseButton>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <StateBlock v-else kind="empty" title="ยังไม่มีเอกสารแนบ" message="เลือกประเภทเอกสารและอัปโหลดไฟล์อย่างน้อย 3 รายการที่จำเป็น" />
      </div>

      <!-- Step 4: ตรวจสอบและส่งคำขอ -->
      <div v-else class="stack s16">
        <div class="stack s8">
          <h2>4. ตรวจสอบความถูกต้องก่อนส่งคำขอ</h2>
          <p class="cap t2">โปรดตรวจสอบข้อมูลทั้งหมดให้ถูกต้อง คุณสามารถบันทึกเป็นแบบร่างหรือกดยื่นคำขอทันที</p>
        </div>

        <div class="grid2">
          <div class="summary-panel">
            <div class="row" style="justify-content:space-between">
              <h3>ข้อมูลผู้ยื่นคำขอ</h3>
              <BaseButton variant="ghost" size="sm" icon="pencil" @click="goStep('applicant')">แก้ไข</BaseButton>
            </div>
            <dl class="sum">
              <dt>ประเภทคำขอ</dt><dd>{{ form.ApplicationType }}</dd>
              <dt>ชื่อ-นามสกุล</dt><dd>{{ form.Applicant.FullName }}</dd>
              <dt>เลขบัตรประชาชน</dt><dd>{{ form.Applicant.Citizen_Id }}</dd>
              <dt>เบอร์โทรศัพท์</dt><dd>{{ form.Applicant.Phone }}</dd>
              <dt>ที่อยู่</dt><dd>{{ form.Applicant.Address }}</dd>
            </dl>
          </div>

          <div class="summary-panel">
            <div class="row" style="justify-content:space-between">
              <h3>ข้อมูลพันธุ์พืช</h3>
              <BaseButton variant="ghost" size="sm" icon="pencil" @click="goStep('variety')">แก้ไข</BaseButton>
            </div>
            <dl class="sum">
              <dt>ชนิดพืช</dt><dd>{{ form.PlantVarietyDetail.CropType }}</dd>
              <dt>ชื่อพันธุ์ (ไทย)</dt><dd>{{ form.PlantVarietyDetail.VarietyNameTH }}</dd>
              <dt>ชื่อพันธุ์ (อังกฤษ)</dt><dd>{{ form.PlantVarietyDetail.VarietyNameEN || '–' }}</dd>
              <dt>สถานที่ปลูก</dt><dd>{{ form.PlantVarietyDetail.PlantingLocation }}</dd>
              <dt>ประวัติ/ที่มา</dt><dd>{{ form.PlantVarietyDetail.OriginHistory }}</dd>
              <dt>ลักษณะเด่น</dt><dd>{{ form.PlantVarietyDetail.MorphologyTrait }}</dd>
            </dl>
          </div>
        </div>

        <div class="summary-panel">
          <div class="row" style="justify-content:space-between">
            <h3>เอกสารแนบ ({{ form.Documents.length }} รายการ)</h3>
            <BaseButton variant="ghost" size="sm" icon="pencil" @click="goStep('documents')">จัดการเอกสาร</BaseButton>
          </div>
          <ul v-if="form.Documents.length" class="doc-summary">
            <li v-for="(d, i) in form.Documents" :key="i">
              <AppIcon name="file-text" :size="16" />
              <span class="strong">{{ d.FileType }}:</span>
              <span>{{ d.FileName }}</span>
            </li>
          </ul>
          <p v-else class="cap" style="color:var(--err)">ยังไม่มีเอกสารแนบ (กรุณาแนบเอกสารที่จำเป็นก่อนกดยื่นคำขอ)</p>
        </div>
      </div>

      <!-- Footer Navigation -->
      <div class="form-footer">
        <div class="row">
          <BaseButton v-if="currentStep !== 'applicant'" variant="outline" icon="chevron-left" :disabled="saving" @click="prevStep">
            ขั้นตอนก่อนหน้า
          </BaseButton>
        </div>

        <div class="row">
          <BaseButton
            v-if="!isRevisionMode"
            variant="secondary"
            icon="save"
            :disabled="saving"
            @click="saveDraft"
          >
            {{ saving ? 'กำลังบันทึก...' : 'บันทึกแบบร่าง' }}
          </BaseButton>

          <BaseButton
            v-if="currentStep !== 'review'"
            icon="chevron-right"
            :disabled="saving"
            @click="nextStep"
          >
            ขั้นตอนถัดไป
          </BaseButton>

          <BaseButton
            v-else
            icon="check"
            :disabled="saving"
            @click="submitApplication"
          >
            {{ saving ? 'กำลังส่งคำขอ...' : (isRevisionMode ? 'ส่งคำขอแก้ไข' : 'ยื่นคำขอ') }}
          </BaseButton>
        </div>
      </div>
    </section>
  </template>
</template>

<style scoped>
.checklist-box {
  border: 1px solid var(--border);
  border-radius: 10px;
  padding: 12px 16px;
  background: var(--bg-2);
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.checklist-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}
.upload-bar {
  display: flex;
  align-items: flex-end;
  gap: 16px;
  flex-wrap: wrap;
  padding: 14px 16px;
  border: 1px dashed var(--border);
  border-radius: 10px;
}
.summary-panel {
  border: 1px solid var(--border);
  border-radius: 10px;
  padding: 16px;
  background: var(--bg-2);
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.doc-summary {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.doc-summary li {
  display: flex;
  align-items: center;
  gap: 8px;
}
.form-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  padding-top: 16px;
  border-top: 1px solid var(--border);
}
</style>
