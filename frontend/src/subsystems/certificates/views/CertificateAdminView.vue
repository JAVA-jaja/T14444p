<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import FormField from '@/shared/ui/FormField.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import PaginationBar from '@/shared/ui/PaginationBar.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import { useSession } from '@/shared/auth/session'
import { toast, saveFailed } from '@/shared/composables/useFeedback'
import { fmtD, fmtDT, fmtNum } from '@/shared/utils/format'
import CertStatusBadge from '../components/CertStatusBadge.vue'
import CertActionModal from '../components/CertActionModal.vue'
import CertAuditDrawer from '../components/CertAuditDrawer.vue'
import RenewalDecisionModal from '../components/RenewalDecisionModal.vue'
import { certificateService } from '../services/certificateService'

const { state, can } = useSession()

const STATUS_FILTERS = [
  { value: '', label: 'ทุกสถานะ' },
  { value: 'ACTIVE', label: 'ใช้งานได้ปกติ' },
  { value: 'EXPIRING_SOON', label: 'ใกล้หมดอายุ' },
  { value: 'EXPIRED', label: 'หมดอายุ' },
  { value: 'SUSPENDED', label: 'ถูกระงับชั่วคราว' },
  { value: 'REVOCATION_PENDING', label: 'รอพิจารณาเพิกถอน' },
  { value: 'REVOKED', label: 'ถูกเพิกถอน' }
]

const activeTab = ref('certs') // certs | renewals

// Certificates tab
const search = ref('')
const statusFilter = ref('')
const certPage = ref(1)
const certSize = 10
const kpi = ref({ total: 0, expiringOrPending: 0, suspendedOrRevoked: 0 })
const certItems = ref([])
const certTotal = ref(0)
const certLoading = ref(false)
const certError = ref('')

// Renewals tab
const renewalStatusFilter = ref('')
const renewalPage = ref(1)
const renewalSize = 10
const renewalItems = ref([])
const renewalTotal = ref(0)
const renewalLoading = ref(false)
const renewalError = ref('')

// Status action modal
const actionOpen = ref(false)
const actionCert = ref(null)
const actionInitial = ref('SUSPEND')
const actionSaving = ref(false)
const actionError = ref('')

// Audit drawer
const auditOpen = ref(false)
const auditCert = ref(null)
const auditLogs = ref([])
const auditLoading = ref(false)
const auditError = ref('')

// Renewal decision modal
const decisionOpen = ref(false)
const decisionRenewal = ref(null)
const decisionOrigCert = ref(null)
const decisionSaving = ref(false)
const decisionError = ref('')

const pendingRenewalsCount = computed(() =>
  renewalItems.value.filter(r => r.status === 'PENDING_REVIEW').length
)

async function loadCertificates () {
  certLoading.value = true
  certError.value = ''
  try {
    const res = await certificateService.getAdminCertificates({
      search: search.value,
      status: statusFilter.value,
      page: certPage.value,
      size: certSize
    })
    if (res.kpi) kpi.value = res.kpi
    certItems.value = res.items || []
    certTotal.value = res.total ?? certItems.value.length
  } catch (e) {
    certError.value = e?.message || 'ไม่สามารถโหลดข้อมูลใบรับรองได้'
    certItems.value = []
    certTotal.value = 0
  } finally {
    certLoading.value = false
  }
}

async function loadRenewals () {
  renewalLoading.value = true
  renewalError.value = ''
  try {
    const res = await certificateService.getAdminRenewals({
      status: renewalStatusFilter.value,
      page: renewalPage.value,
      size: renewalSize
    })
    renewalItems.value = res.items || []
    renewalTotal.value = res.total ?? renewalItems.value.length
  } catch (e) {
    renewalError.value = e?.message || 'ไม่สามารถโหลดคิวคำร้องต่ออายุได้'
    renewalItems.value = []
    renewalTotal.value = 0
  } finally {
    renewalLoading.value = false
  }
}

function loadAll () {
  loadCertificates()
  loadRenewals()
}

function submitCertFilter () {
  certPage.value = 1
  loadCertificates()
}

function clearCertFilters () {
  search.value = ''
  statusFilter.value = ''
  certPage.value = 1
  loadCertificates()
}

function openStatusModal (cert, initialAction) {
  actionCert.value = cert
  actionInitial.value = initialAction
  actionError.value = ''
  actionOpen.value = true
}

async function handleStatusAction ({ certificateId, action, reason, evidenceFile }) {
  actionSaving.value = true
  actionError.value = ''
  try {
    await certificateService.applyStatusAction(certificateId, { action, reason, evidenceFile })
    actionOpen.value = false
    toast('ok', 'บันทึกการดำเนินการเรียบร้อยแล้ว', 'สถานะใบรับรองและประวัติการตรวจสอบถูกอัปเดตแล้ว')
    await loadAll()
  } catch (e) {
    actionError.value = e?.message || 'ดำเนินการไม่สำเร็จ'
    saveFailed(e)
  } finally {
    actionSaving.value = false
  }
}

async function openAudit (cert) {
  auditCert.value = cert
  auditOpen.value = true
  await loadAuditLogs(cert.id)
}

async function loadAuditLogs (certId) {
  auditLoading.value = true
  auditError.value = ''
  auditLogs.value = []
  try {
    auditLogs.value = await certificateService.getAuditLogs(certId)
  } catch (e) {
    auditError.value = e?.message || 'ไม่สามารถโหลดประวัติได้'
  } finally {
    auditLoading.value = false
  }
}

function openDecisionModal (ren) {
  decisionRenewal.value = ren
  decisionOrigCert.value = certItems.value.find(c => c.id === ren.previousCertificateId) || null
  decisionError.value = ''
  decisionOpen.value = true
}

async function handleDecision ({ renewalId, decision, expiryDate, reason }) {
  decisionSaving.value = true
  decisionError.value = ''
  try {
    await certificateService.decideRenewal(renewalId, { decision, expiryDate, reason })
    decisionOpen.value = false
    toast(
      'ok',
      decision === 'APPROVE' ? 'อนุมัติต่ออายุและออกใบใหม่แล้ว' : 'บันทึกผลการไม่อนุมัติแล้ว',
      'ข้อมูลคำร้องและทะเบียนใบรับรองได้รับการอัปเดตแล้ว'
    )
    await loadAll()
  } catch (e) {
    decisionError.value = e?.message || 'บันทึกผลการพิจารณาไม่สำเร็จ'
    saveFailed(e)
  } finally {
    decisionSaving.value = false
  }
}

async function downloadAttachment (fileId) {
  try {
    await certificateService.downloadFile(fileId, `attachment-${fileId}`)
  } catch (e) {
    toast('err', 'ดาวน์โหลดไฟล์แนบไม่สำเร็จ', e?.message || 'ไม่สามารถดาวน์โหลดไฟล์ได้')
  }
}

function storedAllowsAction (cert, act) {
  const s = cert.storedStatus || cert.status
  if (act === 'SUSPEND') return s === 'ACTIVE'
  if (act === 'PROPOSE_REVOKE') return s === 'ACTIVE' || s === 'SUSPENDED'
  if (act === 'REVOKE') return s === 'ACTIVE' || s === 'SUSPENDED' || s === 'REVOCATION_PENDING'
  return false
}

function renewalStatusMeta (status) {
  switch (status) {
    case 'PENDING_REVIEW': return { label: 'รอพิจารณา', cls: 'b-warn' }
    case 'APPROVED': return { label: 'อนุมัติแล้ว', cls: 'b-sage' }
    case 'REJECTED': return { label: 'ไม่อนุมัติ', cls: 'b-err' }
    default: return { label: status, cls: 'b-neu' }
  }
}

watch(() => state.simulate.searchError, loadAll)
onMounted(loadAll)
</script>

<template>
  <PageHeader
    title="แดชบอร์ดจัดการใบรับรองส่วนกลาง"
    sub="กำกับดูแลสถานะใบรับรอง พิจารณาคำร้องขอต่ออายุ และจัดการการระงับหรือเพิกถอนพร้อมหลักฐาน"
    :crumbs="[{ label: 'ระบบใบรับรองและต่ออายุ' }, { label: 'แดชบอร์ดจัดการใบรับรอง' }]"
  />

  <DemoDataNotice />

  <section class="grid3" aria-label="ภาพรวมใบรับรอง">
    <div class="card tight statcard">
      <span class="n num">{{ fmtNum(kpi.total) }}</span>
      <div class="stack" style="gap:2px">
        <span class="strong">ใบรับรองทั้งหมด</span>
        <span class="small muted">จำนวนใบรับรองในระบบทั้งหมด</span>
      </div>
    </div>

    <div class="card tight statcard">
      <span class="n num" style="color:var(--warn)">{{ fmtNum(kpi.expiringOrPending) }}</span>
      <div class="stack" style="gap:2px">
        <span class="strong">ใกล้หมดอายุ / รอต่ออายุ</span>
        <span class="small muted">ใบที่ใกล้หมดอายุหรือมีคำร้องค้าง</span>
      </div>
    </div>

    <div class="card tight statcard">
      <span class="n num" style="color:var(--err)">{{ fmtNum(kpi.suspendedOrRevoked) }}</span>
      <div class="stack" style="gap:2px">
        <span class="strong">ถูกระงับ / เพิกถอน</span>
        <span class="small muted">ระงับชั่วคราว รอเพิกถอน และเพิกถอน</span>
      </div>
    </div>
  </section>

  <div class="tabs" role="tablist" aria-label="มุมมองจัดการใบรับรอง">
    <button
      type="button"
      class="tab"
      role="tab"
      :aria-selected="activeTab === 'certs'"
      @click="activeTab = 'certs'"
    >
      ทะเบียนใบรับรอง ({{ certTotal }})
    </button>
    <button
      type="button"
      class="tab"
      role="tab"
      :aria-selected="activeTab === 'renewals'"
      @click="activeTab = 'renewals'"
    >
      คิวคำร้องขอต่ออายุ
      <span v-if="pendingRenewalsCount > 0" class="badge b-warn" style="margin-left:6px">
        รอพิจารณา {{ pendingRenewalsCount }}
      </span>
    </button>
  </div>

  <!-- Tab 1: Certificates Directory -->
  <template v-if="activeTab === 'certs'">
    <form class="toolbar" @submit.prevent="submitCertFilter">
      <FormField id="adm-c-search" label="ค้นหาเลขที่ใบรับรอง เกษตรกร หรือพันธุ์พืช" style="flex:1 1 280px">
        <div class="inwrap">
          <AppIcon name="search" :size="18" />
          <input
            id="adm-c-search"
            v-model="search"
            type="search"
            class="input"
            placeholder="เช่น CERT-2569-00124, สมชาย, ข้าวหอมมะลิ"
          />
        </div>
      </FormField>

      <FormField id="adm-c-status" label="สถานะ" style="flex:1 1 200px;max-width:250px">
        <select id="adm-c-status" v-model="statusFilter" class="select" @change="submitCertFilter">
          <option v-for="opt in STATUS_FILTERS" :key="opt.value || 'all'" :value="opt.value">
            {{ opt.label }}
          </option>
        </select>
      </FormField>

      <div class="row" style="gap:8px">
        <BaseButton type="submit" icon="search">ค้นหา</BaseButton>
        <BaseButton v-if="search || statusFilter" variant="ghost" icon="x" @click="clearCertFilters">
          ล้างตัวกรอง
        </BaseButton>
      </div>
    </form>

    <StateBlock v-if="certLoading" kind="loading" title="กำลังโหลดทะเบียนใบรับรอง…" />

    <StateBlock v-else-if="certError" kind="error" title="โหลดข้อมูลไม่สำเร็จ" :message="certError">
      <BaseButton icon="refresh" @click="loadCertificates">ลองใหม่</BaseButton>
    </StateBlock>

    <StateBlock v-else-if="!certItems.length" title="ไม่พบข้อมูลที่ค้นหา">
      <BaseButton v-if="search || statusFilter" variant="outline" icon="x" @click="clearCertFilters">
        ล้างตัวกรอง
      </BaseButton>
    </StateBlock>

    <template v-else>
      <div class="tbl-wrap cards">
        <table class="tbl cards">
          <thead>
            <tr>
              <th>เลขที่ใบรับรอง</th>
              <th>ชื่อเกษตรกร</th>
              <th>พันธุ์พืช</th>
              <th>วันหมดอายุ</th>
              <th>สถานะ</th>
              <th>จัดการ</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="cert in certItems" :key="cert.id">
              <td data-label="เลขที่ใบรับรอง" class="name num">{{ cert.certificateNumber }}</td>
              <td data-label="ชื่อเกษตรกร">{{ cert.farmerName }}</td>
              <td data-label="พันธุ์พืช">{{ cert.varietyName }}</td>
              <td data-label="วันหมดอายุ" class="num">{{ fmtD(cert.expiryDate) }}</td>
              <td data-label="สถานะ">
                <div class="stack" style="gap:4px">
                  <CertStatusBadge :status="cert.status" />
                  <span v-if="cert.revokeReason" class="small muted" style="max-width:220px">{{ cert.revokeReason }}</span>
                </div>
              </td>
              <td data-label="จัดการ">
                <div class="row" style="gap:6px">
                  <BaseButton variant="ghost" size="sm" icon="history" @click="openAudit(cert)">
                    ประวัติ
                  </BaseButton>
                  <BaseButton
                    v-if="can('cert.manage') && storedAllowsAction(cert, 'SUSPEND')"
                    variant="outline"
                    size="sm"
                    @click="openStatusModal(cert, 'SUSPEND')"
                  >
                    ระงับชั่วคราว
                  </BaseButton>
                  <BaseButton
                    v-if="can('cert.manage') && storedAllowsAction(cert, 'PROPOSE_REVOKE')"
                    variant="outline"
                    size="sm"
                    @click="openStatusModal(cert, 'PROPOSE_REVOKE')"
                  >
                    เสนอเพิกถอน
                  </BaseButton>
                  <BaseButton
                    v-if="can('cert.manage') && storedAllowsAction(cert, 'REVOKE')"
                    variant="danger"
                    size="sm"
                    @click="openStatusModal(cert, 'REVOKE')"
                  >
                    เพิกถอน
                  </BaseButton>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <PaginationBar
        :total="certTotal"
        :page="certPage"
        :per-page="certSize"
        @update:page="p => { certPage = p; loadCertificates() }"
      />
    </template>
  </template>

  <!-- Tab 2: Renewal Requests Queue -->
  <template v-else>
    <div class="toolbar">
      <FormField id="adm-r-status" label="สถานะคำร้อง" style="flex:1 1 200px;max-width:260px">
        <select
          id="adm-r-status"
          v-model="renewalStatusFilter"
          class="select"
          @change="() => { renewalPage = 1; loadRenewals() }"
        >
          <option value="">ทุกสถานะ</option>
          <option value="PENDING_REVIEW">รอพิจารณา</option>
          <option value="APPROVED">อนุมัติแล้ว</option>
          <option value="REJECTED">ไม่อนุมัติ</option>
        </select>
      </FormField>
    </div>

    <StateBlock v-if="renewalLoading" kind="loading" title="กำลังโหลดคำร้องขอต่ออายุ…" />

    <StateBlock v-else-if="renewalError" kind="error" title="โหลดข้อมูลไม่สำเร็จ" :message="renewalError">
      <BaseButton icon="refresh" @click="loadRenewals">ลองใหม่</BaseButton>
    </StateBlock>

    <StateBlock v-else-if="!renewalItems.length" title="ไม่มีคำร้องขอต่ออายุในรายการนี้" />

    <template v-else>
      <div class="tbl-wrap cards">
        <table class="tbl cards">
          <thead>
            <tr>
              <th>ใบรับรองเดิม</th>
              <th>เกษตรกร</th>
              <th>พันธุ์พืช / พื้นที่</th>
              <th>วันที่ยื่น</th>
              <th>เอกสารแนบ</th>
              <th>สถานะ</th>
              <th>จัดการ</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="ren in renewalItems" :key="ren.id">
              <td data-label="ใบรับรองเดิม" class="name num">{{ ren.previousCertificateNumber }}</td>
              <td data-label="เกษตรกร">{{ ren.farmerName }}</td>
              <td data-label="พันธุ์พืช / พื้นที่">
                <div class="stack" style="gap:2px">
                  <span class="strong">{{ ren.varietyName }}</span>
                  <span class="small t2">{{ ren.plantingArea }}</span>
                </div>
              </td>
              <td data-label="วันที่ยื่น" class="num t2">{{ fmtDT(ren.submittedAt) }}</td>
              <td data-label="เอกสารแนบ">
                <div v-if="ren.attachmentFileIds?.length" class="row" style="gap:4px">
                  <BaseButton
                    v-for="(fid, idx) in ren.attachmentFileIds"
                    :key="fid"
                    variant="ghost"
                    size="sm"
                    icon="file-text"
                    @click="downloadAttachment(fid)"
                  >
                    ไฟล์ {{ idx + 1 }}
                  </BaseButton>
                </div>
                <span v-else class="small muted">ไม่มีไฟล์แนบ</span>
              </td>
              <td data-label="สถานะ">
                <span :class="['badge', renewalStatusMeta(ren.status).cls]">
                  {{ renewalStatusMeta(ren.status).label }}
                </span>
              </td>
              <td data-label="จัดการ">
                <BaseButton
                  v-if="ren.status === 'PENDING_REVIEW' && can('cert.manage')"
                  size="sm"
                  icon="check"
                  @click="openDecisionModal(ren)"
                >
                  พิจารณาคำร้อง
                </BaseButton>
                <span v-else class="small t2">{{ ren.reviewReason || 'พิจารณาแล้ว' }}</span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <PaginationBar
        :total="renewalTotal"
        :page="renewalPage"
        :per-page="renewalSize"
        @update:page="p => { renewalPage = p; loadRenewals() }"
      />
    </template>
  </template>

  <CertActionModal
    :open="actionOpen"
    :certificate="actionCert"
    :initial-action="actionInitial"
    :saving="actionSaving"
    :server-error="actionError"
    @close="actionOpen = false"
    @submit="handleStatusAction"
  />

  <CertAuditDrawer
    :open="auditOpen"
    :certificate="auditCert"
    :logs="auditLogs"
    :loading="auditLoading"
    :error="auditError"
    @close="auditOpen = false"
    @retry="auditCert && loadAuditLogs(auditCert.id)"
  />

  <RenewalDecisionModal
    :open="decisionOpen"
    :renewal="decisionRenewal"
    :original-cert="decisionOrigCert"
    :saving="decisionSaving"
    :server-error="decisionError"
    @close="decisionOpen = false"
    @submit="handleDecision"
  />
</template>
