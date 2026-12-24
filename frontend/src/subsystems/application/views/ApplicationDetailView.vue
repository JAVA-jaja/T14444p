<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import { useSession } from '@/shared/auth/session'
import { toast } from '@/shared/composables/useFeedback'
import { fmtDT } from '@/shared/utils/format'
import ApplicationStatusBadge from '../components/ApplicationStatusBadge.vue'
import CancelApplicationModal from '../components/CancelApplicationModal.vue'
import {
  APPLICATION_STATUS_META,
  CANCELLABLE_STATUSES,
  DOCUMENT_VERIFY_META,
  EDITABLE_STATUSES
} from '../constants/applicationMeta'
import { cancelApplication, getApplication, resolveApplicationFileUrl } from '../services/applicationApi'

const route = useRoute()
const { can } = useSession()

const appId = computed(() => Number(route.params.id))
const loading = ref(true)
const error = ref('')
const app = ref(null)

const cancelOpen = ref(false)
const cancelling = ref(false)

async function load () {
  loading.value = true
  error.value = ''
  try {
    app.value = await getApplication(appId.value)
  } catch (e) {
    error.value = e?.message || 'ไม่สามารถโหลดรายละเอียดคำขอได้'
  } finally {
    loading.value = false
  }
}

onMounted(load)

const canEdit = computed(() =>
  Boolean(app.value && can('application.edit') && EDITABLE_STATUSES.includes(app.value.CurrentStatus))
)
const canCancel = computed(() =>
  Boolean(app.value && can('application.edit') && CANCELLABLE_STATUSES.includes(app.value.CurrentStatus))
)

const latestRevisionRemark = computed(() => {
  if (app.value?.CurrentStatus !== 'NEED_REVISION') return ''
  const logs = app.value?.StatusLogs || []
  const rev = [...logs].reverse().find(l => l.ToStatus === 'NEED_REVISION')
  return rev?.Remark || 'กรุณาแก้ไขข้อมูลหรือแนบเอกสารเพิ่มเติมตามหมายเหตุ'
})

const sortedLogs = computed(() =>
  [...(app.value?.StatusLogs || [])].sort((a, b) => new Date(b.Timestamp) - new Date(a.Timestamp))
)

function statusLabel (code) {
  return APPLICATION_STATUS_META[code]?.label || code || '–'
}

function openFile (doc) {
  if (!doc.FileUrl || doc.FileUrl.startsWith('#mock-file')) {
    toast('info', 'ไฟล์ตัวอย่าง (โหมดสาธิต)', `ไฟล์ "${doc.FileName}" เป็นข้อมูลสาธิตในเบราว์เซอร์`)
    return
  }
  window.open(resolveApplicationFileUrl(doc.FileUrl), '_blank', 'noopener,noreferrer')
}

async function handleCancelConfirm (reason) {
  cancelling.value = true
  try {
    app.value = await cancelApplication(appId.value, reason)
    cancelOpen.value = false
    toast('ok', 'ยกเลิกคำขอเรียบร้อยแล้ว', `คำขอ ${app.value.ApplicationNo} ถูกยกเลิกแล้ว`)
  } catch (e) {
    toast('err', 'ยกเลิกคำขอไม่สำเร็จ', e?.message || 'กรุณาลองใหม่อีกครั้ง')
  } finally {
    cancelling.value = false
  }
}
</script>

<template>
  <PageHeader
    :title="app ? `คำขอ ${app.ApplicationNo}` : 'รายละเอียดคำขอ'"
    :sub="app ? `${app.ApplicationType} · ${app.PlantVarietyDetail?.VarietyNameTH || ''}` : ''"
    :crumbs="[
      { label: 'หน้าหลัก', to: '/' },
      { label: 'รายการคำขอ', to: { name: 'application.list' } },
      { label: app?.ApplicationNo || 'รายละเอียดคำขอ' }
    ]"
  >
    <template #actions>
      <BaseButton variant="outline" icon="arrow-left" :to="{ name: 'application.list' }">รายการคำขอ</BaseButton>
      <BaseButton
        v-if="canEdit"
        icon="pencil"
        :to="{ name: 'application.edit', params: { id: appId } }"
      >
        แก้ไขคำขอ
      </BaseButton>
      <BaseButton
        v-if="canCancel"
        variant="danger"
        icon="x-circle"
        @click="cancelOpen = true"
      >
        ยกเลิกคำขอ
      </BaseButton>
    </template>
  </PageHeader>

  <DemoDataNotice />

  <StateBlock v-if="loading" kind="loading" title="กำลังโหลดรายละเอียดคำขอ" />

  <StateBlock v-else-if="error" kind="error" title="ไม่พบข้อมูลคำขอ" :message="error">
    <BaseButton variant="outline" icon="arrow-left" :to="{ name: 'application.list' }">กลับหน้ารายการ</BaseButton>
  </StateBlock>

  <template v-else-if="app">
    <InfoBanner
      v-if="app.CurrentStatus === 'NEED_REVISION'"
      tone="err"
      icon="alert-circle"
      title="คำขอถูกส่งกลับเพื่อให้แก้ไข (NEED_REVISION)"
      :message="latestRevisionRemark"
    >
      <div v-if="canEdit" style="margin-top:6px">
        <BaseButton size="sm" icon="pencil" :to="{ name: 'application.edit', params: { id: appId } }">
          ไปหน้าแก้ไขคำขอ
        </BaseButton>
      </div>
    </InfoBanner>

    <InfoBanner
      v-else-if="app.CurrentStatus === 'CANCELLED'"
      tone="neu"
      icon="minus-circle"
      title="คำขอนี้ถูกยกเลิกแล้ว"
      :message="app.CancelReason ? `เหตุผล: ${app.CancelReason}` : 'ยกเลิกโดยผู้ยื่นคำขอ'"
    />

    <InfoBanner
      v-else-if="app.CurrentStatus === 'APPROVED'"
      tone="ok"
      icon="check-circle"
      title="คำขอได้รับการอนุมัติแล้ว"
      :message="`อนุมัติเมื่อ ${fmtDT(app.ApprovedAt)}`"
    />

    <!-- ข้อมูลคำขอ & ข้อมูลพันธุ์พืช -->
    <div class="grid2">
      <section class="card">
        <div class="row" style="justify-content:space-between">
          <h2>ข้อมูลคำขอและผู้ยื่น</h2>
          <ApplicationStatusBadge :status="app.CurrentStatus" />
        </div>
        <dl class="sum">
          <dt>เลขที่คำขอ</dt><dd class="num strong">{{ app.ApplicationNo }}</dd>
          <dt>ประเภทคำขอ</dt><dd>{{ app.ApplicationType }}</dd>
          <dt>วันที่สร้าง</dt><dd>{{ fmtDT(app.CreatedAt) }}</dd>
          <dt>วันที่ยื่นคำขอ</dt><dd>{{ fmtDT(app.SubmittedAt) }}</dd>
          <dt>อัปเดตล่าสุด</dt><dd>{{ fmtDT(app.UpdatedAt) }}</dd>
          <dt>ผู้ยื่นคำขอ</dt><dd>{{ app.Applicant?.FullName || '–' }}</dd>
          <dt>เลขบัตรประชาชน</dt><dd class="num">{{ app.Applicant?.Citizen_Id || '–' }}</dd>
          <dt>เบอร์โทรศัพท์</dt><dd>{{ app.Applicant?.Phone || '–' }}</dd>
          <dt>ที่อยู่</dt><dd>{{ app.Applicant?.Address || '–' }}</dd>
        </dl>
      </section>

      <section class="card">
        <h2>ข้อมูลพันธุ์พืช (Plant Variety Detail)</h2>
        <dl class="sum">
          <dt>ชนิดพืช</dt><dd>{{ app.PlantVarietyDetail?.CropType || '–' }}</dd>
          <dt>ชื่อพันธุ์ (ไทย)</dt><dd class="strong">{{ app.PlantVarietyDetail?.VarietyNameTH || '–' }}</dd>
          <dt>ชื่อพันธุ์ (อังกฤษ)</dt><dd>{{ app.PlantVarietyDetail?.VarietyNameEN || '–' }}</dd>
          <dt>สถานที่ปลูก</dt><dd>{{ app.PlantVarietyDetail?.PlantingLocation || '–' }}</dd>
          <dt>ประวัติ / ที่มา</dt><dd>{{ app.PlantVarietyDetail?.OriginHistory || '–' }}</dd>
          <dt>ลักษณะประจำพันธุ์</dt><dd>{{ app.PlantVarietyDetail?.MorphologyTrait || '–' }}</dd>
        </dl>
      </section>
    </div>

    <!-- เอกสารแนบ -->
    <section class="card">
      <div class="row" style="justify-content:space-between">
        <h2>เอกสารประกอบคำขอ ({{ app.Documents?.length || 0 }} รายการ)</h2>
      </div>

      <div v-if="app.Documents?.length" class="tbl-wrap">
        <table class="tbl">
          <thead>
            <tr>
              <th>ประเภทเอกสาร</th>
              <th>ชื่อไฟล์</th>
              <th>สถานะตรวจสอบ</th>
              <th>หมายเหตุเจ้าหน้าที่</th>
              <th>อัปโหลดเมื่อ</th>
              <th style="text-align:right">ไฟล์</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="doc in app.Documents" :key="doc.Document_Id || doc.FileName">
              <td>{{ doc.FileType }}</td>
              <td class="strong">{{ doc.FileName }}</td>
              <td>
                <span :class="['vs', (DOCUMENT_VERIFY_META[doc.VerifyStatus] || DOCUMENT_VERIFY_META.NONE).vsClass]">
                  <AppIcon :name="(DOCUMENT_VERIFY_META[doc.VerifyStatus] || DOCUMENT_VERIFY_META.NONE).icon" :size="14" />
                  {{ (DOCUMENT_VERIFY_META[doc.VerifyStatus] || DOCUMENT_VERIFY_META.NONE).label }}
                </span>
              </td>
              <td class="cap" :style="{ color: doc.VerifyStatus === 'REJECTED' ? 'var(--err)' : 'var(--text-2)' }">
                {{ doc.OfficerRemark || '–' }}
              </td>
              <td class="cap t2">{{ fmtDT(doc.UploadedAt) }}</td>
              <td style="text-align:right">
                <BaseButton variant="outline" size="sm" icon="external-link" @click="openFile(doc)">
                  เปิดดู
                </BaseButton>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <StateBlock v-else kind="empty" title="ยังไม่มีเอกสารแนบ" message="คำขอนี้ยังไม่ได้อัปโหลดเอกสารประกอบ" />
    </section>

    <!-- ประวัติสถานะ -->
    <section class="card">
      <h2>ประวัติการดำเนินการ (Status Logs)</h2>
      <div v-if="sortedLogs.length" class="tbl-wrap">
        <table class="tbl">
          <thead>
            <tr>
              <th>วัน-เวลา</th>
              <th>สถานะเดิม</th>
              <th>สถานะใหม่</th>
              <th>หมายเหตุ</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="log in sortedLogs" :key="log.Log_Id">
              <td class="cap t2 num">{{ fmtDT(log.Timestamp) }}</td>
              <td>{{ log.FromStatus ? statusLabel(log.FromStatus) : '–' }}</td>
              <td><ApplicationStatusBadge :status="log.ToStatus" /></td>
              <td>{{ log.Remark || '–' }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <StateBlock v-else kind="empty" title="ไม่มีประวัติสถานะ" />
    </section>

    <CancelApplicationModal
      :open="cancelOpen"
      :application="app"
      :submitting="cancelling"
      @close="cancelOpen = false"
      @confirm="handleCancelConfirm"
    />
  </template>
</template>
