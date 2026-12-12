<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { RouterLink } from 'vue-router'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import { toast } from '@/shared/composables/useFeedback'
import { FILTER_OPTIONS } from '../mocks/analyticsMock'
import {
  fetchDashboard,
  fetchPriorityQueue,
  fetchPoolTasks,
  claimPoolTask as apiClaimPoolTask,
  createHelpRequest as apiCreateHelpRequest,
  respondHelpRequest as apiRespondHelpRequest
} from '../services/analyticsApi'
import { useSession } from '@/shared/auth/session'

const { user, can } = useSession()
const isAdmin = computed(() => can('analytics.template'))

const filters = ref({ period: '30d', area: 'all', certType: 'all', granularity: 'weekly' })
const loading = ref(false)
const loadError = ref('')
const data = ref(null)
const priorityQueue = ref([])

const poolTasks = ref([])
const helpRequests = ref([])

const delegateTarget = ref({})
const officerOptions = ['สมชาย ใจดี', 'วิภาดา รักงาน', 'กิตติพงษ์ สุขใจ', 'นภาวรรณ ศรีสุข']

async function claimPoolTask (task) {
  const res = await apiClaimPoolTask(task.id, user.value?.name || 'เจ้าหน้าที่ปัจจุบัน')
  if (res.ok) {
    toast('ok', `รับงาน ${task.id} เรียบร้อยแล้ว`)
    const pool = await fetchPoolTasks()
    poolTasks.value = pool.poolTasks
  }
}

async function sendHelpRequest (task) {
  const target = delegateTarget.value[task.id]
  if (!target) return
  const res = await apiCreateHelpRequest({
    reqId: task.id,
    crop: task.crop,
    fromOfficer: user.value?.name || 'เจ้าหน้าที่ปัจจุบัน',
    toOfficer: target
  })
  if (res.ok) {
    delegateTarget.value[task.id] = ''
    toast('ok', `ส่งคำขอช่วยงานไปยัง ${target} แล้ว`)
    const pool = await fetchPoolTasks()
    helpRequests.value = pool.helpRequests
  }
}

async function respondHelp (req, decision) {
  const res = await apiRespondHelpRequest(req.id, decision)
  if (res.ok) {
    toast(decision === 'ยินยอม' ? 'ok' : 'warn', `บันทึกการตอบรับ: ${decision}`)
    const pool = await fetchPoolTasks()
    helpRequests.value = pool.helpRequests
  }
}

async function load () {
  loading.value = true
  loadError.value = ''
  try {
    const [dash, queue, pool] = await Promise.all([
      fetchDashboard(filters.value),
      fetchPriorityQueue({ area: filters.value.area }),
      fetchPoolTasks()
    ])
    data.value = dash
    priorityQueue.value = queue || []
    poolTasks.value = pool.poolTasks || []
    helpRequests.value = pool.helpRequests || []
  } catch (e) {
    loadError.value = e?.message || 'ไม่สามารถโหลดข้อมูล Dashboard ได้'
  } finally {
    loading.value = false
  }
}

onMounted(load)
watch(filters, load, { deep: true })

const approvalRate = computed(() => {
  const s = data.value?.summary
  if (!s || !s.decided) return '–'
  return `${Math.round((s.approved / s.decided) * 100)}%`
})

const approvalDiff = computed(() => {
  const s = data.value?.summary
  if (!s || !s.decided || !s.decidedPrev) return { text: '–', cls: 'muted' }
  const cur = (s.approved / s.decided) * 100
  const prev = (s.approvedPrev / s.decidedPrev) * 100
  const diff = Math.round(cur - prev)
  const arrow = diff >= 0 ? '↑' : '↓'
  return {
    text: `${arrow} ${Math.abs(diff)}% เทียบช่วงก่อนหน้า`,
    cls: diff >= 0 ? 'trend-good' : 'trend-bad'
  }
})

function formatDiff (cur, prev, lowerIsBetter = false) {
  if (!prev) return { text: '–', cls: 'muted' }
  const diff = Math.round(((cur - prev) / prev) * 100)
  const arrow = diff >= 0 ? '↑' : '↓'
  const isGood = lowerIsBetter ? diff <= 0 : diff >= 0
  return {
    text: `${arrow} ${Math.abs(diff)}% เทียบช่วงก่อนหน้า`,
    cls: isGood ? 'trend-good' : 'trend-bad'
  }
}

const activeChartSeries = computed(() => data.value?.weeklyRequests || [])

const maxWeekly = computed(() => {
  const list = activeChartSeries.value
  return Math.max(1, ...list.map(i => Math.max(i.incoming, i.approved)))
})

const maxAge = computed(() => {
  const list = data.value?.pendingByAge || []
  return Math.max(1, ...list.map(i => i.count))
})

const visibleWorkload = computed(() => {
  const list = data.value?.officerWorkload || []
  if (isAdmin.value) return list
  const myName = user.value?.name
  const mine = list.filter(o => o.name === myName)
  return mine.length > 0 ? mine : list.slice(0, 1).map(o => ({ ...o, name: myName || o.name }))
})
const maxWorkload = computed(() => {
  const list = visibleWorkload.value
  return Math.max(1, ...list.map(o => o.assigned + o.completed))
})

const rejectedCount = computed(() => {
  const s = data.value?.summary
  if (!s) return 0
  return Math.max(0, (s.decided || 0) - (s.approved || 0))
})

const topPriorityQueue = computed(() => {
  return [...priorityQueue.value].sort((a, b) => b.score - a.score).slice(0, 5)
})
</script>

<template>
  <PageHeader
    title="Dashboard ภาระงานคำขอ"
    sub="ภาพรวมคำขอรับรอง ภาระงานเจ้าหน้าที่ และแนวโน้มรายสัปดาห์"
    :crumbs="[{ label: 'ระบบรายงานและสถิติ' }, { label: 'Dashboard ภาระงาน' }]"
  />

  <DemoDataNotice />

  <div class="card">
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
  </div>

  <StateBlock v-if="loading" kind="loading" title="กำลังโหลดข้อมูลภาระงาน..." />

  <StateBlock v-else-if="loadError" kind="error" title="โหลดข้อมูลไม่สำเร็จ" :sub="loadError">
    <template #actions>
      <BaseButton size="sm" @click="load">ลองใหม่</BaseButton>
    </template>
  </StateBlock>

  <StateBlock
    v-else-if="!data"
    kind="empty"
    title="ไม่พบข้อมูลในช่วงเวลาที่เลือก"
    sub="ลองเปลี่ยนช่วงเวลา พื้นที่ หรือประเภทใบรับรองใหม่อีกครั้ง"
  />

  <template v-else>
    <div class="kpi-grid5">
      <div class="card statcard">
        <div class="muted small">คำขอเข้าใหม่</div>
        <div class="big">{{ data.summary.incoming }}</div>
        <div class="small" :class="formatDiff(data.summary.incoming, data.summary.incomingPrev).cls">
          {{ formatDiff(data.summary.incoming, data.summary.incomingPrev).text }}
        </div>
      </div>
      <div class="card statcard">
        <div class="muted small">อนุมัติแล้ว</div>
        <div class="big">{{ data.summary.approved }}</div>
        <div class="small" :class="formatDiff(data.summary.approved, data.summary.approvedPrev).cls">
          {{ formatDiff(data.summary.approved, data.summary.approvedPrev).text }}
        </div>
      </div>
      <div class="card statcard">
        <div class="muted small">ปฏิเสธ</div>
        <div class="big">{{ rejectedCount }}</div>
        <div class="small muted">จากที่ตัดสิน {{ data.summary.decided }} รายการ</div>
      </div>
      <div class="card statcard">
        <div class="muted small">ค้างตรวจ</div>
        <div class="big">{{ data.summary.pending }}</div>
        <div class="small" :class="formatDiff(data.summary.pending, data.summary.pendingPrev, true).cls">
          {{ formatDiff(data.summary.pending, data.summary.pendingPrev, true).text }}
        </div>
      </div>
      <div class="card statcard">
        <div class="muted small">อัตราอนุมัติ</div>
        <div class="big">{{ approvalRate }}</div>
        <div class="small" :class="approvalDiff.cls">{{ approvalDiff.text }}</div>
      </div>
    </div>

    <div class="grid3">
      <div class="card">
        <div class="card-h">
          <h3>คำขอเข้าเทียบกับที่ตัดสิน</h3>
          <div class="toolbar">
            <div class="tabs">
              <button
                v-for="g in FILTER_OPTIONS.granularities"
                :key="g.value"
                type="button"
                class="tab"
                :class="{ active: filters.granularity === g.value }"
                @click="filters.granularity = g.value"
              >
                {{ g.label }}
              </button>
            </div>
          </div>
        </div>
        <div class="legend-row small" style="margin-bottom: 8px;">
          <span class="legend-item"><i class="legend-dot navy" /> คำขอเข้า</span>
          <span class="legend-item"><i class="legend-dot sage" /> อนุมัติ</span>
        </div>
        <div class="stack">
          <div v-for="w in activeChartSeries" :key="w.label" class="bar-row">
            <div class="small bar-label">{{ w.label }}</div>
            <div class="bar-tracks">
              <div class="bar-fill navy" :style="{ width: `${(w.incoming / maxWeekly) * 100}%` }">
                <span>{{ w.incoming }}</span>
              </div>
              <div class="bar-fill sage" :style="{ width: `${(w.approved / maxWeekly) * 100}%` }">
                <span>{{ w.approved }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div class="card">
        <div class="card-h">
          <h3>คำขอค้างตามช่วงอายุ</h3>
          <span class="small muted">จำนวนคำขอ</span>
        </div>
        <div class="stack">
          <div v-for="a in data.pendingByAge" :key="a.label" class="bar-row">
            <div class="small bar-label">{{ a.label }}</div>
            <div class="bar-tracks">
              <div class="bar-fill olive" :style="{ width: `${(a.count / maxAge) * 100}%` }">
                <span>{{ a.count }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div class="card">
        <div class="card-h">
          <h3>{{ isAdmin ? 'ภาระงานแยกตามเจ้าหน้าที่' : 'ภาระงานของฉัน' }}</h3>
          <span class="small muted">ค้าง / เสร็จ</span>
        </div>
        <div class="stack">
          <div v-for="o in visibleWorkload" :key="o.name" class="bar-row">
            <div class="small bar-label">{{ isAdmin ? o.name : 'งานของฉัน' }}</div>
            <div class="bar-tracks">
              <div class="bar-fill navy" :style="{ width: `${((o.assigned + o.completed) / maxWorkload) * 100}%` }">
                <span>{{ o.assigned }} ค้าง · {{ o.completed }} เสร็จ ({{ o.avgDays }} วัน)</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div class="card">
      <div class="card-h">
        <h3>คิวเร่งด่วนที่ควรตรวจสอบก่อน · เรียงตามคะแนน ↓</h3>
        <RouterLink :to="{ name: 'analytics.priority' }" class="btn btn-outline btn-sm">ดูทั้งหมด →</RouterLink>
      </div>
      <div class="tbl-wrap">
        <table class="tbl">
          <thead>
            <tr>
              <th>รหัสคำขอ</th>
              <th>ผู้ยื่น / พันธุ์พืช</th>
              <th>พื้นที่</th>
              <th>ค้าง (วัน)</th>
              <th>คะแนนเร่งด่วน</th>
              <th>ประเภท</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="q in topPriorityQueue" :key="q.id">
              <td><strong>{{ q.id }}</strong></td>
              <td>
                <div>{{ q.plant }}</div>
                <div class="small muted">{{ q.applicant }}</div>
              </td>
              <td>{{ q.area }}</td>
              <td>{{ q.submittedDaysAgo }} วัน</td>
              <td><span class="badge" :class="q.score >= 85 ? 'err' : 'warn'">{{ q.score }}</span></td>
              <td>{{ q.certType }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <div class="grid2">
      <div class="card">
        <div class="card-h">
          <h3>กองงานส่วนกลาง (ดร็อปไว้ตรงกลาง)</h3>
          <span class="small muted">กดรับงานเพื่อแสดงชื่อผู้รับผิดชอบ</span>
        </div>
        <div class="tbl-wrap">
          <table class="tbl">
            <thead>
              <tr>
                <th>รหัส / พันธุ์พืช</th>
                <th>พื้นที่</th>
                <th>ผู้รับงาน</th>
                <th>จัดการ / ขอช่วยงาน</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="t in poolTasks" :key="t.id">
                <td>
                  <strong>{{ t.id }}</strong>
                  <div class="small muted">{{ t.crop }}</div>
                </td>
                <td>{{ t.area }}</td>
                <td>
                  <span v-if="t.assignedTo" class="badge ok">{{ t.assignedTo }}</span>
                  <span v-else class="badge warn">รอรับงาน</span>
                </td>
                <td>
                  <button v-if="!t.assignedTo" type="button" class="btn btn-primary btn-sm" @click="claimPoolTask(t)">
                    กดรับงาน
                  </button>
                  <div v-else class="toolbar">
                    <select v-model="delegateTarget[t.id]" class="input" style="max-width: 140px; padding: 4px 8px; font-size: 12px;">
                      <option value="">ส่งให้คนอื่นช่วย...</option>
                      <option v-for="o in officerOptions" :key="o" :value="o">{{ o }}</option>
                    </select>
                    <button type="button" class="btn btn-outline btn-sm" :disabled="!delegateTarget[t.id]" @click="sendHelpRequest(t)">
                      ส่งคำขอ
                    </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <div class="card">
        <div class="card-h">
          <h3>คำขอช่วยงานระหว่างเจ้าหน้าที่</h3>
          <span class="small muted">ยินยอมหรือปฏิเสธได้</span>
        </div>
        <div class="tbl-wrap">
          <table class="tbl">
            <thead>
              <tr>
                <th>คำขอ</th>
                <th>ผู้ขอ → ผู้รับ</th>
                <th>สถานะ</th>
                <th>ตอบรับ</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="r in helpRequests" :key="r.id">
                <td>
                  <strong>{{ r.reqId }}</strong>
                  <div class="small muted">{{ r.crop }}</div>
                </td>
                <td class="small">{{ r.fromOfficer }} → {{ r.toOfficer }}</td>
                <td>
                  <span class="badge" :class="r.status === 'ยินยอม' ? 'ok' : r.status === 'ปฏิเสธ' ? 'err' : 'warn'">
                    {{ r.status }}
                  </span>
                </td>
                <td>
                  <div v-if="r.status === 'รอตอบรับ'" class="toolbar">
                    <button type="button" class="btn btn-primary btn-sm" @click="respondHelp(r, 'ยินยอม')">ยินยอม</button>
                    <button type="button" class="btn btn-danger btn-sm" @click="respondHelp(r, 'ปฏิเสธ')">ปฏิเสธ</button>
                  </div>
                  <span v-else class="small muted">ตอบรับแล้ว</span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>
  </template>
</template>

<style scoped>
.kpi-grid5 {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 16px;
}
@media (max-width: 1100px) {
  .kpi-grid5 { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
.bar-row { display: flex; align-items: center; gap: 12px; }
.bar-label { width: 96px; flex-shrink: 0; }
.bar-tracks { flex: 1; display: flex; flex-direction: column; gap: 4px; }
.bar-fill {
  min-width: 28px;
  padding: 2px 8px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 600;
  color: #fff;
}
.bar-fill.navy { background: #0D3243; }
.bar-fill.sage { background: #8EBD9D; color: #0D3243; }
.bar-fill.olive { background: #B4BD62; color: #0D3243; }
.legend-row { display: flex; align-items: center; gap: 12px; }
.legend-item { display: inline-flex; align-items: center; gap: 6px; }
.legend-dot { width: 10px; height: 10px; border-radius: 3px; display: inline-block; }
.legend-dot.navy { background: #0D3243; }
.legend-dot.sage { background: #8EBD9D; }
.trend-good { color: #15803d; font-weight: 600; }
.trend-bad { color: #b91c1c; font-weight: 600; }
</style>
