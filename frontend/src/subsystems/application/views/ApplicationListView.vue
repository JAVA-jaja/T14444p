<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import FormField from '@/shared/ui/FormField.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import PaginationBar from '@/shared/ui/PaginationBar.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import { useSession } from '@/shared/auth/session'
import { fmtDT } from '@/shared/utils/format'
import ApplicationStatusBadge from '../components/ApplicationStatusBadge.vue'
import {
  APPLICATION_STATUS_META,
  APPLICATION_TYPES,
  EDITABLE_STATUSES
} from '../constants/applicationMeta'
import { listApplications } from '../services/applicationApi'

const { can } = useSession()

const loading = ref(true)
const error = ref('')
const items = ref([])

const q = ref('')
const filterType = ref('')
const filterStatus = ref('')
const page = ref(1)
const perPage = 8

const statusOptions = Object.entries(APPLICATION_STATUS_META).map(([value, meta]) => ({
  value,
  label: meta.label
}))

async function load () {
  loading.value = true
  error.value = ''
  try {
    items.value = await listApplications({
      q: q.value,
      type: filterType.value,
      status: filterStatus.value
    })
    page.value = 1
  } catch (e) {
    error.value = e?.message || 'ไม่สามารถโหลดรายการคำขอได้'
  } finally {
    loading.value = false
  }
}

let searchTimer = null
watch(q, () => {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(load, 220)
})
watch([filterType, filterStatus], load)
onMounted(load)

const pagedItems = computed(() => {
  const start = (page.value - 1) * perPage
  return items.value.slice(start, start + perPage)
})

const stats = computed(() => {
  const all = items.value
  return {
    total: all.length,
    actionNeeded: all.filter(a => ['DRAFT', 'NEED_REVISION'].includes(a.CurrentStatus)).length,
    inProgress: all.filter(a => ['SUBMITTED', 'UNDER_REVIEW', 'RESUBMITTED', 'PENDING_APPROVAL'].includes(a.CurrentStatus)).length,
    approved: all.filter(a => a.CurrentStatus === 'APPROVED').length
  }
})

const hasFilter = computed(() => Boolean(q.value.trim() || filterType.value || filterStatus.value))

function clearFilters () {
  q.value = ''
  filterType.value = ''
  filterStatus.value = ''
}
</script>

<template>
  <PageHeader
    title="รายการคำขอรับรองและขึ้นทะเบียน"
    sub="ยื่นคำขอรับรอง/ขึ้นทะเบียนพันธุ์พืช ติดตามสถานะ แก้ไขข้อมูล และตรวจสอบประวัติคำขอ"
    :crumbs="[{ label: 'หน้าหลัก', to: '/' }, { label: 'ระบบยื่นคำขอรับรองและขึ้นทะเบียน' }]"
  >
    <template #actions>
      <BaseButton v-if="can('application.create')" icon="file-plus" :to="{ name: 'application.new' }">
        ยื่นคำขอใหม่
      </BaseButton>
    </template>
  </PageHeader>

  <DemoDataNotice message="ข้อมูลในหน้านี้เป็นข้อมูลตัวอย่างเพื่อการสาธิต (VITE_USE_MOCK=true) สามารถทดสอบสร้าง แก้ไข ยื่น และยกเลิกคำขอได้ทันที" />

  <section class="app-stats" aria-label="สรุปสถานะคำขอ">
    <div class="card stat-card">
      <span class="cap t2">คำขอทั้งหมด</span>
      <strong class="stat-val">{{ stats.total }}</strong>
    </div>
    <div class="card stat-card">
      <span class="cap t2">แบบร่าง / รอแก้ไข</span>
      <strong class="stat-val warn">{{ stats.actionNeeded }}</strong>
    </div>
    <div class="card stat-card">
      <span class="cap t2">อยู่ระหว่างพิจารณา</span>
      <strong class="stat-val">{{ stats.inProgress }}</strong>
    </div>
    <div class="card stat-card">
      <span class="cap t2">อนุมัติแล้ว</span>
      <strong class="stat-val ok">{{ stats.approved }}</strong>
    </div>
  </section>

  <section class="card" aria-label="ค้นหาและรายการคำขอ">
    <div class="toolbar">
      <FormField id="app-q" label="ค้นหาคำขอ" style="flex: 2 1 240px">
        <div class="inwrap">
          <AppIcon name="search" />
          <input
            id="app-q"
            v-model="q"
            class="input"
            placeholder="เลขที่คำขอ, ชื่อพันธุ์พืช, ชนิดพืช หรือชื่อผู้ยื่น"
          >
        </div>
      </FormField>

      <FormField id="app-type" label="ประเภทคำขอ" style="flex: 1 1 200px">
        <select id="app-type" v-model="filterType" class="select">
          <option value="">ทุกประเภท</option>
          <option v-for="t in APPLICATION_TYPES" :key="t.value" :value="t.value">{{ t.value }}</option>
        </select>
      </FormField>

      <FormField id="app-status" label="สถานะ" style="flex: 1 1 180px">
        <select id="app-status" v-model="filterStatus" class="select">
          <option value="">ทุกสถานะ</option>
          <option v-for="s in statusOptions" :key="s.value" :value="s.value">{{ s.label }}</option>
        </select>
      </FormField>

      <BaseButton v-if="hasFilter" variant="ghost" icon="x" @click="clearFilters">ล้างตัวกรอง</BaseButton>
    </div>

    <StateBlock v-if="loading" kind="loading" title="กำลังโหลดรายการคำขอ" message="กรุณารอสักครู่..." />

    <StateBlock v-else-if="error" kind="error" title="โหลดข้อมูลไม่สำเร็จ" :message="error">
      <BaseButton variant="outline" icon="refresh" @click="load">ลองใหม่</BaseButton>
    </StateBlock>

    <StateBlock
      v-else-if="!items.length"
      kind="empty"
      :title="hasFilter ? 'ไม่พบคำขอที่ตรงกับเงื่อนไข' : 'ยังไม่มีคำขอในระบบ'"
      :message="hasFilter ? 'ลองปรับคำค้นหาหรือล้างตัวกรองเพื่อดูรายการทั้งหมด' : 'เริ่มต้นด้วยการกดปุ่ม ยื่นคำขอใหม่ เพื่อสร้างคำขอรับรองหรือขึ้นทะเบียนพันธุ์พืช'"
    >
      <BaseButton v-if="hasFilter" variant="outline" icon="x" @click="clearFilters">ล้างตัวกรอง</BaseButton>
      <BaseButton v-else-if="can('application.create')" icon="file-plus" :to="{ name: 'application.new' }">
        ยื่นคำขอใหม่
      </BaseButton>
    </StateBlock>

    <template v-else>
      <div class="tbl-wrap">
        <table class="tbl">
          <thead>
            <tr>
              <th>เลขที่คำขอ</th>
              <th>พันธุ์พืช</th>
              <th>ประเภทคำขอ</th>
              <th>ผู้ยื่นคำขอ</th>
              <th>สถานะ</th>
              <th>อัปเดตล่าสุด</th>
              <th style="text-align:right">การดำเนินการ</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in pagedItems" :key="row.Application_Id">
              <td class="num">
                <RouterLink class="app-link" :to="{ name: 'application.detail', params: { id: row.Application_Id } }">
                  {{ row.ApplicationNo }}
                </RouterLink>
              </td>
              <td>
                <div class="stack" style="gap:2px">
                  <span class="strong">{{ row.PlantVarietyDetail?.VarietyNameTH || '–' }}</span>
                  <span class="cap t2">
                    {{ row.PlantVarietyDetail?.CropType || '–' }}
                    <template v-if="row.PlantVarietyDetail?.VarietyNameEN"> · {{ row.PlantVarietyDetail.VarietyNameEN }}</template>
                  </span>
                </div>
              </td>
              <td>{{ row.ApplicationType }}</td>
              <td>{{ row.Applicant?.FullName || '–' }}</td>
              <td><ApplicationStatusBadge :status="row.CurrentStatus" /></td>
              <td class="cap t2">{{ fmtDT(row.UpdatedAt || row.CreatedAt) }}</td>
              <td>
                <div class="row" style="justify-content:flex-end;gap:6px;flex-wrap:nowrap">
                  <BaseButton
                    variant="outline"
                    size="sm"
                    icon="eye"
                    :to="{ name: 'application.detail', params: { id: row.Application_Id } }"
                  >
                    ดูรายละเอียด
                  </BaseButton>
                  <BaseButton
                    v-if="can('application.edit') && EDITABLE_STATUSES.includes(row.CurrentStatus)"
                    variant="secondary"
                    size="sm"
                    icon="pencil"
                    :to="{ name: 'application.edit', params: { id: row.Application_Id } }"
                  >
                    แก้ไข
                  </BaseButton>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <PaginationBar v-model:page="page" :total="items.length" :per-page="perPage" />
    </template>
  </section>
</template>

<style scoped>
.app-stats {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 16px;
}
.stat-card {
  gap: 6px;
  padding: 16px 20px;
}
.stat-val {
  font-size: 26px;
  line-height: 1.2;
  color: var(--text);
}
.stat-val.ok { color: var(--ok); }
.stat-val.warn { color: var(--warn); }
.app-link {
  color: var(--olive-ink);
  font-weight: 600;
  text-decoration: none;
}
.app-link:hover { text-decoration: underline; }
</style>
