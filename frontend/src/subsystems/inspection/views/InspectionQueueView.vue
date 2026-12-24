<script setup>
/* หน้าคิวคำขอรอตรวจสอบและประวัติการพิจารณา (InspectionQueueView)
   สำหรับระบบที่ 4: ระบบตรวจสอบและอนุมัติคำขอ */
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import PageHeader from '@/shared/ui/PageHeader.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import FormField from '@/shared/ui/FormField.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import PaginationBar from '@/shared/ui/PaginationBar.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import ApplicationStatusBadge from '@/subsystems/application/components/ApplicationStatusBadge.vue'
import { useSession } from '@/shared/auth/session'
import { USE_MOCK } from '@/shared/services/http'
import { toast } from '@/shared/composables/useFeedback'
import { fmtDT } from '@/shared/utils/format'
import { inspectionApi } from '../services/inspectionApi'
import {
  APPLICATION_TYPES,
  APPLICATION_TYPE_MAP,
  APPLICATION_STATUSES,
  PRIORITY_LEVELS,
  ASSIGNMENT_STATUSES,
  isInspectableStatus
} from '../constants/inspectionMeta'

const props = defineProps({
  mode: { type: String, default: 'queue' } // 'queue' | 'history'
})

const router = useRouter()
const { state: session } = useSession()

const loading = ref(true)
const error = ref('')
const items = ref([])

const queueStatusOptions = Object.entries(APPLICATION_STATUSES).filter(
  ([key]) => key !== 'DRAFT' && key !== 'CANCELLED'
)

const q = ref('')
const filterType = ref('')
const filterStatus = ref('')
const filterPriority = ref('')
const activeTab = ref(props.mode === 'history' ? 'DONE' : 'WAITING') // ALL | WAITING | REVIEWING | DONE
const page = ref(1)
const perPage = 8

watch(() => props.mode, val => {
  activeTab.value = val === 'history' ? 'DONE' : 'WAITING'
  filterStatus.value = ''
  page.value = 1
})

async function loadQueue () {
  loading.value = true
  error.value = ''
  try {
    items.value = await inspectionApi.listQueue()
  } catch (e) {
    error.value = e?.message || 'ไม่สามารถโหลดคิวคำขอตรวจสอบได้'
  } finally {
    loading.value = false
  }
}

onMounted(loadQueue)
watch(() => session.simulate.searchError, loadQueue)

const stats = computed(() => {
  const all = items.value
  return {
    total: all.length,
    waiting: all.filter(a => a.CurrentStatus === 'SUBMITTED' || a.CurrentStatus === 'RESUBMITTED').length,
    reviewing: all.filter(a => a.CurrentStatus === 'UNDER_REVIEW' || a.CurrentStatus === 'PENDING_APPROVAL').length,
    done: all.filter(a => ['APPROVED', 'REJECTED', 'NEED_REVISION'].includes(a.CurrentStatus)).length
  }
})

const filtered = computed(() => {
  const query = q.value.trim().toLowerCase()
  return items.value.filter(a => {
    if (activeTab.value === 'WAITING' && !['SUBMITTED', 'RESUBMITTED'].includes(a.CurrentStatus)) return false
    if (activeTab.value === 'REVIEWING' && !['UNDER_REVIEW', 'PENDING_APPROVAL'].includes(a.CurrentStatus)) return false
    if (activeTab.value === 'DONE' && !['APPROVED', 'REJECTED', 'NEED_REVISION'].includes(a.CurrentStatus)) return false
    if (filterType.value && a.ApplicationType !== filterType.value) return false
    if (filterStatus.value && a.CurrentStatus !== filterStatus.value) return false
    if (filterPriority.value && (a.TaskAssignment?.PriorityLevel || 'UNASSIGNED') !== filterPriority.value) return false
    if (query) {
      const hay = [
        a.ApplicationNo,
        a.PlantVarietyDetail?.VarietyNameTH,
        a.PlantVarietyDetail?.VarietyNameEN,
        a.PlantVarietyDetail?.CropType,
        a.Applicant?.FullName,
        a.TaskAssignment?.AssignedOfficerName
      ].join(' ').toLowerCase()
      if (!hay.includes(query)) return false
    }
    return true
  })
})

watch([q, filterType, filterStatus, filterPriority, activeTab], () => { page.value = 1 })

const paged = computed(() => {
  const start = (page.value - 1) * perPage
  return filtered.value.slice(start, start + perPage)
})

const hasFilters = computed(() =>
  !!(q.value.trim() || filterType.value || filterStatus.value || filterPriority.value || activeTab.value !== 'ALL')
)

function clearFilters () {
  q.value = ''
  filterType.value = ''
  filterStatus.value = ''
  filterPriority.value = ''
  activeTab.value = 'ALL'
}

const typeLabel = type => APPLICATION_TYPE_MAP[type]?.shortLabel || type

function handleResetMock () {
  inspectionApi.resetMock()
  toast('info', 'รีเซ็ตข้อมูลการตรวจสอบแล้ว', 'คืนค่าข้อมูลตัวอย่างเริ่มต้นของระบบที่ 4 เรียบร้อย')
  loadQueue()
}
</script>

<template>
  <PageHeader
    :title="mode === 'history' ? 'ประวัติการตรวจสอบและพิจารณาคำขอ' : 'คิวคำขอรอตรวจสอบและอนุมัติ'"
    sub="รับเรื่องตรวจสอบ มอบหมายเจ้าหน้าที่ ตรวจเอกสารรายไฟล์ ส่งกลับแก้ไข หรืออนุมัติคำขอ"
    :crumbs="[
      { label: 'หน้าหลัก', to: { name: 'inspection.queue' } },
      { label: mode === 'history' ? 'ประวัติการพิจารณา' : 'คิวคำขอรอตรวจสอบ' }
    ]"
  >
    <template #actions>
      <BaseButton v-if="USE_MOCK" variant="outline" icon="refresh" size="sm" @click="handleResetMock">
        รีเซ็ตข้อมูลสาธิต
      </BaseButton>
      <BaseButton variant="outline" icon="refresh" size="sm" @click="loadQueue">
        รีเฟรชคิวงาน
      </BaseButton>
    </template>
  </PageHeader>

  <DemoDataNotice />

  <InfoBanner
    v-if="!loading && !error && stats.waiting > 0 && mode === 'queue'"
    tone="warn"
    icon="clock"
    :title="`มีคำขอใหม่ที่รอเจ้าหน้าที่รับเรื่องตรวจสอบ ${stats.waiting} รายการ`"
    message="กดเปิดคำขอเพื่อตรวจเอกสารประกอบ พิจารณาคุณสมบัติ หรือมอบหมายงานให้เจ้าหน้าที่ผู้รับผิดชอบ"
  />

  <!-- การ์ดสรุปคิวงาน -->
  <div class="grid3" style="grid-template-columns:repeat(auto-fit,minmax(200px,1fr))">
    <button type="button" class="card tight statcard list-btn" :aria-pressed="activeTab === 'ALL'" @click="activeTab = 'ALL'">
      <span class="n">{{ stats.total }}</span>
      <span class="stack" style="gap:2px">
        <span class="strong">คำขอในระบบทั้งหมด</span>
        <span class="small muted">ไม่รวมฉบับร่างและยกเลิก</span>
      </span>
    </button>
    <button type="button" class="card tight statcard list-btn" :aria-pressed="activeTab === 'WAITING'" @click="activeTab = 'WAITING'">
      <span class="n" style="color:var(--warn)">{{ stats.waiting }}</span>
      <span class="stack" style="gap:2px">
        <span class="strong">รอรับเรื่องตรวจสอบ</span>
        <span class="small muted">ยื่นใหม่ / ส่งแก้ไขกลับมาแล้ว</span>
      </span>
    </button>
    <button type="button" class="card tight statcard list-btn" :aria-pressed="activeTab === 'REVIEWING'" @click="activeTab = 'REVIEWING'">
      <span class="n" style="color:var(--olive)">{{ stats.reviewing }}</span>
      <span class="stack" style="gap:2px">
        <span class="strong">กำลังตรวจ / รออนุมัติ</span>
        <span class="small muted">อยู่ระหว่างการพิจารณา</span>
      </span>
    </button>
    <button type="button" class="card tight statcard list-btn" :aria-pressed="activeTab === 'DONE'" @click="activeTab = 'DONE'">
      <span class="n" style="color:var(--ok)">{{ stats.done }}</span>
      <span class="stack" style="gap:2px">
        <span class="strong">ดำเนินการแล้ว</span>
        <span class="small muted">ส่งแก้ไข / อนุมัติ / ไม่อนุมัติ</span>
      </span>
    </button>
  </div>

  <!-- แถบค้นหาและตัวกรอง -->
  <section class="stack s12" aria-label="ค้นหาและกรองคิวงานตรวจสอบ">
    <div class="toolbar">
      <FormField id="insp-search" label="ค้นหาคำขอ" style="flex:2 1 240px">
        <div class="inwrap">
          <AppIcon name="search" :size="18" />
          <input
            id="insp-search"
            v-model="q"
            class="input"
            type="search"
            placeholder="เลขที่คำขอ, ชื่อพันธุ์พืช, ชื่อผู้ยื่น, เจ้าหน้าที่ผู้ตรวจ"
          >
        </div>
      </FormField>

      <FormField id="insp-type" label="ประเภทคำขอ" style="flex:1 1 180px">
        <select id="insp-type" v-model="filterType" class="select">
          <option value="">ทุกประเภทคำขอ</option>
          <option v-for="t in APPLICATION_TYPES" :key="t.value" :value="t.value">{{ t.shortLabel }}</option>
        </select>
      </FormField>

      <FormField id="insp-status" label="สถานะคำขอ" style="flex:1 1 170px">
        <select id="insp-status" v-model="filterStatus" class="select">
          <option value="">ทุกสถานะ</option>
          <option
            v-for="[key, s] in queueStatusOptions"
            :key="key"
            :value="key"
          >
            {{ s.label }}
          </option>
        </select>
      </FormField>

      <FormField id="insp-priority" label="ความเร่งด่วน" style="flex:1 1 150px">
        <select id="insp-priority" v-model="filterPriority" class="select">
          <option value="">ทุกระดับ</option>
          <option v-for="(p, key) in PRIORITY_LEVELS" :key="key" :value="key">{{ p.label }}</option>
        </select>
      </FormField>

      <BaseButton v-if="hasFilters" variant="ghost" icon="x" @click="clearFilters">
        ล้างตัวกรอง
      </BaseButton>
    </div>
  </section>

  <!-- ตารางคิวงาน -->
  <StateBlock v-if="loading" kind="loading" title="กำลังโหลดคิวคำขอตรวจสอบ…" message="กรุณารอสักครู่" />

  <StateBlock
    v-else-if="error"
    kind="error"
    title="โหลดคิวงานตรวจสอบไม่สำเร็จ"
    :message="error"
  >
    <BaseButton icon="refresh" @click="loadQueue">ลองใหม่</BaseButton>
  </StateBlock>

  <StateBlock
    v-else-if="filtered.length === 0"
    title="ไม่พบคำขอที่ตรงกับเงื่อนไข"
    :message="hasFilters ? 'ลองล้างตัวกรองหรือเปลี่ยนแท็บสถานะใหม่อีกครั้ง' : 'ยังไม่มีคำขอที่ส่งเข้ามาในคิวตรวจสอบ'"
  >
    <BaseButton v-if="hasFilters" variant="outline" icon="x" @click="clearFilters">ล้างตัวกรอง</BaseButton>
  </StateBlock>

  <section v-else class="stack s12" aria-label="ตารางคิวคำขอตรวจสอบ">
    <div class="tbl-wrap cards">
      <table class="tbl cards">
        <thead>
          <tr>
            <th>เลขที่คำขอ / พันธุ์พืช</th>
            <th>ผู้ยื่นคำขอ</th>
            <th>การมอบหมาย / ความด่วน</th>
            <th>สถานะคำขอ</th>
            <th>อัปเดตล่าสุด</th>
            <th><span class="sr">การดำเนินการ</span></th>
          </tr>
        </thead>
        <tbody>
          <tr
            v-for="app in paged"
            :key="app.Application_Id"
            class="clickable"
            @click="router.push({ name: 'inspection.detail', params: { id: app.Application_Id } })"
          >
            <td class="name" data-label="เลขที่คำขอ / พันธุ์พืช">
              <div class="stack" style="gap:4px">
                <span class="num">{{ app.ApplicationNo }}</span>
                <span class="cap t2" style="font-weight:400">
                  <span class="tag plant">{{ app.PlantVarietyDetail?.CropType || '-' }}</span>
                  {{ app.PlantVarietyDetail?.VarietyNameTH || '(ยังไม่ระบุชื่อพันธุ์)' }}
                </span>
                <span class="small muted">{{ typeLabel(app.ApplicationType) }}</span>
              </div>
            </td>
            <td data-label="ผู้ยื่นคำขอ">{{ app.Applicant?.FullName || '-' }}</td>
            <td data-label="การมอบหมาย / ความด่วน">
              <div v-if="app.TaskAssignment" class="stack" style="gap:4px">
                <span class="small strong">{{ app.TaskAssignment.AssignedOfficerName || `เจ้าหน้าที่ #${app.TaskAssignment.AssignedOfficer_Id}` }}</span>
                <div class="actions" style="gap:6px">
                  <span :class="['badge', PRIORITY_LEVELS[app.TaskAssignment.PriorityLevel]?.badge || 'b-neu']">
                    {{ PRIORITY_LEVELS[app.TaskAssignment.PriorityLevel]?.label || app.TaskAssignment.PriorityLevel }}
                  </span>
                  <span :class="['badge', ASSIGNMENT_STATUSES[app.TaskAssignment.AssignmentStatus]?.badge || 'b-neu']">
                    {{ ASSIGNMENT_STATUSES[app.TaskAssignment.AssignmentStatus]?.label || app.TaskAssignment.AssignmentStatus }}
                  </span>
                </div>
              </div>
              <span v-else class="badge b-neu">ยังไม่มอบหมาย</span>
            </td>
            <td data-label="สถานะคำขอ">
              <ApplicationStatusBadge :status="app.CurrentStatus" />
            </td>
            <td data-label="อัปเดตล่าสุด" class="num">{{ fmtDT(app.UpdatedAt) }}</td>
            <td data-label="การดำเนินการ" @click.stop>
              <div class="actions" style="justify-content:flex-end">
                <BaseButton
                  :variant="isInspectableStatus(app.CurrentStatus) ? 'primary' : 'outline'"
                  size="sm"
                  :icon="isInspectableStatus(app.CurrentStatus) ? 'clipboard-check' : 'eye'"
                  :to="{ name: 'inspection.detail', params: { id: app.Application_Id } }"
                >
                  {{ isInspectableStatus(app.CurrentStatus) ? 'ตรวจสอบ / พิจารณา' : 'ดูผลพิจารณา' }}
                </BaseButton>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <PaginationBar v-model:page="page" :total="filtered.length" :per-page="perPage" />
  </section>
</template>
