<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import PaginationBar from '@/shared/ui/PaginationBar.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import { useSession } from '@/shared/auth/session'
import { toast } from '@/shared/composables/useFeedback'
import { fmtD, fmtDT } from '@/shared/utils/format'
import CertStatusBadge from '../components/CertStatusBadge.vue'
import CertHistoryModal from '../components/CertHistoryModal.vue'
import { certificateService } from '../services/certificateService'

const { state } = useSession()

const TABS = [
  { key: 'ALL', label: 'ทั้งหมด' },
  { key: 'ACTIVE', label: 'ใช้งานอยู่' },
  { key: 'EXPIRING_SOON', label: 'ใกล้หมดอายุ' },
  { key: 'INACTIVE', label: 'หมดอายุ / ถูกระงับ' }
]

const statusGroup = ref('ALL')
const page = ref(1)
const perPage = 10

const items = ref([])
const total = ref(0)
const counts = ref({ ALL: 0, ACTIVE: 0, EXPIRING_SOON: 0, INACTIVE: 0 })
const renewals = ref([])
const loading = ref(false)
const error = ref('')
const downloadingId = ref('')

// Chain modal
const chainOpen = ref(false)
const chainLoading = ref(false)
const chainError = ref('')
const chainData = ref({ certificates: [], renewals: [] })
const chainCertId = ref('')

const hasAnyCertificates = computed(() => {
  if (statusGroup.value === 'ALL') return total.value > 0
  return counts.value.ALL > 0 || total.value > 0
})

async function loadData () {
  loading.value = true
  error.value = ''
  try {
    const [certRes, renRes] = await Promise.all([
      certificateService.getMyCertificates({ statusGroup: statusGroup.value, page: page.value, size: perPage }),
      certificateService.getMyRenewals()
    ])
    items.value = certRes.items || []
    total.value = certRes.total ?? items.value.length
    if (certRes.counts) counts.value = certRes.counts
    renewals.value = renRes || []
  } catch (e) {
    error.value = e?.message || 'ไม่สามารถโหลดคลังใบรับรองได้'
    items.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function selectTab (key) {
  statusGroup.value = key
  page.value = 1
  loadData()
}

function onPageChange (nextPage) {
  page.value = nextPage
  loadData()
}

async function downloadPdf (cert) {
  downloadingId.value = cert.id
  try {
    await certificateService.downloadPdf(cert.id, cert.certificateNumber)
    toast('ok', 'ดาวน์โหลดใบรับรองแล้ว', `บันทึกไฟล์ ${cert.certificateNumber} สำเร็จ`)
  } catch (e) {
    toast('err', 'ดาวน์โหลดไม่สำเร็จ', e?.message || 'ไม่สามารถดาวน์โหลดใบรับรองได้')
  } finally {
    downloadingId.value = ''
  }
}

async function openChain (cert) {
  chainCertId.value = cert.id
  chainOpen.value = true
  await loadChain(cert.id)
}

async function loadChain (id) {
  chainLoading.value = true
  chainError.value = ''
  try {
    chainData.value = await certificateService.getHistoryChain(id)
  } catch (e) {
    chainError.value = e?.message || 'ไม่สามารถโหลดสายประวัติใบรับรองได้'
  } finally {
    chainLoading.value = false
  }
}

function renewalStatusMeta (status) {
  switch (status) {
    case 'PENDING_REVIEW': return { label: 'รอพิจารณา', cls: 'b-warn' }
    case 'APPROVED': return { label: 'อนุมัติแล้ว', cls: 'b-sage' }
    case 'REJECTED': return { label: 'ไม่อนุมัติ', cls: 'b-err' }
    default: return { label: status, cls: 'b-neu' }
  }
}

watch(() => state.simulate.searchError, loadData)
onMounted(loadData)
</script>

<template>
  <PageHeader
    title="คลังใบรับรองของฉัน"
    sub="ดาวน์โหลดไฟล์ใบรับรอง PDF + QR Code ยื่นคำร้องขอต่ออายุ และติดตามสายประวัติใบรับรอง"
    :crumbs="[{ label: 'ระบบใบรับรองและต่ออายุ' }, { label: 'คลังใบรับรองของฉัน' }]"
  >
    <template #actions>
      <BaseButton variant="outline" icon="shield-check" :to="{ name: 'cert.verify' }">
        หน้าตรวจสอบสาธารณะ
      </BaseButton>
    </template>
  </PageHeader>

  <DemoDataNotice />

  <div class="tabs" role="tablist" aria-label="กรองตามสถานะใบรับรอง">
    <button
      v-for="tab in TABS"
      :key="tab.key"
      type="button"
      class="tab"
      role="tab"
      :aria-selected="statusGroup === tab.key"
      @click="selectTab(tab.key)"
    >
      {{ tab.label }}
      <span v-if="counts[tab.key] !== undefined && statusGroup === 'ALL' || counts[tab.key] > 0" class="cap muted num">
        ({{ counts[tab.key] }})
      </span>
    </button>
  </div>

  <StateBlock v-if="loading" kind="loading" title="กำลังโหลดใบรับรองของฉัน…" message="กรุณารอสักครู่" />

  <StateBlock v-else-if="error" kind="error" title="โหลดข้อมูลไม่สำเร็จ" :message="error">
    <BaseButton icon="refresh" @click="loadData">ลองใหม่</BaseButton>
  </StateBlock>

  <StateBlock
    v-else-if="!items.length"
    :title="hasAnyCertificates ? 'ไม่พบใบรับรองในหมวดหมู่นี้' : 'คุณยังไม่มีใบรับรองในระบบ'"
    :message="hasAnyCertificates
      ? 'ลองเลือกแท็บทั้งหมดเพื่อดูใบรับรองฉบับอื่นของคุณ'
      : 'เมื่อคำขอรับรองพันธุ์พืชได้รับการอนุมัติ ใบรับรองจะปรากฏในหน้านี้โดยอัตโนมัติ'"
  >
    <BaseButton v-if="statusGroup !== 'ALL'" variant="outline" @click="selectTab('ALL')">
      ดูใบรับรองทั้งหมด
    </BaseButton>
  </StateBlock>

  <template v-else>
    <div class="tbl-wrap cards">
      <table class="tbl cards">
        <thead>
          <tr>
            <th>เลขที่ใบรับรอง</th>
            <th>พันธุ์พืช</th>
            <th>พื้นที่เพาะปลูก</th>
            <th>วันหมดอายุ</th>
            <th>สถานะ</th>
            <th>จัดการ</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="cert in items" :key="cert.id">
            <td data-label="เลขที่ใบรับรอง" class="name num">
              <div class="stack" style="gap:2px">
                <span>{{ cert.certificateNumber }}</span>
                <span v-if="cert.previousCertificateId" class="small muted">ใบรับรองต่ออายุ</span>
              </div>
            </td>
            <td data-label="พันธุ์พืช">{{ cert.varietyName }}</td>
            <td data-label="พื้นที่เพาะปลูก" class="t2">{{ cert.plantingArea }}</td>
            <td data-label="วันหมดอายุ" class="num">{{ fmtD(cert.expiryDate) }}</td>
            <td data-label="สถานะ">
              <div class="stack" style="gap:4px">
                <CertStatusBadge :status="cert.status" />
                <span v-if="cert.hasPendingRenewal" class="small" style="color:var(--warn)">มีคำร้องรอพิจารณา</span>
                <span v-else-if="cert.hasRenewedChild" class="small" style="color:var(--ok)">ออกใบต่ออายุแล้ว</span>
              </div>
            </td>
            <td data-label="จัดการ">
              <div class="row" style="gap:6px">
                <BaseButton
                  variant="outline"
                  size="sm"
                  :icon="downloadingId === cert.id ? 'loader' : 'file-text'"
                  :icon-spin="downloadingId === cert.id"
                  :disabled="downloadingId === cert.id"
                  @click="downloadPdf(cert)"
                >
                  ดาวน์โหลด PDF
                </BaseButton>

                <BaseButton
                  variant="ghost"
                  size="sm"
                  icon="git-branch"
                  @click="openChain(cert)"
                >
                  สายใบรับรอง
                </BaseButton>

                <BaseButton
                  v-if="cert.canRenew"
                  size="sm"
                  icon="refresh"
                  :to="{ name: 'cert.renew', params: { id: cert.id } }"
                >
                  ขอต่ออายุ
                </BaseButton>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <PaginationBar :total="total" :page="page" :per-page="perPage" @update:page="onPageChange" />
  </template>

  <section class="card" aria-labelledby="my-renewals-title">
    <div class="card-h">
      <h2 id="my-renewals-title">ประวัติคำร้องขอต่ออายุของฉัน</h2>
      <span class="cap muted num">{{ renewals.length }} รายการ</span>
    </div>

    <StateBlock
      v-if="!renewals.length"
      title="ยังไม่มีคำร้องขอต่ออายุ"
      message="เมื่อคุณยื่นคำร้องขอต่ออายุใบรับรอง รายการและผลการพิจารณาจะแสดงที่นี่"
    />

    <div v-else class="tbl-wrap cards">
      <table class="tbl cards">
        <thead>
          <tr>
            <th>ใบรับรองเดิม</th>
            <th>พันธุ์พืช</th>
            <th>พื้นที่เพาะปลูกที่ขอต่อ</th>
            <th>วันที่ยื่นคำร้อง</th>
            <th>สถานะคำร้อง</th>
            <th>หมายเหตุ / ผลพิจารณา</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="ren in renewals" :key="ren.id">
            <td data-label="ใบรับรองเดิม" class="name num">{{ ren.previousCertificateNumber }}</td>
            <td data-label="พันธุ์พืช">{{ ren.varietyName }}</td>
            <td data-label="พื้นที่เพาะปลูก">{{ ren.plantingArea }}</td>
            <td data-label="วันที่ยื่นคำร้อง" class="num t2">{{ fmtDT(ren.submittedAt) }}</td>
            <td data-label="สถานะคำร้อง">
              <span :class="['badge', renewalStatusMeta(ren.status).cls]">
                {{ renewalStatusMeta(ren.status).label }}
              </span>
            </td>
            <td data-label="ผลพิจารณา" class="t2">{{ ren.reviewReason || ren.notes || '–' }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </section>

  <CertHistoryModal
    :open="chainOpen"
    :loading="chainLoading"
    :error="chainError"
    :chain="chainData"
    @close="chainOpen = false"
    @retry="chainCertId && loadChain(chainCertId)"
  />
</template>
