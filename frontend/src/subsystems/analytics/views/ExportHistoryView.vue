<script setup>
import { ref, computed, onMounted } from 'vue'
import { RouterLink } from 'vue-router'
import PageHeader from '@/shared/ui/PageHeader.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import { toast, confirmDialog } from '@/shared/composables/useFeedback'
import { useSession } from '@/shared/auth/session'
import { fetchExportHistory, reExportReport } from '../services/analyticsApi'

const { user } = useSession()
const history = ref([])
const loading = ref(false)
const formatFilter = ref('all')
const searchText = ref('')
const previewItem = ref(null)

function downloadHistoryItem (item) {
  const isPdf = item.format === 'PDF'
  const filename = `${item.id}.${isPdf ? 'html' : 'csv'}`
  const content = isPdf
    ? `<!doctype html><html lang="th"><head><meta charset="utf-8"><title>${item.id}</title></head><body style="font-family:sans-serif;padding:24px;"><h2>รายงาน ${item.id}</h2><p>เงื่อนไข: ${item.filterSummary}</p><p>ส่วนข้อมูล: ${item.sections.join(', ')}</p><p>สร้างเมื่อ: ${item.createdAt}</p></body></html>`
    : `\uFEFF"รหัสรายงาน","เงื่อนไข","ส่วนข้อมูล","วันที่สร้าง"\n"${item.id}","${item.filterSummary}","${item.sections.join(' | ')}","${item.createdAt}"`
  const blob = new Blob([content], { type: isPdf ? 'text/html;charset=utf-8' : 'text/csv;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  document.body.appendChild(a)
  a.click()
  a.remove()
  URL.revokeObjectURL(url)
  toast(`ดาวน์โหลดไฟล์ ${filename} ลงเครื่องแล้ว`, 'success')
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
  try {
    history.value = await fetchExportHistory()
  } finally {
    loading.value = false
  }
}

onMounted(load)

const lastReExport = ref(null)

async function onReExport (item) {
  const ok = await confirmDialog({
    title: 'ยืนยันการสร้างรายงานซ้ำ',
    message: `ต้องการสร้างรายงาน ${item.format} ซ้ำจากเงื่อนไข "${item.filterSummary}" (ส่วนข้อมูล: ${item.sections.join(', ')}) หรือไม่?`,
    confirmText: 'สร้างรายงานซ้ำ',
    cancelText: 'ยกเลิก'
  })
  if (!ok) return

  const res = await reExportReport(item.id, user.value?.name || 'ผู้ใช้งานระบบ')
  if (res.ok) {
    lastReExport.value = res.entry
    toast(`สร้างรายงานซ้ำ (${res.entry.format}) สำเร็จ: ${res.entry.id}`, 'success')
    await load()
  }
}
</script>

<template>
  <PageHeader
    title="ประวัติการส่งออกและสร้างรายงานซ้ำ"
    sub="ดูเงื่อนไขการส่งออกเดิมและสั่งสร้างรายงานซ้ำได้ทันที (การสร้างรายงานซ้ำจะคำนวณช่วงเวลาเช่น 30 วันที่ผ่านมาใหม่ ณ วันที่กด)"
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
    <BaseButton size="sm" variant="secondary" icon="download" @click="toast(`กำลังดาวน์โหลด ${lastReExport.id}`, 'success')">
      ดาวน์โหลด ({{ lastReExport.format }})
    </BaseButton>
  </div>

  <StateBlock v-if="loading" kind="loading" title="กำลังโหลดประวัติการส่งออก..." />

  <div v-else class="card">
    <StateBlock
      v-if="history.length === 0"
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
                <BaseButton size="sm" variant="outline" icon="eye" @click="previewItem = h">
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

  <div v-if="previewItem" class="modal-backdrop" @click.self="previewItem = null">
    <div class="card modal-card stack">
      <div class="card-h">
        <h3>ตัวอย่างไฟล์รายงาน: {{ previewItem.id }}</h3>
        <button type="button" class="btn btn-outline btn-sm" @click="previewItem = null">ปิด</button>
      </div>
      <div class="small muted">เงื่อนไข: {{ previewItem.filterSummary }} · รูปแบบ: {{ previewItem.format }}</div>
      <div class="preview-box stack">
        <strong>ส่วนข้อมูลที่รวมอยู่ในไฟล์:</strong>
        <ul class="small">
          <li v-for="sec in previewItem.sections" :key="sec">{{ sec }}</li>
        </ul>
      </div>
      <div class="form-foot toolbar">
        <BaseButton size="sm" icon="download" @click="downloadHistoryItem(previewItem)">ดาวน์โหลดลงเครื่อง</BaseButton>
      </div>
    </div>
  </div>
</template>
