<script setup>
import { ref, computed, onMounted } from 'vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import { toast } from '@/shared/composables/useFeedback'
import { useSession } from '@/shared/auth/session'
import { fetchFarmerExportInfo } from '../services/analyticsApi'

const { user } = useSession()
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
  plantGuide: false,
  lawSummary: false
})

const simulateNoIcs = ref(false)
const simulateEmptyCert = ref(false)

const showPreview = ref(false)
function downloadFarmerFile (format = 'html') {
  const filename = format === 'csv' ? 'farmer-export-2569.csv' : 'farmer-export-2569.html'
  let content = ''
  let mime = 'text/html;charset=utf-8'
  if (format === 'csv') {
    const rows = [
      ['หมวดข้อมูล', 'รายละเอียด', 'สถานะ/วันที่'],
      ...mockRequests.map(r => ['สรุปคำขอ', `${r.id} - ${r.crop}`, `${r.status} (${r.date})`]),
      ...mockDocs.map(d => ['ความพร้อมเอกสาร', d.name, d.ok ? 'ครบ' : 'ขาด'])
    ]
    content = '\uFEFF' + rows.map(r => r.map(v => `"${String(v).replace(/"/g, '""')}"`).join(',')).join('\n')
    mime = 'text/csv;charset=utf-8'
  } else {
    content = `<!doctype html><html lang="th"><head><meta charset="utf-8"><title>ข้อมูลของฉัน</title></head><body style="font-family:sans-serif;padding:24px;"><h2>เอกสารสรุปข้อมูลสำหรับเกษตรกร</h2><p>ผู้ขอ: ${info.value.farmerName || user.value?.name || 'เกษตรกร'}</p><hr><h3>สรุปคำขอ</h3><ul>${mockRequests.map(r => `<li>${r.id} - ${r.crop} (${r.status})</li>`).join('')}</ul></body></html>`
  }
  const blob = new Blob([content], { type: mime })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  document.body.appendChild(a)
  a.click()
  a.remove()
  URL.revokeObjectURL(url)
  toast(`ดาวน์โหลดไฟล์ ${filename} ลงเครื่องเรียบร้อยแล้ว`, 'success')
}
const lastExport = ref(null)

// ข้อมูลตัวอย่างในเอกสาร (mock) ตรงกับคอลัมน์ใน previewSections
const mockRequests = [
  { id: 'REQ-2569-014', crop: 'ข้าวหอมมะลิ 105', date: '12/09/2569', status: 'อยู่ระหว่างตรวจ' },
  { id: 'REQ-2569-009', crop: 'ลำไยอีดอ', date: '03/08/2569', status: 'อนุมัติแล้ว' }
]
const mockDocs = [
  { name: 'สำเนาบัตรประชาชน', ok: true },
  { name: 'แผนผังแปลงปลูก (พิกัด GPS)', ok: false },
  { name: 'เอกสารแหล่งที่มาเมล็ดพันธุ์', ok: true }
]
const mockCerts = [
  { no: 'CERT-2568-0031', issued: '15/01/2568', expire: '14/01/2571', status: 'ใช้งานอยู่' }
]

onMounted(async () => {
  info.value = await fetchFarmerExportInfo()
})

const farmerDisplayName = computed(() => user.value?.name || info.value.farmerName || 'เกษตรกร')

const effectiveCertCount = computed(() => (simulateEmptyCert.value ? 0 : info.value.certificatesCount))

const hasIcs = computed(() => !(simulateNoIcs.value || !info.value.hasCalendarEvents))

const fileName = computed(() => {
  const d = new Date()
  const y = d.getFullYear() + 543
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `ข้อมูลของฉัน-${y}-${m}-${day}.pdf`
})

const previewSections = computed(() => {
  const list = []
  if (selected.value.requestsSummary) {
    list.push({
      key: 'requestsSummary',
      title: 'สรุปคำขอ',
      columns: 'รหัส, พืช, วันที่ยื่น, สถานะปัจจุบัน',
      empty: info.value.requestsCount === 0
    })
  }
  if (selected.value.docReadiness) {
    list.push({
      key: 'docReadiness',
      title: 'ความพร้อมเอกสาร',
      columns: 'รายการเอกสาร, สถานะครบ/ขาด',
      empty: false
    })
  }
  if (selected.value.certHistory) {
    list.push({
      key: 'certHistory',
      title: 'ประวัติใบรับรอง',
      columns: 'เลขใบรับรอง, วันออก, วันหมดอายุ, สถานะ',
      empty: effectiveCertCount.value === 0
    })
  }
  return list
})

function exportPdf () {
  if (previewSections.value.length === 0) {
    toast('กรุณาเลือกข้อมูลอย่างน้อย 1 ส่วนก่อนดาวน์โหลด PDF', 'error')
    return
  }
  if (previewSections.value.every(s => s.empty)) {
    toast('ส่วนที่เลือกไม่มีข้อมูล จึงไม่สร้างไฟล์', 'error')
    return
  }
  lastExport.value = {
    name: fileName.value,
    sections: previewSections.value.filter(s => !s.empty).map(s => s.title),
    ics: hasIcs.value,
    at: new Date().toLocaleString('th-TH')
  }
  toast(
    hasIcs.value
      ? 'สร้างไฟล์เรียบร้อย (พร้อมไฟล์ปฏิทิน)'
      : 'สร้างไฟล์เรียบร้อย (ไม่มีไฟล์ปฏิทิน)',
    hasIcs.value ? 'success' : 'info'
  )
}

function openPreview () {
  if (previewSections.value.length === 0) {
    toast('กรุณาเลือกข้อมูลอย่างน้อย 1 ส่วนก่อนดูตัวอย่าง', 'error')
    return
  }
  showPreview.value = true
}
</script>

<template>
  <PageHeader
    title="ส่งออกข้อมูลของฉัน"
    :sub="`ข้อมูลส่วนบุคคลของ ${farmerDisplayName}`"
    :crumbs="[{ label: 'ระบบรายงานและสถิติ' }, { label: 'ส่งออกข้อมูลของฉัน' }]"
  />

  <DemoDataNotice />

  <InfoBanner
    tone="info"
    title="ข้อมูลเฉพาะบัญชีที่เข้าสู่ระบบ"
    :text="`ระบบจะส่งออกเฉพาะข้อมูลคำขอ เอกสาร และใบรับรองของ ${farmerDisplayName} เท่านั้น`"
  />

  <div class="card stack">
    <div class="card-h"><h3>เลือกข้อมูลที่ต้องการส่งออก (PDF)</h3></div>

    <label class="check">
      <input v-model="selected.requestsSummary" type="checkbox">
      <span>สรุปคำขอ ({{ info.requestsCount }} รายการ)</span>
    </label>

    <label class="check">
      <input v-model="selected.docReadiness" type="checkbox">
      <span>ความพร้อมเอกสาร (พร้อม {{ info.docsReadyPct }}%)</span>
    </label>

    <label class="check">
      <input v-model="selected.certHistory" type="checkbox">
      <span>ประวัติใบรับรอง ({{ effectiveCertCount }} ฉบับ)</span>
    </label>

    <div class="preview-box">
      <strong class="small">สิ่งที่จะอยู่ในไฟล์</strong>
      <div v-if="previewSections.length === 0" class="small muted">
        ยังไม่ได้เลือกส่วนข้อมูล
      </div>
      <ul v-else class="preview-list small">
        <li v-for="sec in previewSections" :key="sec.key">
          <strong>{{ sec.title }}:</strong>
          <span v-if="sec.empty" class="err-text">ไม่มีข้อมูลในส่วนนี้ จะไม่ใส่ในไฟล์</span>
          <span v-else>{{ sec.columns }}</span>
        </li>
      </ul>
    </div>

    <div class="stack muted small">
      <label class="check">
        <input v-model="simulateNoIcs" type="checkbox">
        <span>ทดสอบกรณีระบบปฏิทินไม่ตอบ</span>
      </label>
      <label class="check">
        <input v-model="simulateEmptyCert" type="checkbox">
        <span>ทดสอบกรณีประวัติใบรับรองไม่มีข้อมูล</span>
      </label>
    </div>

    <div>
      <div class="btn-row">
        <BaseButton icon="file-text" @click="exportPdf">ดาวน์โหลด PDF</BaseButton>
        <BaseButton icon="eye" @click="openPreview">ดูตัวอย่างเอกสาร</BaseButton>
      </div>
      <div class="small muted" style="margin-top: 6px;">
        จะแนบไฟล์ปฏิทิน (.ics) ให้ด้วยเมื่อมีกำหนดการ
      </div>
    </div>
  </div>

  <div v-if="lastExport" class="card stack">
    <div class="card-h"><h3>ไฟล์ที่สร้างล่าสุด</h3></div>
    <div class="small">
      <strong>{{ lastExport.name }}</strong> · {{ lastExport.at }}<br>
      ส่วนที่รวม: {{ lastExport.sections.join(', ') }}<br>
      ไฟล์ปฏิทิน (.ics):
      {{ lastExport.ics ? 'แนบแล้ว' : 'ไม่มี (ไม่มีกำหนดการหรือระบบปฏิทินไม่ตอบ)' }}
    </div>
    <div>
      <BaseButton icon="eye" @click="showPreview = true">เปิดดูไฟล์</BaseButton>
    </div>
  </div>

  <div v-if="showPreview" class="overlay" @click.self="showPreview = false">
    <div class="paper">
      <div class="paper-bar">
        <strong>ตัวอย่างเอกสาร (ข้อมูลสาธิต)</strong>
        <BaseButton @click="showPreview = false">ปิด</BaseButton>
      </div>

      <h2>ข้อมูลของ {{ farmerDisplayName }}</h2>
      <div class="small muted">สร้างเมื่อ {{ new Date().toLocaleDateString('th-TH') }}</div>

      <section v-if="selected.requestsSummary">
        <h3>สรุปคำขอ</h3>
        <p v-if="info.requestsCount === 0" class="err-text">ไม่มีข้อมูลในส่วนนี้</p>
        <table v-else class="tbl">
          <thead>
            <tr><th>รหัส</th><th>พืช</th><th>วันที่ยื่น</th><th>สถานะ</th></tr>
          </thead>
          <tbody>
            <tr v-for="r in mockRequests" :key="r.id">
              <td>{{ r.id }}</td>
              <td>{{ r.crop }}</td>
              <td>{{ r.date }}</td>
              <td>{{ r.status }}</td>
            </tr>
          </tbody>
        </table>
      </section>

      <section v-if="selected.docReadiness">
        <h3>ความพร้อมเอกสาร</h3>
        <table class="tbl">
          <thead>
            <tr><th>เอกสาร</th><th>สถานะ</th></tr>
          </thead>
          <tbody>
            <tr v-for="d in mockDocs" :key="d.name">
              <td>{{ d.name }}</td>
              <td>{{ d.ok ? 'ครบ' : 'ขาด' }}</td>
            </tr>
          </tbody>
        </table>
      </section>

      <section v-if="selected.certHistory">
        <h3>ประวัติใบรับรอง</h3>
        <p v-if="effectiveCertCount === 0" class="err-text">ไม่มีข้อมูลในส่วนนี้</p>
        <table v-else class="tbl">
          <thead>
            <tr><th>เลขใบรับรอง</th><th>วันออก</th><th>วันหมดอายุ</th><th>สถานะ</th></tr>
          </thead>
          <tbody>
            <tr v-for="c in mockCerts" :key="c.no">
              <td>{{ c.no }}</td>
              <td>{{ c.issued }}</td>
              <td>{{ c.expire }}</td>
              <td>{{ c.status }}</td>
            </tr>
          </tbody>
        </table>
      </section>

      <div class="small muted foot">
        เอกสารนี้สร้างโดยระบบสารสนเทศสิทธิพันธุ์พืช เพื่อใช้อ้างอิงเท่านั้น
        · ไฟล์ปฏิทิน (.ics): {{ hasIcs ? 'แนบ' : 'ไม่มี' }}
      </div>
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
.err-text { color: #b91c1c; font-weight: 600; }

.btn-row { display: flex; gap: 8px; flex-wrap: wrap; }

.overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, .45);
  display: flex;
  justify-content: center;
  align-items: flex-start;
  overflow: auto;
  padding: 24px;
  z-index: 50;
}
.paper {
  background: #fff;
  width: 794px;
  max-width: 100%;
  min-height: 600px;
  padding: 32px 40px;
  border-radius: 4px;
  box-shadow: 0 4px 24px rgba(0, 0, 0, .25);
}
.paper-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}
.paper section { margin-top: 20px; }
.tbl { width: 100%; border-collapse: collapse; margin-top: 6px; }
.tbl th, .tbl td {
  border: 1px solid #d9dfd3;
  padding: 6px 10px;
  text-align: left;
}
.tbl th { background: #F7F8F3; }
.foot { margin-top: 32px; border-top: 1px solid #d9dfd3; padding-top: 8px; }
</style>