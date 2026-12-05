<script setup>
import { ref, computed, onMounted } from 'vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import { toast } from '@/shared/composables/useFeedback'
import { useSession } from '@/shared/auth/session'
import { FILTER_OPTIONS } from '../mocks/analyticsMock'
import { fetchExportHistory, generateReport } from '../services/analyticsApi'

const { user } = useSession()
const filters = ref({ period: '30d', area: 'all', certType: 'all' })
const sections = ref(['สรุปคำขอ', 'วิเคราะห์ SLA'])
const format = ref('PDF')
const history = ref([])
const generating = ref(false)
const reportStatus = ref('') // '' | 'generating' | 'success' | 'empty' | 'error'
const lastEntry = ref(null)
const simulateError = ref(false)

const sectionDefinitions = [
  { key: 'สรุปคำขอ', desc: 'ตัวเลข 3 ตัว (คำขอเข้า ค้างตรวจ อัตราอนุมัติ) + ตารางรายสัปดาห์' },
  { key: 'ภาระงานเจ้าหน้าที่', desc: 'ตารางต่อคน' },
  { key: 'วิเคราะห์ SLA', desc: 'ตาราง 4 ขั้นตอน (เป้าหมาย มัธยฐาน % เกิน)' },
  { key: 'ปัญหาที่พบบ่อย', desc: 'อันดับข้อไม่ผ่าน + เหตุผลปฏิเสธ' },
  { key: 'วิเคราะห์การค้นหา', desc: 'อันดับพืช/กฎหมาย + คำค้นที่ไม่พบผลลัพธ์' }
]

const selectedDescriptions = computed(() =>
  sectionDefinitions.filter(s => sections.value.includes(s.key))
)

async function loadHistory () {
  history.value = await fetchExportHistory()
}

onMounted(loadHistory)

function labelOf (list, value) {
  return list.find(i => i.value === value)?.label || value
}

async function onGenerate () {
  if (sections.value.length === 0 || generating.value) return
  generating.value = true
  reportStatus.value = 'generating'
  lastEntry.value = null
  try {
    if (simulateError.value) {
      reportStatus.value = 'error'
      toast('สร้างรายงานไม่สำเร็จ กรุณาลองใหม่อีกครั้ง', 'error')
      return
    }

    const filterSummary = [
      labelOf(FILTER_OPTIONS.periods, filters.value.period),
      labelOf(FILTER_OPTIONS.areas, filters.value.area),
      labelOf(FILTER_OPTIONS.certTypes, filters.value.certType)
    ].join(' · ')

    const res = await generateReport({
      filters: filters.value,
      filterSummary,
      sections: sections.value,
      format: format.value,
      createdBy: user.value?.name || 'ผู้ใช้งานระบบ'
    })

    if (!res.ok) {
      reportStatus.value = 'empty'
      toast('ไม่มีข้อมูลตามเงื่อนไขที่เลือก จึงไม่สร้างไฟล์รายงาน', 'error')
      return
    }
    reportStatus.value = 'success'
    lastEntry.value = res.entry
    toast(`สร้างรายงาน ${res.entry.format} (${res.entry.id}) สำเร็จ`, 'success')
    await loadHistory()
  } finally {
    generating.value = false
  }
}

function triggerBrowserDownload (filename, content, mimeType) {
  const blob = new Blob([content], { type: mimeType })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  document.body.appendChild(a)
  a.click()
  a.remove()
  URL.revokeObjectURL(url)
}

function downloadGenerated () {
  if (!lastEntry.value) return
  const entry = lastEntry.value
  const isPdf = entry.format === 'PDF'
  if (isPdf) {
    const html = `<!doctype html><html lang="th"><head><meta charset="utf-8"><title>${entry.id}</title></head><body style="font-family:sans-serif;padding:24px;"><h2>รายงานระบบรับรองพันธุ์พืช (${entry.id})</h2><p>เงื่อนไข: ${entry.filterSummary}</p><p>ส่วนข้อมูล: ${entry.sections.join(', ')}</p><hr><p>สร้างเมื่อ: ${entry.createdAt} โดย ${entry.createdBy}</p></body></html>`
    triggerBrowserDownload(`${entry.id}.html`, html, 'text/html;charset=utf-8')
    toast(`ดาวน์โหลดไฟล์ ${entry.id}.html ลงเครื่องแล้ว (เปิดพิมพ์เป็น PDF ได้ทันที)`, 'success')
  } else {
    const csvRows = [
      ['รหัสรายงาน', 'เงื่อนไข', 'ส่วนข้อมูล', 'วันที่สร้าง', 'ผู้สร้าง'],
      [entry.id, entry.filterSummary, entry.sections.join(' | '), entry.createdAt, entry.createdBy]
    ]
    const csv = '\uFEFF' + csvRows.map(r => r.map(v => `"${String(v).replace(/"/g, '""')}"`).join(',')).join('\n')
    triggerBrowserDownload(`${entry.id}.csv`, csv, 'text/csv;charset=utf-8')
    toast(`ดาวน์โหลดไฟล์ ${entry.id}.csv (เปิดใน Excel ได้ทันที) ลงเครื่องแล้ว`, 'success')
  }
}
</script>

<template>
  <PageHeader
    title="ส่งออกรายงาน"
    sub="กำหนดเงื่อนไข เลือกส่วนข้อมูล และส่งออกรายงานเป็น PDF หรือ Excel"
    :crumbs="[{ label: 'ระบบรายงานและสถิติ', to: { name: 'analytics.home' } }, { label: 'ส่งออกรายงาน' }]"
  />

  <DemoDataNotice />

  <div class="grid2">
    <div class="card stack">
      <div class="card-h">
        <h3>1 เลือกข้อมูล</h3>
      </div>

      <div class="grid3">
        <FormField label="ช่วงเวลา">
          <select v-model="filters.period" class="input">
            <option v-for="o in FILTER_OPTIONS.periods" :key="o.value" :value="o.value">{{ o.label }}</option>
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
          <label v-for="sec in sectionDefinitions" :key="sec.key" class="check">
            <input v-model="sections" type="checkbox" :value="sec.key">
            <span>{{ sec.key }}</span>
          </label>
        </div>
      </FormField>

      <FormField label="รูปแบบไฟล์">
        <div class="stack">
          <label class="check">
            <input v-model="format" type="radio" value="PDF">
            <span>เอกสาร PDF (.pdf)</span>
          </label>
          <label class="check">
            <input v-model="format" type="radio" value="Excel">
            <span>ตารางคำนวณ Excel (.xlsx)</span>
          </label>
          <label class="check muted small" style="margin-top: 8px;">
            <input v-model="simulateError" type="checkbox">
            <span>ทดสอบกรณีสร้างรายงานไม่สำเร็จ</span>
          </label>
        </div>
      </FormField>
    </div>

    <div class="card stack">
      <div class="card-h">
        <h3>2 ตัวอย่างรายงาน</h3>
        <span class="badge">{{ format }}</span>
      </div>

      <div class="preview-box stack">
        <div class="split">
          <strong>รายงานระบบรับรองพันธุ์พืช</strong>
          <span class="small muted">พ.ศ. 2569</span>
        </div>
        <div class="small muted">
          เงื่อนไข: {{ labelOf(FILTER_OPTIONS.periods, filters.period) }} · {{ labelOf(FILTER_OPTIONS.areas, filters.area) }} · {{ labelOf(FILTER_OPTIONS.certTypes, filters.certType) }}
        </div>
        <hr style="border: 0; border-top: 1px solid rgba(13, 50, 67, 0.12); margin: 4px 0;">
        <strong class="small">ส่วนข้อมูลที่จะแสดงในรายงาน</strong>
        <div v-if="selectedDescriptions.length === 0" class="small muted">
          กรุณาเลือกอย่างน้อย 1 ส่วนข้อมูล
        </div>
        <ul v-else class="preview-list small">
          <li v-for="s in selectedDescriptions" :key="s.key">
            <strong>{{ s.key }}:</strong> {{ s.desc }}
          </li>
        </ul>
      </div>

      <div class="form-foot toolbar">
        <BaseButton icon="file-text" :disabled="generating || sections.length === 0" @click="onGenerate">
          {{ generating ? 'กำลังสร้างรายงาน...' : 'ยืนยันการส่งออก' }}
        </BaseButton>
        <span v-if="reportStatus === 'generating'" class="badge warn">กำลังสร้าง...</span>
        <template v-else-if="reportStatus === 'success'">
          <span class="badge ok">สร้างรายงานสำเร็จ</span>
          <BaseButton size="sm" variant="secondary" icon="download" @click="downloadGenerated">
            ดาวน์โหลด ({{ lastEntry?.format }})
          </BaseButton>
        </template>
      </div>
    </div>
  </div>

  <div class="card stack" v-if="reportStatus === 'empty' || reportStatus === 'error'">

    <InfoBanner
      v-if="reportStatus === 'empty'"
      tone="warn"
      title="ไม่มีข้อมูลตามเงื่อนไขที่เลือก"
      text="ระบบไม่สร้างไฟล์รายงานและไม่บันทึกลงประวัติ"
    />
    <InfoBanner
      v-else-if="reportStatus === 'error'"
      tone="err"
      title="สร้างรายงานไม่สำเร็จ"
      text="เกิดข้อผิดพลาดระหว่างสร้างไฟล์ ระบบไม่ได้บันทึกประวัติ กรุณาลองใหม่อีกครั้ง"
    />
  </div>

  <div class="card">
    <div class="card-h"><h3>ประวัติการส่งออกล่าสุด</h3></div>
    <StateBlock v-if="history.length === 0" kind="empty" title="ยังไม่มีประวัติการส่งออก" />
    <div v-else class="tbl-wrap">
      <table class="tbl">
        <thead>
          <tr><th>รหัส</th><th>วันเวลา</th><th>รูปแบบ</th><th>เงื่อนไข</th><th>ส่วนข้อมูล</th></tr>
        </thead>
        <tbody>
          <tr v-for="h in history" :key="h.id">
            <td><strong>{{ h.id }}</strong></td>
            <td class="small">{{ h.createdAt }}</td>
            <td><span class="badge">{{ h.format }}</span></td>
            <td class="small">{{ h.filterSummary }}</td>
            <td class="small">{{ h.sections.join(', ') }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<style scoped>
.preview-box {
  background: #F7F8F3;
  border: 1px solid #d9dfd3;
  border-radius: 8px;
  padding: 12px 16px;
}
.preview-list { margin: 6px 0 0; padding-left: 18px; }
.preview-list li + li { margin-top: 4px; }
</style>
