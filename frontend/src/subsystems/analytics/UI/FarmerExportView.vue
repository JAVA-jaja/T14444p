<script setup>
import { ref, computed, onMounted } from 'vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import ReportPreviewModal from '../components/ReportPreviewModal.vue'
import { toast } from '@/shared/composables/useFeedback'
import { useSession } from '@/shared/auth/session'
import {
  fetchFarmerExportInfo,
  fetchFarmerPlantLaws,
  previewFarmerReport,
  generateFarmerReport
} from '../services/analyticsApi'
import {
  buildPrintableReportHtml,
  renderFarmerReportBodyHtml,
  buildFarmerIcsContent,
  triggerDownloadBlob,
  openPrintPdfDialog
} from '../utils/fileExporters'

const { user } = useSession()
const userId = computed(() => user.value?.id || 'farmer_1')

const info = ref({
  farmerName: '',
  hasCalendarEvents: true,
  requestsCount: 0,
  docsReadyPct: 0,
  certificatesCount: 0
})

const selected = ref({
  requestsSummary: true,
  docReadiness: true,
  certHistory: true,
  plantLaws: true
})

const availablePlants = ref([])
const selectedPlantIds = ref([])
const simulateNoIcs = ref(false)
const simulateEmptyCert = ref(false)

const previewOpen = ref(false)
const previewLoading = ref(false)
const previewError = ref('')
const previewData = ref(null)
const generating = ref(false)
const lastExport = ref(null)

onMounted(async () => {
  info.value = await fetchFarmerExportInfo()
  availablePlants.value = await fetchFarmerPlantLaws(userId.value)
  selectedPlantIds.value = availablePlants.value.map(p => p.plantId)
})

const selectedSectionKeys = computed(() => {
  const keys = []
  if (selected.value.requestsSummary) keys.push('requestsSummary')
  if (selected.value.docReadiness) keys.push('docReadiness')
  if (selected.value.certHistory) keys.push('certHistory')
  if (selected.value.plantLaws) keys.push('plantLaws')
  return keys
})

const selectedSectionLabels = computed(() => {
  const map = {
    requestsSummary: 'สรุปคำขอ',
    docReadiness: 'ความพร้อมเอกสาร',
    certHistory: 'ประวัติใบรับรอง',
    plantLaws: 'ข้อมูลพันธุ์พืชและกฎหมาย'
  }
  return selectedSectionKeys.value.map(k => ({ key: k, label: map[k] }))
})

const hasAnySelected = computed(() => selectedSectionKeys.value.length > 0)

const allSelectedEmpty = computed(() => {
  const reqEmpty = !selected.value.requestsSummary || info.value.requestsCount === 0
  const docEmpty = !selected.value.docReadiness
  const certEmpty = !selected.value.certHistory || simulateEmptyCert.value || info.value.certificatesCount === 0
  const plantEmpty = !selected.value.plantLaws || selectedPlantIds.value.length === 0
  return reqEmpty && docEmpty && certEmpty && plantEmpty
})

async function openPreview () {
  if (!hasAnySelected.value) {
    toast('warn', 'กรุณาเลือกอย่างน้อย 1 ส่วนข้อมูล')
    return
  }
  previewOpen.value = true
  previewLoading.value = true
  previewError.value = ''
  try {
    previewData.value = await previewFarmerReport({
      userId: userId.value,
      sections: selectedSectionKeys.value,
      plantIds: selectedPlantIds.value,
      simulateEmptyCert: simulateEmptyCert.value
    })
  } catch (e) {
    previewError.value = e?.message || 'เกิดข้อผิดพลาดในการโหลดตัวอย่าง'
  } finally {
    previewLoading.value = false
  }
}

function triggerPdfDownload (entry) {
  const d = entry.data
  const bodyHtml = renderFarmerReportBodyHtml(d)
  const html = buildPrintableReportHtml({
    title: 'เอกสารสรุปข้อมูลเกษตรกร',
    reportNo: entry.id,
    createdAt: entry.createdAt,
    creator: entry.createdBy,
    conditions: `ข้อมูลส่วนบุคคลของ ${entry.createdBy}`,
    template: d.template,
    bodyHtml
  })
  const printed = openPrintPdfDialog(html)
  if (!printed) {
    triggerDownloadBlob(new Blob([html], { type: 'text/html;charset=utf-8' }), `${entry.id}.html`)
  }
}

function downloadIcsFile (events) {
  const ics = buildFarmerIcsContent(events || info.value.events || [])
  triggerDownloadBlob(new Blob([ics], { type: 'text/calendar;charset=utf-8' }), 'farmer-schedule-2569.ics')
}

async function onDownloadPdf () {
  if (!hasAnySelected.value || allSelectedEmpty.value || generating.value) {
    if (allSelectedEmpty.value) {
      toast('warn', 'ทุกส่วนที่เลือกไม่มีข้อมูล จึงไม่สร้างไฟล์')
    }
    return
  }
  generating.value = true
  try {
    const res = await generateFarmerReport({
      userId: userId.value,
      sections: selectedSectionKeys.value,
      plantIds: selectedPlantIds.value,
      createdBy: info.value.farmerName || user.value?.name || 'เกษตรกร',
      simulateEmptyCert: simulateEmptyCert.value
    })
    if (!res.ok) {
      toast('warn', 'ไม่มีข้อมูลในส่วนที่เลือก จึงไม่สร้างไฟล์')
      return
    }
    lastExport.value = res.entry
    triggerPdfDownload(res.entry)
    previewOpen.value = false
    if (simulateNoIcs.value || !info.value.hasCalendarEvents) {
      toast('warn', 'สร้างเอกสาร PDF สำเร็จ (ไม่มีไฟล์ปฏิทิน .ics)')
    } else {
      downloadIcsFile(res.entry.data?.events)
      toast('ok', `สร้างเอกสาร PDF (${res.entry.id}) พร้อมดาวน์โหลดไฟล์ปฏิทิน (.ics) แล้ว`)
    }
  } finally {
    generating.value = false
  }
}
</script>

<template>
  <PageHeader
    title="ส่งออกข้อมูลของฉัน"
    sub="สรุปคำขอ ความพร้อมเอกสาร ประวัติใบรับรอง และข้อมูลพันธุ์พืชกับกฎหมายที่เกี่ยวข้อง"
    :crumbs="[{ label: 'ระบบรายงานและสถิติ' }, { label: 'ส่งออกข้อมูลของฉัน' }]"
  />

  <DemoDataNotice />

  <InfoBanner
    tone="info"
    :title="`ข้อมูลส่วนบุคคลของ ${info.farmerName || user?.name || 'เกษตรกร'}`"
    :text="`แสดงเฉพาะข้อมูลของบัญชีที่เข้าสู่ระบบ: คำขอ ${info.requestsCount} รายการ · เอกสารพร้อม ${info.docsReadyPct}% · ใบรับรอง ${simulateEmptyCert ? 0 : info.certificatesCount} ฉบับ`"
  />

  <div class="card stack">
    <div class="card-h">
      <h3>เลือกส่วนข้อมูลที่ต้องการส่งออก (PDF)</h3>
      <span class="badge">PDF เท่านั้น</span>
    </div>

    <div class="stack">
      <label class="check">
        <input v-model="selected.requestsSummary" type="checkbox">
        <span><strong>1) สรุปคำขอ</strong> — รหัส, พืช, วันที่ยื่น, สถานะปัจจุบัน ({{ info.requestsCount }} รายการ)</span>
      </label>

      <label class="check">
        <input v-model="selected.docReadiness" type="checkbox">
        <span><strong>2) ความพร้อมเอกสาร</strong> — รายการเอกสาร, สถานะครบ/ขาด ({{ info.docsReadyPct }}%)</span>
      </label>

      <label class="check">
        <input v-model="selected.certHistory" type="checkbox">
        <span><strong>3) ประวัติใบรับรอง</strong> — เลขใบรับรอง, วันออก, วันหมดอายุ, สถานะ</span>
      </label>
      <div v-if="selected.certHistory && simulateEmptyCert" class="small muted" style="padding-left: 24px;">
        ⚠ ไม่มีข้อมูลในส่วนนี้ จะไม่ใส่ในไฟล์
      </div>

      <label class="check">
        <input v-model="selected.plantLaws" type="checkbox">
        <span><strong>4) ข้อมูลพันธุ์พืชและกฎหมายที่เกี่ยวข้อง</strong> — แสดงกฎหมายและทุกเวอร์ชันที่มีผลบังคับใช้</span>
      </label>

      <div v-if="selected.plantLaws" class="plant-picker stack">
        <div class="small muted">เลือกพันธุ์พืชที่ต้องการรวมในเอกสาร:</div>
        <div class="toolbar">
          <label v-for="p in availablePlants" :key="p.plantId" class="check">
            <input v-model="selectedPlantIds" type="checkbox" :value="p.plantId">
            <span>{{ p.plantName }} ({{ p.certType }})</span>
          </label>
        </div>
        <div v-if="selectedPlantIds.length === 0" class="small muted">
          ⚠ ไม่มีข้อมูลในส่วนนี้ จะไม่ใส่ในไฟล์
        </div>
      </div>
    </div>

    <div class="form-foot toolbar">
      <BaseButton variant="outline" icon="eye" :disabled="!hasAnySelected" @click="openPreview">
        ดูตัวอย่างเอกสาร
      </BaseButton>
      <BaseButton icon="download" :disabled="!hasAnySelected || allSelectedEmpty || generating" @click="onDownloadPdf">
        {{ generating ? 'กำลังสร้างไฟล์ PDF...' : 'ดาวน์โหลด PDF' }}
      </BaseButton>
    </div>
    <div class="small muted">จะแนบไฟล์ปฏิทิน (.ics) ให้ด้วยเมื่อมีกำหนดการ</div>

    <div class="toolbar small muted" style="border-top: 1px solid rgba(13, 50, 67, 0.1); padding-top: 10px;">
      <span>ตัวเลือกทดสอบ:</span>
      <label class="check">
        <input v-model="simulateNoIcs" type="checkbox">
        <span>จำลองระบบปฏิทินไม่ตอบ</span>
      </label>
      <label class="check">
        <input v-model="simulateEmptyCert" type="checkbox">
        <span>จำลองไม่มีประวัติใบรับรอง</span>
      </label>
    </div>
  </div>

  <div v-if="lastExport" class="card toolbar">
    <div>
      <strong>ไฟล์ที่สร้างล่าสุด: {{ lastExport.id }} (PDF)</strong>
      <div class="small muted">สร้างเมื่อ {{ lastExport.createdAt }}</div>
    </div>
    <BaseButton size="sm" variant="outline" icon="eye" @click="openPreview">เปิดดูไฟล์</BaseButton>
    <BaseButton
      v-if="!simulateNoIcs && info.hasCalendarEvents"
      size="sm"
      variant="secondary"
      icon="calendar"
      @click="downloadIcsFile(lastExport.data?.events)"
    >
      ดาวน์โหลดปฏิทิน (.ics)
    </BaseButton>
  </div>

  <ReportPreviewModal
    :open="previewOpen"
    title="ตัวอย่างเอกสารข้อมูลเกษตรกร"
    :conditions="`ข้อมูลส่วนบุคคลของ ${info.farmerName || user?.name || 'เกษตรกร'}`"
    :sections="selectedSectionLabels"
    :data="previewData"
    format="PDF"
    :creator="info.farmerName || user?.name || 'เกษตรกร'"
    :loading="previewLoading"
    :error="previewError"
    :downloading="generating"
    @close="previewOpen = false"
    @retry="openPreview"
    @download="onDownloadPdf"
  >
    <template v-if="previewData">
      <div v-if="previewData.requests.length > 0" class="stack">
        <strong>1. สรุปคำขอ</strong>
        <table class="tbl">
          <thead>
            <tr><th>รหัส</th><th>พืช</th><th>วันที่ยื่น</th><th>สถานะปัจจุบัน</th></tr>
          </thead>
          <tbody>
            <tr v-for="r in previewData.requests" :key="r.id">
              <td>{{ r.id }}</td><td>{{ r.crop }}</td><td>{{ r.date }}</td><td>{{ r.status }}</td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-if="previewData.docs.length > 0" class="stack">
        <strong>2. ความพร้อมเอกสาร</strong>
        <table class="tbl">
          <thead>
            <tr><th>รายการเอกสาร</th><th>สถานะครบ/ขาด</th></tr>
          </thead>
          <tbody>
            <tr v-for="d in previewData.docs" :key="d.name">
              <td>{{ d.name }}</td><td>{{ d.status }}</td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-if="previewData.certs.length > 0" class="stack">
        <strong>3. ประวัติใบรับรอง</strong>
        <table class="tbl">
          <thead>
            <tr><th>เลขใบรับรอง</th><th>วันออก</th><th>วันหมดอายุ</th><th>สถานะ</th></tr>
          </thead>
          <tbody>
            <tr v-for="c in previewData.certs" :key="c.no">
              <td>{{ c.no }}</td><td>{{ c.issued }}</td><td>{{ c.expire }}</td><td>{{ c.status }}</td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-if="previewData.plantLaws.length > 0" class="stack">
        <strong>4. ข้อมูลพันธุ์พืชและกฎหมายที่เกี่ยวข้อง</strong>
        <div v-for="p in previewData.plantLaws" :key="p.plantId" class="plant-law-block">
          <div><strong>{{ p.plantName }}</strong> (พันธุ์: {{ p.variety }} · {{ p.certType }})</div>
          <div v-if="!p.laws || p.laws.length === 0" class="small muted" style="padding-left: 16px;">
            ไม่มีกฎหมายที่เกี่ยวข้อง
          </div>
          <div v-else v-for="(law, idx) in p.laws" :key="law.lawCode" style="padding-left: 16px; margin-top: 6px;">
            <div class="small"><strong>{{ idx + 1 }}. {{ law.lawCode }}</strong> — {{ law.lawName }}</div>
            <ul class="small muted" style="margin: 4px 0 0 18px;">
              <li v-for="v in law.versions" :key="v.version">
                ฉบับที่ {{ v.version }}: {{ v.version === 1 ? `มีผลบังคับ ${v.date}` : `เปลี่ยนแปลง ${v.date}` }} — {{ v.summary }}
                <strong v-if="v.isCurrent">(ใช้บังคับปัจจุบัน)</strong>
              </li>
            </ul>
          </div>
        </div>
      </div>
    </template>
  </ReportPreviewModal>
</template>

<style scoped>
.plant-picker {
  background: #F7F8F3;
  padding: 12px;
  border-radius: 8px;
  margin-left: 24px;
}
.plant-law-block {
  border: 1px solid rgba(13, 50, 67, 0.12);
  border-radius: 8px;
  padding: 10px 12px;
}
</style>
