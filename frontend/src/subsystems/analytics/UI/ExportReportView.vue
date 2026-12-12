<script setup>
import { ref, computed, onMounted } from 'vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import ReportPreviewModal from '../components/ReportPreviewModal.vue'
import { toast, confirmDialog } from '@/shared/composables/useFeedback'
import { useSession } from '@/shared/auth/session'
import { FILTER_OPTIONS, SECTION_ROLES, MIN_SAMPLE_SIZE } from '../mocks/analyticsMock'
import { fetchExportHistory, generateReport, previewReport, reExportReport } from '../services/analyticsApi'
import {
  buildXlsxWorkbook,
  buildReportExcelSheets,
  buildPrintableReportHtml,
  renderOfficerReportBodyHtml,
  triggerDownloadBlob,
  openPrintPdfDialog
} from '../utils/fileExporters'

const { user } = useSession()
const currentRole = computed(() => user.value?.role || 'Verifier')

const filters = ref({ period: '30d', area: 'all', certType: 'all' })
const granularity = ref('weekly')
const sections = ref(['dashboard', 'sla'])
const format = ref('PDF')
const history = ref([])
const generating = ref(false)
const reportStatus = ref('') // '' | 'generating' | 'success' | 'empty' | 'error'
const lastEntry = ref(null)
const simulateError = ref(false)

const previewOpen = ref(false)
const previewLoading = ref(false)
const previewError = ref('')
const previewData = ref(null)
const previewTitle = ref('ตัวอย่างรายงาน')
const previewConditions = ref('')
const previewFormat = ref('PDF')
const previewSectionsMeta = ref([])

const allSectionDefinitions = [
  {
    key: 'dashboard',
    label: 'แดชบอร์ดภาระงาน',
    desc: 'ตัวเลข 3 ตัว (คำขอเข้า ค้างตรวจ อัตราอนุมัติ) + แนวโน้มตามรอบเวลา + คำขอค้างตามช่วงอายุ + ภาระงานต่อเจ้าหน้าที่'
  },
  {
    key: 'sla',
    label: 'วิเคราะห์ SLA',
    desc: 'ตารางขั้นตอน (เป้าหมาย, มัธยฐาน, % เกินเป้า, สถานะ) + เกณฑ์ตัดสินสถานะ'
  },
  {
    key: 'search',
    label: 'วิเคราะห์การค้นหา',
    desc: 'อันดับพืช/กฎหมายที่ถูกค้นมากสุด, แนวโน้มการค้นหาตามรอบเวลา, คำค้นที่ไม่พบผลลัพธ์',
    note: 'ไม่มีตัวกรองพื้นที่ เพราะ log การค้นหาไม่เก็บข้อมูลพื้นที่'
  },
  {
    key: 'issues',
    label: 'วิเคราะห์ปัญหาที่พบบ่อย',
    desc: `อันดับข้อที่ตรวจไม่ผ่าน + เหตุผลปฏิเสธที่พบบ่อย พร้อมคอลัมน์จำนวนครั้ง (แสดงเมื่อมีตัวอย่าง >= ${MIN_SAMPLE_SIZE} รายการ)`
  }
]

const allowedSections = computed(() =>
  allSectionDefinitions.filter(s => (SECTION_ROLES[s.key] || []).includes(currentRole.value))
)

const selectedDescriptions = computed(() =>
  allowedSections.value.filter(s => sections.value.includes(s.key))
)

function labelOf (list, value) {
  return list.find(i => i.value === value)?.label || value
}

const currentConditionsText = computed(() => [
  labelOf(FILTER_OPTIONS.periods, filters.value.period),
  labelOf(FILTER_OPTIONS.areas, filters.value.area),
  labelOf(FILTER_OPTIONS.certTypes, filters.value.certType),
  `รอบเวลา: ${labelOf(FILTER_OPTIONS.granularities, granularity.value)}`
].join(' · '))

async function loadHistory () {
  history.value = await fetchExportHistory()
}

onMounted(loadHistory)

async function openPreview (customParams = null) {
  const targetSections = customParams?.sections || sections.value
  if (targetSections.length === 0) return

  previewOpen.value = true
  previewLoading.value = true
  previewError.value = ''
  previewTitle.value = customParams?.title || 'ตัวอย่างรายงานระบบสารสนเทศสิทธิพันธุ์พืช'
  previewConditions.value = customParams?.conditions || currentConditionsText.value
  previewFormat.value = customParams?.format || format.value
  previewSectionsMeta.value = allSectionDefinitions
    .filter(s => targetSections.includes(s.key) || targetSections.includes(s.label))
    .map(s => ({ key: s.key, label: s.label }))

  try {
    const res = await previewReport({
      filters: customParams?.filters || filters.value,
      granularity: customParams?.granularity || granularity.value,
      sections: previewSectionsMeta.value.map(s => s.key)
    })
    if (!res.ok) {
      previewData.value = null
    } else {
      previewData.value = res
    }
  } catch (e) {
    previewError.value = e?.message || 'ไม่สามารถโหลดตัวอย่างรายงานได้'
  } finally {
    previewLoading.value = false
  }
}

async function triggerDownload (entry) {
  let payload = entry.previewPayload
  const sectionKeys = entry.sectionKeys && entry.sectionKeys.length > 0
    ? entry.sectionKeys
    : allSectionDefinitions.filter(s => entry.sections?.includes(s.label) || entry.sections?.includes(s.key)).map(s => s.key)

  if (!payload) {
    payload = await previewReport({
      filters: entry.filters || filters.value,
      granularity: entry.granularity || granularity.value,
      sections: sectionKeys
    })
  }

  if (entry.format === 'Excel') {
    const sheets = buildReportExcelSheets(payload, sectionKeys)
    const { blob } = buildXlsxWorkbook(sheets)
    triggerDownloadBlob(blob, `${entry.id}.xlsx`)
    toast('ok', `ดาวน์โหลดไฟล์ Excel จริง (${entry.id}.xlsx) ลงเครื่องแล้ว`)
    return
  }

  const bodyHtml = renderOfficerReportBodyHtml(payload, sectionKeys)
  const html = buildPrintableReportHtml({
    title: `รายงานระบบสารสนเทศสิทธิพันธุ์พืช`,
    reportNo: entry.id,
    createdAt: entry.createdAt,
    creator: entry.createdBy,
    conditions: entry.filterSummary,
    template: payload?.template,
    bodyHtml
  })
  const printed = openPrintPdfDialog(html)
  if (!printed) {
    triggerDownloadBlob(new Blob([html], { type: 'text/html;charset=utf-8' }), `${entry.id}.html`)
  }
  toast('ok', `เตรียมเอกสาร PDF (${entry.id}) เรียบร้อยแล้ว`)
}

async function onGenerate () {
  if (sections.value.length === 0 || generating.value) return
  generating.value = true
  reportStatus.value = 'generating'
  lastEntry.value = null
  try {
    if (simulateError.value) {
      reportStatus.value = 'error'
      toast('err', 'สร้างรายงานไม่สำเร็จ กรุณาลองใหม่อีกครั้ง')
      return
    }

    const res = await generateReport({
      filters: filters.value,
      granularity: granularity.value,
      filterSummary: currentConditionsText.value,
      sections: selectedDescriptions.value.map(s => s.label),
      sectionKeys: selectedDescriptions.value.map(s => s.key),
      format: format.value,
      createdBy: user.value?.name || 'ผู้ใช้งานระบบ'
    })

    if (!res.ok) {
      reportStatus.value = 'empty'
      toast('warn', 'ไม่มีข้อมูลตามเงื่อนไขที่เลือก จึงไม่สร้างไฟล์รายงาน')
      return
    }
    reportStatus.value = 'success'
    lastEntry.value = res.entry
    previewOpen.value = false
    toast('ok', `สร้างรายงาน ${res.entry.format} (${res.entry.id}) สำเร็จ`)
    await loadHistory()
  } finally {
    generating.value = false
  }
}

async function onReExport (item) {
  const ok = await confirmDialog({
    title: 'ยืนยันการสร้างรายงานซ้ำ',
    intro: `ต้องการสร้างรายงาน ${item.format} ซ้ำจากเงื่อนไข "${item.filterSummary}" (ส่วนข้อมูล: ${item.sections.join(', ')}) หรือไม่?`,
    okLabel: 'สร้างรายงานซ้ำ'
  })
  if (!ok) return
  const res = await reExportReport(item.id, user.value?.name || 'ผู้ใช้งานระบบ')
  if (res.ok) {
    lastEntry.value = res.entry
    reportStatus.value = 'success'
    toast('ok', `สร้างรายงานซ้ำ (${res.entry.id}) สำเร็จ`)
    await loadHistory()
  }
}
</script>

<template>
  <PageHeader
    title="ส่งออกรายงาน"
    sub="กำหนดเงื่อนไข รอบเวลา เลือกส่วนข้อมูล ดูตัวอย่างเอกสาร และส่งออกเป็น PDF หรือ Excel"
    :crumbs="[{ label: 'ระบบรายงานและสถิติ', to: { name: 'analytics.home' } }, { label: 'ส่งออกรายงาน' }]"
  />

  <DemoDataNotice />

  <div class="grid2">
    <div class="card stack">
      <div class="card-h">
        <h3>1 เลือกข้อมูลและเงื่อนไข</h3>
      </div>

      <div class="grid2">
        <FormField label="ช่วงเวลา">
          <select v-model="filters.period" class="input">
            <option v-for="o in FILTER_OPTIONS.periods" :key="o.value" :value="o.value">{{ o.label }}</option>
          </select>
        </FormField>
        <FormField label="รอบเวลา (ระดับการสรุป)">
          <select v-model="granularity" class="input">
            <option v-for="o in FILTER_OPTIONS.granularities" :key="o.value" :value="o.value">{{ o.label }}</option>
          </select>
        </FormField>
        <FormField label="พื้นที่">
          <select v-model="filters.area" class="input">
            <option v-for="o in FILTER_OPTIONS.areas" :key="o.value" :value="o.value">{{ o.label }}</option>
          </select>
        </FormField>
        <FormField label="ประเภทใบรับรอง">
          <select v-model="filters.certType" class="input">
            <option v-for="o in FILTER_OPTIONS.certTypes" :key="o.value" :value="o.value">{{ o.label }}</option>
          </select>
        </FormField>
      </div>

      <FormField label="ส่วนข้อมูลที่รวมในรายงาน (อย่างน้อย 1 ส่วน)">
        <div class="stack">
          <div v-for="sec in allowedSections" :key="sec.key">
            <label class="check">
              <input v-model="sections" type="checkbox" :value="sec.key">
              <span>{{ sec.label }}</span>
            </label>
            <div v-if="sec.note" class="small muted" style="padding-left: 24px;">
              * {{ sec.note }}
            </div>
          </div>
        </div>
      </FormField>

      <FormField label="รูปแบบไฟล์">
        <div class="toolbar">
          <label class="check">
            <input v-model="format" type="radio" value="PDF">
            <span>เอกสาร PDF (.pdf)</span>
          </label>
          <label class="check">
            <input v-model="format" type="radio" value="Excel">
            <span>Excel (.xlsx — 1 ชีตต่อ 1 ส่วน)</span>
          </label>
        </div>
        <label class="check muted small" style="margin-top: 8px;">
          <input v-model="simulateError" type="checkbox">
          <span>ทดสอบกรณีสร้างรายงานไม่สำเร็จ</span>
        </label>
      </FormField>
    </div>

    <div class="card stack">
      <div class="card-h">
        <h3>2 สิ่งที่จะอยู่ในรายงาน</h3>
        <span class="badge">{{ format }}</span>
      </div>

      <div class="preview-box stack">
        <div class="small muted">{{ currentConditionsText }}</div>
        <div v-if="selectedDescriptions.length === 0" class="small muted">
          กรุณาเลือกอย่างน้อย 1 ส่วนข้อมูล
        </div>
        <ul v-else class="preview-list small">
          <li v-for="s in selectedDescriptions" :key="s.key">
            <strong>{{ s.label }}:</strong> {{ s.desc }}
          </li>
        </ul>
      </div>

      <div class="form-foot toolbar">
        <BaseButton variant="outline" icon="eye" :disabled="sections.length === 0 || generating" @click="openPreview()">
          ดูตัวอย่างรายงาน
        </BaseButton>
        <BaseButton icon="file-text" :disabled="generating || sections.length === 0" @click="onGenerate">
          {{ generating ? 'กำลังสร้างรายงาน...' : 'สร้างรายงาน' }}
        </BaseButton>
      </div>

      <div v-if="reportStatus === 'generating'" class="small muted">กำลังสร้างรายงาน กรุณารอสักครู่...</div>
      <div v-else-if="reportStatus === 'success' && lastEntry" class="toolbar">
        <span class="badge ok">สร้างรายงานสำเร็จ ({{ lastEntry.id }})</span>
        <BaseButton size="sm" variant="secondary" icon="download" @click="triggerDownload(lastEntry)">
          ดาวน์โหลด ({{ lastEntry.format }})
        </BaseButton>
        <BaseButton size="sm" variant="outline" icon="eye" @click="openPreview({ title: `ไฟล์ ${lastEntry.id}`, conditions: lastEntry.filterSummary, sections: lastEntry.sections, format: lastEntry.format })">
          เปิดดูไฟล์
        </BaseButton>
      </div>

      <InfoBanner
        v-if="reportStatus === 'empty'"
        tone="warn"
        title="ไม่มีข้อมูลตามเงื่อนไขที่เลือก"
        text="ระบบไม่สร้างไฟล์และไม่บันทึกประวัติ กรุณาเปลี่ยนช่วงเวลาหรือตัวกรอง"
      />
      <InfoBanner
        v-if="reportStatus === 'error'"
        tone="err"
        title="สร้างรายงานไม่สำเร็จ"
        text="เกิดข้อผิดพลาดระหว่างสร้างไฟล์ (ไม่บันทึกประวัติ) กรุณาลองใหม่อีกครั้ง"
      />
    </div>
  </div>

  <!-- ประวัติการส่งออกด้านล่าง -->
  <div class="card stack">
    <div class="card-h">
      <h3>ประวัติการส่งออกล่าสุด</h3>
    </div>
    <div class="tbl-wrap">
      <table class="tbl">
        <thead>
          <tr>
            <th>รหัส / วันเวลา</th>
            <th>ผู้สร้าง</th>
            <th>เงื่อนไขและส่วนข้อมูล</th>
            <th>รูปแบบ</th>
            <th>การดำเนินการ</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="h in history" :key="h.id">
            <td>
              <strong>{{ h.id }}</strong>
              <div class="small muted">{{ h.createdAt }}</div>
            </td>
            <td>{{ h.createdBy }}</td>
            <td>
              <div>{{ h.filterSummary }}</div>
              <div class="small muted">ส่วนข้อมูล: {{ h.sections.join(', ') }}</div>
            </td>
            <td><span class="badge">{{ h.format }}</span></td>
            <td>
              <div class="toolbar">
                <BaseButton size="sm" variant="outline" icon="eye" @click="openPreview({ title: `ตัวอย่าง ${h.id}`, conditions: h.filterSummary, sections: h.sections, format: h.format })">
                  ดู
                </BaseButton>
                <BaseButton size="sm" variant="secondary" icon="refresh-cw" @click="onReExport(h)">
                  สร้างซ้ำ
                </BaseButton>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>

  <ReportPreviewModal
    :open="previewOpen"
    :title="previewTitle"
    :conditions="previewConditions"
    :sections="previewSectionsMeta"
    :data="previewData"
    :format="previewFormat"
    :creator="user?.name || 'เจ้าหน้าที่'"
    :loading="previewLoading"
    :error="previewError"
    :downloading="generating"
    @close="previewOpen = false"
    @retry="openPreview()"
    @download="onGenerate"
  >
    <template v-if="previewData" #default="{ activeSheet }">
      <div v-if="previewData.dashboard && (previewFormat === 'PDF' || previewSectionsMeta[activeSheet]?.key === 'dashboard')" class="stack">
        <strong>แดชบอร์ดภาระงาน</strong>
        <div class="grid3">
          <div class="preview-box">คำขอเข้า: <strong>{{ previewData.dashboard.summary.incoming }}</strong></div>
          <div class="preview-box">ค้างตรวจ: <strong>{{ previewData.dashboard.summary.pending }}</strong></div>
          <div class="preview-box">อนุมัติแล้ว: <strong>{{ previewData.dashboard.summary.approved }}</strong></div>
        </div>
        <table class="tbl">
          <thead><tr><th>ช่วงเวลา</th><th>คำขอเข้า</th><th>อนุมัติ</th></tr></thead>
          <tbody>
            <tr v-for="t in previewData.dashboard.trend" :key="t.label">
              <td>{{ t.label }}</td><td>{{ t.incoming }}</td><td>{{ t.approved }}</td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-if="previewData.sla && (previewFormat === 'PDF' || previewSectionsMeta[activeSheet]?.key === 'sla')" class="stack">
        <strong>วิเคราะห์ SLA</strong>
        <table class="tbl">
          <thead><tr><th>ขั้นตอน</th><th>เป้าหมาย (วัน)</th><th>มัธยฐาน (วัน)</th><th>เกินเป้า (%)</th><th>สถานะ</th></tr></thead>
          <tbody>
            <tr v-for="s in previewData.sla.steps" :key="s.step">
              <td>{{ s.step }}</td><td>{{ s.targetDays }}</td><td>{{ s.medianDays }}</td><td>{{ s.overTargetPct }}%</td>
              <td>{{ s.medianDays > s.targetDays ? 'เกินเป้าหมาย' : 'ตามเกณฑ์' }}</td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-if="previewData.search && (previewFormat === 'PDF' || previewSectionsMeta[activeSheet]?.key === 'search')" class="stack">
        <strong>วิเคราะห์การค้นหา</strong>
        <table class="tbl">
          <thead><tr><th>ช่วงเวลา</th><th>จำนวนการค้นหา</th></tr></thead>
          <tbody>
            <tr v-for="t in previewData.search.trend" :key="t.label">
              <td>{{ t.label }}</td><td>{{ t.searches }}</td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-if="previewData.issues && (previewFormat === 'PDF' || previewSectionsMeta[activeSheet]?.key === 'issues')" class="stack">
        <strong>วิเคราะห์ปัญหาที่พบบ่อย</strong>
        <div v-if="!previewData.issues.hasEnoughSamples" class="small muted">
          ตัวอย่างไม่เพียงพอ (ต้องมีอย่างน้อย {{ previewData.issues.minSampleSize }} รายการ)
        </div>
        <table v-else class="tbl">
          <thead><tr><th>ข้อที่ตรวจไม่ผ่านบ่อย</th><th>พืช</th><th>จำนวนครั้ง</th></tr></thead>
          <tbody>
            <tr v-for="i in previewData.issues.failedChecklistItems" :key="i.id">
              <td>{{ i.item }}</td><td>{{ i.plant }}</td><td>{{ i.count }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </template>
  </ReportPreviewModal>
</template>

<style scoped>
.preview-box {
  background: #F7F8F3;
  border-radius: 8px;
  padding: 12px 16px;
}
.preview-list {
  margin: 4px 0 0 18px;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}
</style>
