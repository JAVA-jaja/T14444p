<script setup>
import { ref, computed, onMounted } from 'vue'
import { RouterLink } from 'vue-router'
import PageHeader from '@/shared/ui/PageHeader.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import ReportPreviewModal from '../components/ReportPreviewModal.vue'
import { toast, confirmDialog } from '@/shared/composables/useFeedback'
import { useSession } from '@/shared/auth/session'
import { fetchExportHistory, reExportReport, previewReport } from '../services/analyticsApi'
import {
  buildXlsxWorkbook,
  buildReportExcelSheets,
  buildPrintableReportHtml,
  renderOfficerReportBodyHtml,
  triggerDownloadBlob,
  openPrintPdfDialog
} from '../utils/fileExporters'

const { user } = useSession()
const history = ref([])
const loading = ref(false)
const loadError = ref('')
const formatFilter = ref('all')
const searchText = ref('')

const previewOpen = ref(false)
const previewLoading = ref(false)
const previewError = ref('')
const previewItem = ref(null)
const previewPayload = ref(null)

const sectionLabelToKey = {
  'สรุปคำขอ': 'dashboard',
  'แดชบอร์ดภาระงาน': 'dashboard',
  'ภาระงานเจ้าหน้าที่': 'dashboard',
  'วิเคราะห์ SLA': 'sla',
  'วิเคราะห์การค้นหา': 'search',
  'ปัญหาที่พบบ่อย': 'issues',
  'วิเคราะห์ปัญหาที่พบบ่อย': 'issues'
}

function resolveSectionKeys (item) {
  if (item.sectionKeys?.length) return item.sectionKeys
  const keys = (item.sections || []).map(s => sectionLabelToKey[s] || s).filter(Boolean)
  return [...new Set(keys)]
}

async function openHistoryPreview (item) {
  previewItem.value = item
  previewOpen.value = true
  previewLoading.value = true
  previewError.value = ''
  try {
    if (item.previewPayload) {
      previewPayload.value = item.previewPayload
    } else {
      previewPayload.value = await previewReport({
        filters: item.filters || { period: '30d', area: 'all', certType: 'all' },
        granularity: item.granularity || 'weekly',
        sections: resolveSectionKeys(item)
      })
    }
  } catch (e) {
    previewError.value = e?.message || 'ไม่สามารถโหลดตัวอย่างไฟล์ได้'
  } finally {
    previewLoading.value = false
  }
}

async function downloadHistoryItem (item) {
  const keys = resolveSectionKeys(item)
  const payload = item.previewPayload || await previewReport({
    filters: item.filters || { period: '30d', area: 'all', certType: 'all' },
    granularity: item.granularity || 'weekly',
    sections: keys
  })

  if (item.format === 'Excel') {
    const sheets = buildReportExcelSheets(payload, keys)
    const { blob } = buildXlsxWorkbook(sheets)
    triggerDownloadBlob(blob, `${item.id}.xlsx`)
    toast('ok', `ดาวน์โหลดไฟล์ Excel (${item.id}.xlsx) ลงเครื่องแล้ว`)
    return
  }

  const bodyHtml = renderOfficerReportBodyHtml(payload, keys)
  const html = buildPrintableReportHtml({
    title: `รายงาน ${item.id}`,
    reportNo: item.id,
    createdAt: item.createdAt,
    creator: item.createdBy,
    conditions: item.filterSummary,
    template: payload?.template,
    bodyHtml
  })
  const printed = openPrintPdfDialog(html)
  if (!printed) {
    triggerDownloadBlob(new Blob([html], { type: 'text/html;charset=utf-8' }), `${item.id}.html`)
  }
  toast('ok', `เตรียมเอกสาร PDF (${item.id}) เรียบร้อยแล้ว`)
}

const hasMultipleCreators = computed(() => new Set(history.value.map(h => h.createdBy)).size > 1)
const filteredHistory = computed(() => {
  return history.value.filter(h => {
    if (formatFilter.value !== 'all' && h.format !== formatFilter.value) return false
    if (searchText.value.trim()) {
      const q = searchText.value.trim().toLowerCase()
      return h.id.toLowerCase().includes(q) || (h.filterSummary || '').toLowerCase().includes(q)
    }
    return true
  })
})

async function load () {
  loading.value = true
  loadError.value = ''
  try {
    history.value = await fetchExportHistory()
  } catch (e) {
    loadError.value = e?.message || 'ไม่สามารถโหลดประวัติการส่งออกได้'
  } finally {
    loading.value = false
  }
}

onMounted(load)

const lastReExport = ref(null)

async function onReExport (item) {
  const ok = await confirmDialog({
    title: 'ยืนยันการสร้างรายงานซ้ำ',
    intro: `ต้องการสร้างรายงาน ${item.format} ซ้ำจากเงื่อนไข "${item.filterSummary}" (ส่วนข้อมูล: ${item.sections.join(', ')}) หรือไม่?`,
    okLabel: 'สร้างรายงานซ้ำ'
  })
  if (!ok) return

  const res = await reExportReport(item.id, user.value?.name || 'ผู้ใช้งานระบบ')
  if (res.ok) {
    lastReExport.value = res.entry
    toast('ok', `สร้างรายงานซ้ำ (${res.entry.format}) สำเร็จ: ${res.entry.id}`)
    await load()
  }
}
</script>

<template>
  <PageHeader
    title="ประวัติการส่งออกและสร้างรายงานซ้ำ"
    sub="ดูเงื่อนไขการส่งออกเดิม เปิดดูไฟล์ และสั่งสร้างรายงานซ้ำได้ทันที"
    :crumbs="[{ label: 'ระบบรายงานและสถิติ', to: { name: 'analytics.home' } }, { label: 'ประวัติการส่งออก' }]"
  >
    <template #actions>
      <RouterLink to="/analytics/export" class="btn btn-primary btn-sm">สร้างรายงาน</RouterLink>
    </template>
  </PageHeader>

  <DemoDataNotice />

  <div class="card toolbar">
    <select v-model="formatFilter" class="input" style="max-width: 180px;">
      <option value="all">ทุกรูปแบบไฟล์</option>
      <option value="PDF">PDF</option>
      <option value="Excel">Excel</option>
    </select>
    <input v-model="searchText" type="search" class="input" placeholder="ค้นหารหัสรายงาน หรือเงื่อนไข..." style="max-width: 280px;">
  </div>

  <div v-if="lastReExport" class="card toolbar">
    <span class="badge ok">สร้างรายงานซ้ำสำเร็จ ({{ lastReExport.id }})</span>
    <BaseButton size="sm" variant="secondary" icon="download" @click="downloadHistoryItem(lastReExport)">
      ดาวน์โหลด ({{ lastReExport.format }})
    </BaseButton>
  </div>

  <StateBlock v-if="loading" kind="loading" title="กำลังโหลดประวัติการส่งออก..." />

  <StateBlock v-else-if="loadError" kind="error" title="โหลดประวัติไม่สำเร็จ" :sub="loadError">
    <template #actions>
      <BaseButton size="sm" @click="load">ลองใหม่</BaseButton>
    </template>
  </StateBlock>

  <div v-else class="card">
    <StateBlock
      v-if="filteredHistory.length === 0"
      kind="empty"
      title="ไม่มีประวัติการส่งออกรายงาน"
      sub="เมื่อมีการสร้างรายงานจากหน้าส่งออกรายงาน รายการจะปรากฏที่นี่"
    />

    <div v-else class="tbl-wrap">
      <table class="tbl">
        <thead>
          <tr>
            <th>รหัสรายงาน</th>
            <th>{{ hasMultipleCreators ? 'วันเวลา / ผู้สร้าง' : 'วันเวลา' }}</th>
            <th>รายละเอียดเงื่อนไขเดิม</th>
            <th>รูปแบบ</th>
            <th>สถานะ</th>
            <th>การดำเนินการ</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="h in filteredHistory" :key="h.id">
            <td><strong>{{ h.id }}</strong></td>
            <td>
              <div>{{ h.createdAt }}</div>
              <div v-if="hasMultipleCreators" class="small muted">{{ h.createdBy }}</div>
            </td>
            <td>
              <div>{{ h.filterSummary }}</div>
              <div class="small muted">ส่วนข้อมูล: {{ h.sections.join(', ') }}</div>
            </td>
            <td><span class="badge">{{ h.format }}</span></td>
            <td><span class="badge ok">พร้อมดาวน์โหลด</span></td>
            <td>
              <div class="toolbar">
                <BaseButton size="sm" variant="outline" icon="eye" @click="openHistoryPreview(h)">
                  ดูไฟล์
                </BaseButton>
                <BaseButton size="sm" variant="outline" icon="download" @click="downloadHistoryItem(h)">
                  ดาวน์โหลด
                </BaseButton>
                <BaseButton size="sm" variant="secondary" icon="refresh-cw" @click="onReExport(h)">
                  สร้างรายงานซ้ำ
                </BaseButton>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>

  <InfoBanner
    tone="info"
    title="เข้าถึงไฟล์ตามสิทธิ์ผู้ใช้งาน"
    text="ประวัติการส่งออกและไฟล์ดาวน์โหลดจะแสดงเฉพาะรายการที่บัญชีของคุณมีสิทธิ์เข้าถึงเท่านั้น"
  />

  <ReportPreviewModal
    v-if="previewItem"
    :open="previewOpen"
    :title="`ตัวอย่างรายงาน: ${previewItem.id}`"
    :conditions="previewItem.filterSummary"
    :sections="resolveSectionKeys(previewItem).map(k => ({ key: k, label: k }))"
    :data="previewPayload"
    :format="previewItem.format"
    :creator="previewItem.createdBy"
    :loading="previewLoading"
    :error="previewError"
    @close="previewOpen = false"
    @retry="openHistoryPreview(previewItem)"
    @download="downloadHistoryItem(previewItem)"
  >
    <template v-if="previewPayload" #default="{ activeSheet }">
      <div v-if="previewPayload.dashboard && (previewItem.format === 'PDF' || resolveSectionKeys(previewItem)[activeSheet] === 'dashboard')" class="stack">
        <strong>แดชบอร์ดภาระงาน</strong>
        <table class="tbl">
          <thead><tr><th>คำขอเข้า</th><th>ค้างตรวจ</th><th>อนุมัติแล้ว</th></tr></thead>
          <tbody><tr><td>{{ previewPayload.dashboard.summary.incoming }}</td><td>{{ previewPayload.dashboard.summary.pending }}</td><td>{{ previewPayload.dashboard.summary.approved }}</td></tr></tbody>
        </table>
      </div>
      <div v-if="previewPayload.sla && (previewItem.format === 'PDF' || resolveSectionKeys(previewItem)[activeSheet] === 'sla')" class="stack">
        <strong>วิเคราะห์ SLA</strong>
        <table class="tbl">
          <thead><tr><th>ขั้นตอน</th><th>เป้าหมาย</th><th>มัธยฐาน</th><th>เกินเป้า (%)</th></tr></thead>
          <tbody>
            <tr v-for="s in previewPayload.sla.steps" :key="s.step">
              <td>{{ s.step }}</td><td>{{ s.targetDays }} วัน</td><td>{{ s.medianDays }} วัน</td><td>{{ s.overTargetPct }}%</td>
            </tr>
          </tbody>
        </table>
      </div>
    </template>
  </ReportPreviewModal>
</template>
