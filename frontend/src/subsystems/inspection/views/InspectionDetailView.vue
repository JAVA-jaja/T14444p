<script setup>
/* หน้าตรวจสอบและพิจารณาอนุมัติคำขอ (InspectionDetailView)
   ครอบคลุม TaskAssignment, ตรวจเอกสารรายไฟล์ (DocumentRejectType), InspectionRecord และ ApprovalDecision */
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import PageHeader from '@/shared/ui/PageHeader.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import FormField from '@/shared/ui/FormField.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import ApplicationStatusBadge from '@/subsystems/application/components/ApplicationStatusBadge.vue'
import { useSession } from '@/shared/auth/session'
import { saveFailed, toast } from '@/shared/composables/useFeedback'
import { fmtDT } from '@/shared/utils/format'
import { inspectionApi } from '../services/inspectionApi'
import {
  APPLICATION_TYPE_MAP,
  APPLICATION_STATUSES,
  DOCUMENT_VERIFY_STATUSES,
  PRIORITY_LEVELS,
  ASSIGNMENT_STATUSES,
  DOCUMENT_REJECT_TYPES,
  OFFICER_ROSTER,
  isInspectableStatus
} from '../constants/inspectionMeta'

const route = useRoute()
const { can, state: session } = useSession()

const loading = ref(true)
const error = ref('')
const detail = ref(null)

const assigning = ref(false)
const starting = ref(false)
const savingDocId = ref(null)
const submittingDecision = ref(false)

const assignForm = reactive({
  AssignedOfficer_Id: OFFICER_ROSTER[0].User_Id,
  PriorityLevel: 'NORMAL'
})

const docEdits = reactive({})

const reviewForm = reactive({
  isDocumentComplete: true,
  isQualificationPassed: true,
  additionalDocRequest: '',
  remark: ''
})

const app = computed(() => detail.value?.application || null)
const assignment = computed(() => detail.value?.assignment || null)
const inspectionRecord = computed(() => detail.value?.inspectionRecord || null)
const approvalDecision = computed(() => detail.value?.approvalDecision || null)
const sortedLogs = computed(() => [...(app.value?.StatusLogs || [])].reverse())

const canInspect = computed(() => !!app.value && isInspectableStatus(app.value.CurrentStatus))

function syncFormsFromDetail (data) {
  if (data.assignment) {
    assignForm.AssignedOfficer_Id = data.assignment.AssignedOfficer_Id
    assignForm.PriorityLevel = data.assignment.PriorityLevel || 'NORMAL'
  }
  for (const doc of data.application?.Documents || []) {
    docEdits[doc.Document_Id] = {
      VerifyStatus: doc.VerifyStatus || 'PENDING',
      RejectionType_Id: doc.RejectionType_Id || 1,
      OfficerRemark: doc.OfficerRemark || ''
    }
  }
  if (data.inspectionRecord) {
    reviewForm.isDocumentComplete = data.inspectionRecord.IsDocumentComplete ?? true
    reviewForm.isQualificationPassed = data.inspectionRecord.IsQualificationPassed ?? true
    reviewForm.additionalDocRequest = data.inspectionRecord.AdditionalDocRequest || ''
    reviewForm.remark = data.inspectionRecord.OfficerComment || ''
  } else {
    reviewForm.isDocumentComplete = true
    reviewForm.isQualificationPassed = true
    reviewForm.additionalDocRequest = ''
    reviewForm.remark = ''
  }
}

async function loadDetail () {
  loading.value = true
  error.value = ''
  try {
    const data = await inspectionApi.getDetail(route.params.id)
    detail.value = data
    syncFormsFromDetail(data)
  } catch (e) {
    error.value = e?.message || 'ไม่สามารถโหลดข้อมูลคำขอสำหรับตรวจสอบได้'
  } finally {
    loading.value = false
  }
}

onMounted(loadDetail)
watch(() => route.params.id, loadDetail)
watch(() => session.simulate.searchError, loadDetail)

async function handleAssign () {
  if (!app.value) return
  assigning.value = true
  try {
    const officer = OFFICER_ROSTER.find(o => o.User_Id === Number(assignForm.AssignedOfficer_Id))
    await inspectionApi.assignTask(app.value.Application_Id, {
      AssignedOfficer_Id: Number(assignForm.AssignedOfficer_Id),
      AssignedOfficerName: officer?.FullName || '',
      PriorityLevel: assignForm.PriorityLevel
    })
    toast('ok', 'มอบหมายงานสำเร็จ', `มอบหมายคำขอ ${app.value.ApplicationNo} ให้ ${officer?.FullName || 'เจ้าหน้าที่'} แล้ว`)
    await loadDetail()
  } catch (e) {
    saveFailed(e)
  } finally {
    assigning.value = false
  }
}

async function handleStartReview () {
  if (!app.value) return
  starting.value = true
  try {
    const data = await inspectionApi.startReview(app.value.Application_Id)
    detail.value = data
    syncFormsFromDetail(data)
    toast('ok', 'รับเรื่องตรวจสอบแล้ว', `คำขอ ${app.value.ApplicationNo} เปลี่ยนเป็นสถานะ "กำลังตรวจสอบ"`)
  } catch (e) {
    saveFailed(e)
  } finally {
    starting.value = false
  }
}

function openFile (doc) {
  if (!doc.FileUrl || doc.FileUrl.startsWith('#')) {
    toast('info', 'ไฟล์ตัวอย่าง (โหมดสาธิต)', `ไฟล์ "${doc.FileName}" เป็นข้อมูลสาธิตในเบราว์เซอร์`)
    return
  }
  window.open(inspectionApi.resolveFileUrl(doc.FileUrl), '_blank', 'noopener,noreferrer')
}

async function handleSaveDocument (doc) {
  if (!app.value) return
  const edit = docEdits[doc.Document_Id]
  if (!edit) return
  if (edit.VerifyStatus === 'REJECTED' && !edit.OfficerRemark.trim()) {
    toast('err', 'กรุณาระบุหมายเหตุ', 'เมื่อเลือก "ไม่ผ่าน / ต้องแก้ไข" กรุณากรอกหมายเหตุแจ้งผู้ยื่นคำขอ')
    return
  }
  savingDocId.value = doc.Document_Id
  try {
    await inspectionApi.verifyDocument(app.value.Application_Id, doc.Document_Id, {
      VerifyStatus: edit.VerifyStatus,
      RejectionType_Id: edit.VerifyStatus === 'REJECTED' ? Number(edit.RejectionType_Id) : null,
      OfficerRemark: edit.OfficerRemark.trim()
    })
    toast('ok', 'บันทึกผลตรวจเอกสารแล้ว', `${doc.FileName} (${DOCUMENT_VERIFY_STATUSES[edit.VerifyStatus]?.label})`)
    await loadDetail()
  } catch (e) {
    saveFailed(e)
  } finally {
    savingDocId.value = null
  }
}

async function handleDecision (action) {
  if (!app.value) return
  if ((action === 'NEED_REVISION' || action === 'REJECTED') && !reviewForm.remark.trim()) {
    toast('err', 'กรุณาระบุเหตุผล/หมายเหตุ', 'การส่งกลับแก้ไขหรือไม่อนุมัติจำเป็นต้องระบุเหตุผลแจ้งผู้ยื่นคำขอ')
    return
  }
  submittingDecision.value = true
  try {
    const data = await inspectionApi.submitDecision(app.value.Application_Id, {
      action,
      isDocumentComplete: reviewForm.isDocumentComplete,
      isQualificationPassed: reviewForm.isQualificationPassed,
      additionalDocRequest: reviewForm.additionalDocRequest.trim(),
      remark: reviewForm.remark.trim() || `ดำเนินการเปลี่ยนสถานะเป็น ${APPLICATION_STATUSES[action]?.label || action}`
    })
    detail.value = data
    syncFormsFromDetail(data)
    toast('ok', 'บันทึกผลการพิจารณาสำเร็จ', `คำขอ ${app.value.ApplicationNo} ถูกอัปเดตเป็น "${APPLICATION_STATUSES[action]?.label || action}"`)
  } catch (e) {
    saveFailed(e)
  } finally {
    submittingDecision.value = false
  }
}
</script>

<template>
  <PageHeader
    :title="app ? `ตรวจสอบคำขอ ${app.ApplicationNo}` : 'ตรวจสอบและพิจารณาคำขอ'"
    :sub="app ? `${APPLICATION_TYPE_MAP[app.ApplicationType]?.label || app.ApplicationType} · ผู้ยื่น: ${app.Applicant?.FullName || '-'}` : 'กำลังโหลดข้อมูลคำขอ'"
    :crumbs="[
      { label: 'หน้าหลัก', to: { name: 'inspection.queue' } },
      { label: 'คิวคำขอรอตรวจสอบ', to: { name: 'inspection.queue' } },
      { label: app?.ApplicationNo || 'รายละเอียด' }
    ]"
  >
    <template #actions>
      <BaseButton variant="outline" icon="arrow-left" :to="{ name: 'inspection.queue' }">
        กลับไปคิวงาน
      </BaseButton>
      <BaseButton
        v-if="app && (app.CurrentStatus === 'SUBMITTED' || app.CurrentStatus === 'RESUBMITTED') && can('inspection.review')"
        icon="clipboard-check"
        :disabled="starting"
        @click="handleStartReview"
      >
        {{ starting ? 'กำลังรับเรื่อง…' : 'รับเรื่องเข้าสู่การตรวจสอบ' }}
      </BaseButton>
    </template>
  </PageHeader>

  <DemoDataNotice />

  <StateBlock v-if="loading" kind="loading" title="กำลังโหลดข้อมูลสำหรับตรวจสอบ…" message="กรุณารอสักครู่" />

  <StateBlock v-else-if="error" kind="error" title="ไม่พบข้อมูลคำขอ" :message="error">
    <BaseButton icon="arrow-left" :to="{ name: 'inspection.queue' }">กลับไปคิวงาน</BaseButton>
  </StateBlock>

  <div v-else-if="app" class="stack s16">
    <!-- แบนเนอร์สถานะปัจจุบัน -->
    <InfoBanner
      :tone="app.CurrentStatus === 'APPROVED' ? 'ok' : (app.CurrentStatus === 'REJECTED' || app.CurrentStatus === 'NEED_REVISION' ? 'err' : 'info')"
      :icon="APPLICATION_STATUSES[app.CurrentStatus]?.icon || 'clock'"
      :title="`สถานะปัจจุบัน: ${APPLICATION_STATUSES[app.CurrentStatus]?.label || app.CurrentStatus}`"
      :message="approvalDecision ? `คำตัดสินเมื่อ ${fmtDT(approvalDecision.DecidedAt)} · ${approvalDecision.DecisionReason}` : (inspectionRecord ? `ตรวจล่าสุดเมื่อ ${fmtDT(inspectionRecord.InspectedAt)} · ${inspectionRecord.OfficerComment}` : 'พร้อมให้เจ้าหน้าที่ตรวจสอบเอกสารและพิจารณาอนุมัติ')"
    />

    <!-- ส่วนที่ 1: มอบหมายงาน (TaskAssignment) -->
    <section class="card stack s12">
      <div class="card-head">
        <div>
          <h3>1. การมอบหมายงานตรวจสอบ (TaskAssignment)</h3>
          <p class="small muted">กำหนดเจ้าหน้าที่ผู้รับผิดชอบและระดับความเร่งด่วน</p>
        </div>
        <div class="actions" style="gap:6px">
          <span v-if="assignment" :class="['badge', PRIORITY_LEVELS[assignment.PriorityLevel]?.badge || 'b-neu']">
            ความด่วน: {{ PRIORITY_LEVELS[assignment.PriorityLevel]?.label || assignment.PriorityLevel }}
          </span>
          <span v-if="assignment" :class="['badge', ASSIGNMENT_STATUSES[assignment.AssignmentStatus]?.badge || 'b-neu']">
            {{ ASSIGNMENT_STATUSES[assignment.AssignmentStatus]?.label || assignment.AssignmentStatus }}
          </span>
          <span v-else class="badge b-neu">ยังไม่มอบหมาย</span>
        </div>
      </div>

      <div v-if="can('inspection.assign') && canInspect" class="toolbar">
        <FormField id="assign-officer" label="เลือกเจ้าหน้าที่ผู้ตรวจสอบ" style="flex:2 1 260px">
          <select id="assign-officer" v-model="assignForm.AssignedOfficer_Id" class="select">
            <option v-for="o in OFFICER_ROSTER" :key="o.User_Id" :value="o.User_Id">{{ o.FullName }}</option>
          </select>
        </FormField>

        <FormField id="assign-priority" label="ระดับความสำคัญ" style="flex:1 1 160px">
          <select id="assign-priority" v-model="assignForm.PriorityLevel" class="select">
            <option v-for="(p, key) in PRIORITY_LEVELS" :key="key" :value="key">{{ p.label }}</option>
          </select>
        </FormField>

        <BaseButton icon="user-check" :disabled="assigning" @click="handleAssign">
          {{ assigning ? 'กำลังบันทึก…' : (assignment ? 'เปลี่ยนผู้รับผิดชอบ' : 'มอบหมายงาน') }}
        </BaseButton>
      </div>

      <div v-else-if="assignment" class="small muted">
        ผู้รับผิดชอบ: <strong style="color:var(--t1)">{{ assignment.AssignedOfficerName || `เจ้าหน้าที่ #${assignment.AssignedOfficer_Id}` }}</strong>
        · มอบหมายเมื่อ {{ fmtDT(assignment.AssignedAt) }}
        <span v-if="assignment.AcceptedAt"> · รับเรื่องเมื่อ {{ fmtDT(assignment.AcceptedAt) }}</span>
      </div>
    </section>

    <!-- ส่วนที่ 2: ข้อมูลผู้ยื่นคำขอและรายละเอียดพันธุ์พืช -->
    <section class="grid2">
      <article class="card stack s10">
        <div class="card-head">
          <h3>ข้อมูลผู้ยื่นคำขอ</h3>
          <ApplicationStatusBadge :status="app.CurrentStatus" />
        </div>
        <dl class="kv">
          <dt>ชื่อ-นามสกุล</dt><dd>{{ app.Applicant?.FullName || '-' }}</dd>
          <dt>เลขประจำตัวประชาชน</dt><dd class="num">{{ app.Applicant?.Citizen_Id || '-' }}</dd>
          <dt>เบอร์โทรศัพท์</dt><dd class="num">{{ app.Applicant?.Phone || '-' }}</dd>
          <dt>ที่อยู่ติดต่อ</dt><dd>{{ app.Applicant?.Address || '-' }}</dd>
          <dt>วันที่ยื่นคำขอ</dt><dd class="num">{{ fmtDT(app.SubmittedAt || app.CreatedAt) }}</dd>
        </dl>
      </article>

      <article class="card stack s10">
        <div class="card-head">
          <h3>รายละเอียดพันธุ์พืช (PlantVarietyDetail)</h3>
          <span class="tag plant">{{ app.PlantVarietyDetail?.CropType || '-' }}</span>
        </div>
        <dl class="kv">
          <dt>ชื่อพันธุ์ (ไทย)</dt><dd>{{ app.PlantVarietyDetail?.VarietyNameTH || '-' }}</dd>
          <dt>ชื่อพันธุ์ (อังกฤษ)</dt><dd>{{ app.PlantVarietyDetail?.VarietyNameEN || '-' }}</dd>
          <dt>แหล่งที่มา/การปรับปรุงพันธุ์</dt><dd>{{ app.PlantVarietyDetail?.OriginHistory || '-' }}</dd>
          <dt>ลักษณะประจำพันธุ์</dt><dd>{{ app.PlantVarietyDetail?.MorphologyTrait || '-' }}</dd>
          <dt>ตำแหน่งแปลงปลูก</dt><dd>{{ app.PlantVarietyDetail?.PlantingLocation || '-' }}</dd>
        </dl>
      </article>
    </section>

    <!-- ส่วนที่ 3: ตรวจเอกสารประกอบรายไฟล์ (ApplicationDocument + DocumentRejectType) -->
    <section class="card stack s12">
      <div class="card-head">
        <div>
          <h3>2. ตรวจสอบเอกสารประกอบคำขอ (ApplicationDocument)</h3>
          <p class="small muted">ตรวจความถูกต้องของเอกสารแต่ละรายการ พร้อมระบุประเภทเหตุผลกรณีไม่ผ่าน (DocumentRejectType)</p>
        </div>
        <span class="badge b-neu">{{ (app.Documents || []).length }} ไฟล์</span>
      </div>

      <StateBlock v-if="!app.Documents?.length" title="ไม่มีไฟล์เอกสารแนบ" message="ผู้ยื่นคำขอยังไม่ได้แนบเอกสารประกอบ" />

      <div v-else class="stack s12">
        <div
          v-for="doc in app.Documents"
          :key="doc.Document_Id"
          class="card tight stack s10"
          style="background:var(--bg-soft)"
        >
          <div class="card-head" style="gap:10px;flex-wrap:wrap">
            <div class="stack" style="gap:4px">
              <div class="actions" style="gap:8px">
                <AppIcon name="file-text" :size="18" />
                <span class="strong">{{ doc.FileName }}</span>
                <span class="tag">{{ doc.FileType }}</span>
                <span :class="['badge', DOCUMENT_VERIFY_STATUSES[doc.VerifyStatus]?.cls === 'pass' ? 'b-ok' : (DOCUMENT_VERIFY_STATUSES[doc.VerifyStatus]?.cls === 'fail' ? 'b-err' : 'b-warn')]">
                  {{ DOCUMENT_VERIFY_STATUSES[doc.VerifyStatus]?.label || doc.VerifyStatus }}
                </span>
              </div>
              <span class="small muted">อัปโหลดเมื่อ {{ fmtDT(doc.UploadedAt) }}</span>
            </div>

            <a
              v-if="doc.FileUrl && !doc.FileUrl.startsWith('#')"
              :href="inspectionApi.resolveFileUrl(doc.FileUrl)"
              target="_blank"
              rel="noopener"
              class="btn outline sm"
            >
              เปิดดูไฟล์
            </a>
            <BaseButton
              v-else-if="doc.FileUrl"
              size="sm"
              variant="outline"
              icon="external-link"
              @click="openFile(doc)"
            >
              เปิดดูไฟล์
            </BaseButton>
          </div>

          <div v-if="can('inspection.review') && canInspect && docEdits[doc.Document_Id]" class="toolbar" style="align-items:flex-end">
            <FormField :id="`doc-status-${doc.Document_Id}`" label="ผลการตรวจเอกสาร" style="flex:1 1 180px">
              <select :id="`doc-status-${doc.Document_Id}`" v-model="docEdits[doc.Document_Id].VerifyStatus" class="select">
                <option value="PENDING">รอตรวจสอบ</option>
                <option value="VERIFIED">ตรวจสอบแล้ว (VERIFIED)</option>
                <option value="PASSED">ผ่านการตรวจสอบ</option>
                <option value="REJECTED">ไม่ผ่าน / ต้องแก้ไข</option>
              </select>
            </FormField>

            <FormField
              v-if="docEdits[doc.Document_Id].VerifyStatus === 'REJECTED'"
              :id="`doc-reject-${doc.Document_Id}`"
              label="ประเภทเหตุผลที่ไม่ผ่าน (DocumentRejectType)"
              style="flex:2 1 240px"
            >
              <select :id="`doc-reject-${doc.Document_Id}`" v-model="docEdits[doc.Document_Id].RejectionType_Id" class="select">
                <option v-for="rt in DOCUMENT_REJECT_TYPES" :key="rt.RejectionType_Id" :value="rt.RejectionType_Id">
                  [{{ rt.ReasonCategory }}] {{ rt.ReasonTitleTH }}
                </option>
              </select>
            </FormField>

            <FormField :id="`doc-remark-${doc.Document_Id}`" label="หมายเหตุเจ้าหน้าที่ (OfficerRemark)" style="flex:2 1 240px">
              <input
                :id="`doc-remark-${doc.Document_Id}`"
                v-model="docEdits[doc.Document_Id].OfficerRemark"
                class="input"
                type="text"
                placeholder="ระบุรายละเอียดหรือจุดที่ต้องแก้ไข"
              >
            </FormField>

            <BaseButton
              size="sm"
              variant="outline"
              icon="check"
              :disabled="savingDocId === doc.Document_Id"
              @click="handleSaveDocument(doc)"
            >
              {{ savingDocId === doc.Document_Id ? 'กำลังบันทึก…' : 'บันทึกผลไฟล์' }}
            </BaseButton>
          </div>

          <div v-else-if="doc.OfficerRemark" class="small" style="color:var(--err)">
            หมายเหตุเจ้าหน้าที่: {{ doc.OfficerRemark }}
          </div>
        </div>
      </div>
    </section>

    <!-- ส่วนที่ 4: สรุปผลการตรวจสอบและคำตัดสิน (InspectionRecord & ApprovalDecision) -->
    <section v-if="can('inspection.review') || can('inspection.approve')" class="card stack s12">
      <div class="card-head">
        <div>
          <h3>3. สรุปผลการตรวจสอบและพิจารณาคำตัดสิน</h3>
          <p class="small muted">บันทึกผลตรวจคุณสมบัติและตัดสินใจอนุมัติ ส่งกลับแก้ไข หรือไม่อนุมัติคำขอ</p>
        </div>
      </div>

      <div v-if="canInspect" class="stack s12">
        <div class="actions" style="gap:20px;flex-wrap:wrap">
          <label class="actions" style="gap:8px;cursor:pointer">
            <input v-model="reviewForm.isDocumentComplete" type="checkbox">
            <span>เอกสารประกอบครบถ้วนและถูกต้อง (IsDocumentComplete)</span>
          </label>
          <label class="actions" style="gap:8px;cursor:pointer">
            <input v-model="reviewForm.isQualificationPassed" type="checkbox">
            <span>คุณสมบัติพันธุ์พืชผ่านเกณฑ์มาตรฐาน (IsQualificationPassed)</span>
          </label>
        </div>

        <FormField id="insp-additional-doc" label="รายการเอกสารเพิ่มเติมที่ขอให้แนบ (กรณีส่งแก้ไข)">
          <input
            id="insp-additional-doc"
            v-model="reviewForm.additionalDocRequest"
            class="input"
            type="text"
            placeholder="เช่น ขอภาพถ่ายดอกและเมล็ดเพิ่มเติม หรือหนังสือรับรองแปลงปลูก"
          >
        </FormField>

        <FormField id="insp-remark" label="ความเห็นเจ้าหน้าที่ / เหตุผลการพิจารณา (OfficerComment / DecisionReason)">
          <textarea
            id="insp-remark"
            v-model="reviewForm.remark"
            class="textarea"
            rows="3"
            placeholder="ระบุความเห็นประกอบการพิจารณา หรือเหตุผลที่ส่งกลับแก้ไข / ไม่อนุมัติ"
          />
        </FormField>

        <div class="actions" style="justify-content:flex-end;gap:10px;flex-wrap:wrap">
          <BaseButton
            v-if="can('inspection.review')"
            variant="outline"
            icon="alert-circle"
            :disabled="submittingDecision"
            @click="handleDecision('NEED_REVISION')"
          >
            ส่งกลับให้ผู้ยื่นแก้ไข (NEED_REVISION)
          </BaseButton>
          <BaseButton
            v-if="can('inspection.review') && app.CurrentStatus !== 'PENDING_APPROVAL'"
            variant="outline"
            icon="clock"
            :disabled="submittingDecision"
            @click="handleDecision('PENDING_APPROVAL')"
          >
            ส่งต่อรออนุมัติ (PENDING_APPROVAL)
          </BaseButton>
          <BaseButton
            v-if="can('inspection.approve')"
            variant="danger"
            icon="x-circle"
            :disabled="submittingDecision"
            @click="handleDecision('REJECTED')"
          >
            ไม่อนุมัติคำขอ (REJECTED)
          </BaseButton>
          <BaseButton
            v-if="can('inspection.approve')"
            icon="check-circle"
            :disabled="submittingDecision"
            @click="handleDecision('APPROVED')"
          >
            อนุมัติคำขอ (APPROVED)
          </BaseButton>
        </div>
      </div>

      <div v-else class="small muted">
        คำขอนี้อยู่ในสถานะ <strong>{{ APPLICATION_STATUSES[app.CurrentStatus]?.label || app.CurrentStatus }}</strong> จึงปิดการแก้ไขผลการพิจารณาแล้ว
      </div>
    </section>

    <!-- ส่วนที่ 5: ประวัติสถานะคำขอ (StatusLogs) -->
    <section class="card stack s12">
      <div class="card-head">
        <h3>ประวัติการเปลี่ยนแปลงสถานะ (ApplicationStatusLog)</h3>
        <span class="badge b-neu">{{ sortedLogs.length }} รายการ</span>
      </div>
      <div v-if="sortedLogs.length" class="stack s8">
        <div v-for="log in sortedLogs" :key="log.Log_Id" class="card tight" style="background:var(--bg-soft)">
          <div class="actions" style="justify-content:space-between;flex-wrap:wrap">
            <div class="actions" style="gap:8px">
              <ApplicationStatusBadge v-if="log.FromStatus && log.FromStatus !== '-'" :status="log.FromStatus" />
              <span v-if="log.FromStatus && log.FromStatus !== '-'" class="muted">→</span>
              <ApplicationStatusBadge :status="log.ToStatus" />
            </div>
            <span class="small muted num">{{ fmtDT(log.Timestamp) }}</span>
          </div>
          <p v-if="log.Remark" class="small" style="margin-top:6px">{{ log.Remark }}</p>
        </div>
      </div>
      <p v-else class="small muted">ยังไม่มีประวัติการเปลี่ยนสถานะ</p>
    </section>
  </div>
</template>
