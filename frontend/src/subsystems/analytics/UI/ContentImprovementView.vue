<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import PageHeader from '@/shared/ui/PageHeader.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import { toast } from '@/shared/composables/useFeedback'
import { useSession } from '@/shared/auth/session'
import { COMMON_ISSUES_MOCK, SEARCH_ANALYTICS_MOCK } from '../mocks/analyticsMock'
import {
  fetchContentImprovements,
  createContentImprovement,
  updateImprovementStatus
} from '../services/analyticsApi'

const router = useRouter()
const { user } = useSession()
const improvements = ref([])
const statusFilter = ref('all')
const statuses = ['ใหม่', 'กำลังทำ', 'รอตรวจสอบ', 'เสร็จ', 'ไม่ดำเนินการ']
const editingItem = ref(null)
const editDraft = ref({ targetCategory: 'คู่มือเกษตรกร', oldText: '', newText: '', reviewer: 'หัวหน้ากลุ่มมาตรฐาน' })

function openEditor (item) {
  editingItem.value = item
  editDraft.value = {
    targetCategory: item.targetCategory || 'คู่มือเกษตรกร',
    oldText: item.oldText || 'ข้อความเดิมในระบบ (ยังไม่มีคำอธิบายเพิ่มเติม)',
    newText: item.newText || item.title,
    reviewer: item.reviewer || 'หัวหน้ากลุ่มมาตรฐาน'
  }
}

async function saveDraftAndAdvance (nextStatus) {
  if (!editingItem.value) return
  if (!editDraft.value.newText.trim()) {
    toast('err', 'กรุณาระบุเนื้อหาที่ปรับปรุงใหม่ก่อนบันทึก')
    return
  }
  if (nextStatus === 'เสร็จ' && editingItem.value.status !== 'รอตรวจสอบ') {
    toast('warn', 'กรุณาส่งตรวจสอบก่อนอนุมัติเผยแพร่')
    return
  }
  await updateImprovementStatus(
    editingItem.value.id,
    nextStatus,
    user.value?.name || 'ผู้ดูแลระบบ',
    {
      targetCategory: editDraft.value.targetCategory,
      oldText: editDraft.value.oldText,
      newText: editDraft.value.newText,
      reviewer: editDraft.value.reviewer
    }
  )
  toast('ok', `บันทึกและอัปเดตสถานะ ${editingItem.value.id} เป็น "${nextStatus}" แล้ว`)
  editingItem.value = null
  await load()
}

const statusCounts = computed(() => ({
  total: improvements.value.length,
  new: improvements.value.filter(i => i.status === 'ใหม่').length,
  inProgress: improvements.value.filter(i => i.status === 'กำลังทำ').length,
  done: improvements.value.filter(i => i.status === 'เสร็จ').length,
  wontDo: improvements.value.filter(i => i.status === 'ไม่ดำเนินการ').length
}))

const filteredImprovements = computed(() => {
  if (statusFilter.value === 'all') return improvements.value
  return improvements.value.filter(i => i.status === statusFilter.value)
})

const issuesFromU1009 = COMMON_ISSUES_MOCK.failedChecklistItems
const zeroQueriesFromU1004 = SEARCH_ANALYTICS_MOCK['30d'].zeroResultQueries

async function load () {
  improvements.value = await fetchContentImprovements()
}

onMounted(load)

async function createFromSource (sourceType, sourceKey, title) {
  const res = await createContentImprovement({
    sourceType,
    sourceKey,
    title,
    by: user.value?.name || 'ผู้ดูแลระบบ'
  })
  if (!res.ok && res.reason === 'DUPLICATE') {
    toast('err', 'มีรายการปรับปรุงสำหรับหัวข้อนี้อยู่แล้ว (ป้องกันรายการซ้ำ)')
    return
  }
  toast('ok', 'สร้างรายการปรับปรุงเนื้อหาเรียบร้อยแล้ว')
  await load()
}

async function onChangeStatus (item, nextStatus) {
  await updateImprovementStatus(item.id, nextStatus, user.value?.name || 'ผู้ดูแลระบบ')
  toast('ok', `อัปเดตสถานะ ${item.id} เป็น "${nextStatus}" แล้ว`)
  await load()
}

function sourceLabel (sourceType) {
  if (sourceType === 'U10-09') return 'จากหน้าวิเคราะห์ปัญหาที่พบบ่อย'
  if (sourceType === 'U10-04') return 'จากหน้าวิเคราะห์การค้นหา'
  return sourceType
}

function findExisting (sourceType, sourceKey) {
  return improvements.value.find(i => i.sourceType === sourceType && i.sourceKey === sourceKey)
}

function scrollToImprovement (id) {
  const el = document.getElementById(`imp-${id}`)
  if (el) el.scrollIntoView({ behavior: 'smooth', block: 'center' })
}
function statusClass (st) {
  if (st === 'เสร็จ') return 'ok'
  if (st === 'กำลังทำ') return 'warn'
  if (st === 'ไม่ดำเนินการ') return 'err'
  return ''
}
</script>

<template>
  <PageHeader
    title="จัดการรายการปรับปรุงเนื้อหา"
    sub="นำปัญหาที่พบบ่อยและคำค้นที่ไม่พบผลลัพธ์มาสร้างและติดตามการปรับปรุง"
    :crumbs="[{ label: 'ระบบรายงานและสถิติ', to: { name: 'analytics.home' } }, { label: 'รายการปรับปรุงเนื้อหา' }]"
  />

  <DemoDataNotice />

  <InfoBanner
    tone="info"
    title="ขั้นตอนการปรับปรุงเนื้อหา"
    text="1) เลือกประเด็นจากปัญหาที่พบบ่อยหรือคำค้นที่ไม่พบ → 2) เปิดร่างเพื่อแก้ไขเนื้อหาจริง → 3) ส่งให้ผู้ตรวจสอบ → 4) อนุมัติเผยแพร่ลงระบบ"
  />

  <div class="kpi-grid5">
    <div class="card statcard">
      <div class="muted small">รายการทั้งหมด</div>
      <div class="big">{{ statusCounts.total }}</div>
    </div>
    <div class="card statcard">
      <div class="muted small">ใหม่</div>
      <div class="big">{{ statusCounts.new }}</div>
    </div>
    <div class="card statcard">
      <div class="muted small">กำลังดำเนินการ</div>
      <div class="big">{{ statusCounts.inProgress }}</div>
    </div>
    <div class="card statcard">
      <div class="muted small">เสร็จสิ้น</div>
      <div class="big">{{ statusCounts.done }}</div>
    </div>
    <div class="card statcard">
      <div class="muted small">ไม่ดำเนินการ</div>
      <div class="big">{{ statusCounts.wontDo }}</div>
    </div>
  </div>

  <div class="grid2">
    <div class="card">
      <div class="card-h"><h3>ปัญหาที่พบบ่อย</h3></div>
      <div class="stack">
        <div v-for="iss in issuesFromU1009" :key="iss.id" class="source-row">
          <div>
            <div>{{ iss.item }}</div>
            <div class="small muted">{{ iss.plant }} · {{ iss.count }} ครั้ง</div>
          </div>
          <BaseButton
            v-if="findExisting('U10-09', iss.id)"
            size="sm"
            variant="outline"
            icon="eye"
            @click="scrollToImprovement(findExisting('U10-09', iss.id).id)"
          >
            ดูรายการ
          </BaseButton>
          <BaseButton v-else size="sm" icon="plus" @click="createFromSource('U10-09', iss.id, `ปรับปรุงคำแนะนำ: ${iss.item}`)">
            สร้างรายการปรับปรุง
          </BaseButton>
        </div>
      </div>
    </div>

    <div class="card">
      <div class="card-h"><h3>คำค้นที่ไม่พบผลลัพธ์</h3></div>
      <div class="stack">
        <div v-for="q in zeroQueriesFromU1004" :key="q.id" class="source-row">
          <div>
            <div>"{{ q.query }}"</div>
            <div class="small muted">ค้นหา {{ q.count }} ครั้ง</div>
          </div>
          <BaseButton
            v-if="findExisting('U10-04', q.id)"
            size="sm"
            variant="outline"
            icon="eye"
            @click="scrollToImprovement(findExisting('U10-04', q.id).id)"
          >
            ดูรายการ
          </BaseButton>
          <BaseButton v-else size="sm" icon="plus" @click="createFromSource('U10-04', q.id, `เพิ่มเนื้อหา/คำสำคัญ: ${q.query}`)">
            สร้างรายการปรับปรุง
          </BaseButton>
        </div>
      </div>
    </div>
  </div>

  <div class="card">
    <div class="card-h"><h3>รายการปรับปรุงเนื้อหาทั้งหมด</h3></div>
    <div class="tbl-wrap">
      <table class="tbl">
        <thead>
          <tr>
            <th>รหัส / ที่มา</th>
            <th>หัวข้อปรับปรุง</th>
            <th>ลิงก์แก้ไข</th>
            <th>สถานะ</th>
            <th>ประวัติการเปลี่ยนสถานะ</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in improvements" :id="`imp-${item.id}`" :key="item.id">
            <td>
              <strong>{{ item.id }}</strong>
              <div class="small muted">{{ sourceLabel(item.sourceType) }}</div>
              <button type="button" class="btn btn-outline btn-sm" style="margin-top: 6px;" @click="openEditor(item)">
                แก้ไขเนื้อหา / ส่งตรวจ
              </button>
            </td>
            <td>{{ item.title }}</td>
            <td>
              <BaseButton size="sm" variant="outline" icon="external-link" @click="router.push(item.targetLink)">
                {{ item.targetLabel }}
              </BaseButton>
            </td>
            <td>
              <select
                :value="item.status"
                class="input"
                @change="onChangeStatus(item, $event.target.value)"
              >
                <option v-for="st in statuses" :key="st" :value="st">{{ st }}</option>
              </select>
              <div class="small" style="margin-top: 4px;">
                <span class="badge" :class="statusClass(item.status)">{{ item.status }}</span>
              </div>
            </td>
            <td>
              <ul class="history-list">
                <li v-for="(h, idx) in item.history" :key="idx">
                  <strong>{{ h.status }}</strong> · {{ h.at }} ({{ h.by }})
                </li>
              </ul>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>

  <div v-if="editingItem" class="modal-backdrop" @click.self="editingItem = null">
    <div class="card modal-card stack" style="max-width: 620px; width: 100%;">
      <div class="card-h">
        <h3>แก้ไขและส่งตรวจเนื้อหา: {{ editingItem.id }}</h3>
        <button type="button" class="btn btn-outline btn-sm" @click="editingItem = null">ปิด</button>
      </div>
      <div class="small muted">หัวข้อ: {{ editingItem.title }}</div>
      <div>
        <label class="small"><strong>หมวดหมู่ปลายทาง</strong></label>
        <select v-model="editDraft.targetCategory" class="input">
          <option value="คู่มือเกษตรกร">คู่มือเกษตรกร</option>
          <option value="กฎหมายและมาตรฐาน">กฎหมายและมาตรฐาน</option>
          <option value="คำถามที่พบบ่อย (FAQ)">คำถามที่พบบ่อย (FAQ)</option>
        </select>
      </div>
      <div>
        <label class="small"><strong>เนื้อหาเดิม</strong></label>
        <textarea v-model="editDraft.oldText" rows="2" class="input" readonly style="opacity: 0.75;" />
      </div>
      <div>
        <label class="small"><strong>เนื้อหาที่ปรับปรุงใหม่ *</strong></label>
        <textarea v-model="editDraft.newText" rows="3" class="input" placeholder="ระบุข้อความใหม่ที่จะเผยแพร่..." />
      </div>
      <div>
        <label class="small"><strong>ผู้ตรวจสอบ</strong></label>
        <input v-model="editDraft.reviewer" type="text" class="input">
      </div>
      <div class="form-foot toolbar">
        <BaseButton size="sm" variant="secondary" @click="saveDraftAndAdvance('กำลังทำ')">บันทึกร่าง</BaseButton>
        <BaseButton size="sm" @click="saveDraftAndAdvance('รอตรวจสอบ')">ส่งตรวจสอบ</BaseButton>
        <BaseButton size="sm" variant="primary" @click="saveDraftAndAdvance('เสร็จ')">อนุมัติเผยแพร่</BaseButton>
      </div>
    </div>
  </div>
</template>

<style scoped>
.source-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid #ecefe6;
}
.history-list { margin: 0; padding-left: 16px; font-size: 12px; }
.kpi-grid5 {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 16px;
}
@media (max-width: 1100px) {
  .kpi-grid5 { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
</style>
