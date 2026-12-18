<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import { toast } from '@/shared/composables/useFeedback'
import { useSession } from '@/shared/auth/session'
import { FILTER_OPTIONS } from '../mocks/analyticsMock'
import { fetchSlaAnalysis, updateSlaTarget } from '../services/analyticsApi'

const { user } = useSession()
const filters = ref({ period: '30d', area: 'all', certType: 'all' })
const loading = ref(false)
const loadError = ref('')
const sla = ref({ sufficient: true, steps: [], auditLogs: [] })

async function load () {
  loading.value = true
  loadError.value = ''
  try {
    const res = await fetchSlaAnalysis(filters.value)
    sla.value = {
      ...res,
      steps: (res.steps || []).map(s => ({
        ...s,
        initialTargetDays: s.initialTargetDays ?? s.targetDays
      })),
      auditLogs: res.auditLogs || []
    }
  } catch (e) {
    loadError.value = e?.message || 'ไม่สามารถโหลดข้อมูล SLA ได้'
  } finally {
    loading.value = false
  }
}

async function saveSlaTarget (step) {
  const res = await updateSlaTarget({
    period: filters.value.period === 'empty' ? '30d' : filters.value.period,
    stepName: step.step,
    nextTargetDays: step.targetDays,
    by: user.value?.name || 'เจ้าหน้าที่'
  })
  if (res.ok) {
    toast('ok', `บันทึกเป้าหมายปัจจุบันของ "${step.step}" เป็น ${step.targetDays} วันแล้ว (เป้าหมายตั้งต้น ${step.initialTargetDays} วันยังคงถูกล็อกไว้)`)
    await load()
  }
}

onMounted(load)
watch(filters, load, { deep: true })

const totalMedianDays = computed(() => {
  const sum = (sla.value?.steps || []).reduce((acc, s) => acc + (s.medianDays || 0), 0)
  return sum ? sum.toFixed(1) : '–'
})

const avgOverSlaPct = computed(() => {
  const list = sla.value?.steps || []
  if (!list.length) return '–'
  const avg = list.reduce((acc, s) => acc + (s.overTargetPct || 0), 0) / list.length
  return `${Math.round(avg)}%`
})

const slowestStep = computed(() => {
  const list = sla.value?.steps || []
  if (!list.length) return null
  return [...list].sort((a, b) => b.medianDays - a.medianDays)[0]
})

const maxSlaDays = computed(() => {
  const list = sla.value?.steps || []
  return Math.max(1, ...list.map(s => Math.max(s.medianDays || 0, s.targetDays || 0)))
})

const sortedStepsByOver = computed(() => {
  return [...(sla.value?.steps || [])].sort((a, b) => (b.overTargetPct || 0) - (a.overTargetPct || 0))
})
</script>

<template>
  <PageHeader
    title="วิเคราะห์ SLA"
    sub="เวลามัธยฐานของแต่ละขั้นตอนและสัดส่วนคำขอที่เกินเป้าหมาย"
    :crumbs="[{ label: 'ระบบรายงานและสถิติ', to: { name: 'analytics.home' } }, { label: 'วิเคราะห์ SLA' }]"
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

  <StateBlock v-if="loading" kind="loading" title="กำลังวิเคราะห์ข้อมูล SLA..." />

  <StateBlock v-else-if="loadError" kind="error" title="โหลดข้อมูล SLA ไม่สำเร็จ" :sub="loadError">
    <template #actions>
      <BaseButton size="sm" @click="load">ลองใหม่</BaseButton>
    </template>
  </StateBlock>

  <InfoBanner
    v-else-if="!sla.sufficient"
    tone="warn"
    title="ข้อมูลไม่เพียงพอสำหรับการวิเคราะห์ SLA"
    text="จำนวนคำขอในช่วงเวลาที่เลือกต่ำกว่าเกณฑ์ขั้นต่ำ จึงไม่แสดงตัวเลขสถิติ"
  />

  <template v-else>
    <InfoBanner
      tone="info"
      title="วิธีอ่านค่า SLA แบบเข้าใจง่าย"
      text="เวลามัธยฐาน คือเวลาของคำขอที่อยู่ตรงกลาง (ครึ่งหนึ่งเสร็จเร็วกว่านี้ อีกครึ่งช้ากว่านี้) · เป้าหมายตั้งต้นถูกล็อกไว้เพื่ออ้างอิง ส่วนเป้าหมายปัจจุบันสามารถปรับให้เหมาะกับปริมาณงานจริงได้"
    />

    <div class="grid3">
      <div class="card statcard">
        <div class="muted small">มัธยฐานทั้งกระบวนการ</div>
        <div class="big">{{ totalMedianDays }} วัน</div>
        <div class="small muted">รวมทุกขั้นตอนหลัก</div>
      </div>
      <div class="card statcard">
        <div class="muted small">คำขอเกิน SLA (เฉลี่ย)</div>
        <div class="big">{{ avgOverSlaPct }}</div>
        <div class="small muted">สัดส่วนคำขอที่ใช้เวลาเกินเป้าหมาย</div>
      </div>
      <div class="card statcard">
        <div class="muted small">ขั้นตอนที่ใช้เวลานานที่สุด</div>
        <div class="big">{{ slowestStep ? `${slowestStep.medianDays} วัน` : '–' }}</div>
        <div class="small muted">{{ slowestStep?.step || '–' }}</div>
      </div>
    </div>

    <div class="card">
      <div class="card-h">
        <div>
          <h3>เวลามัธยฐานแต่ละขั้นตอน เทียบ SLA</h3>
          <div class="small muted">แถบสีเข้มคือเวลามัธยฐานจริง เทียบกับเป้าหมาย SLA (วัน)</div>
        </div>
      </div>
      <div class="stack">
        <div v-for="s in sla.steps" :key="s.step" class="sla-bar-row">
          <div class="small sla-bar-label">{{ s.step }}</div>
          <div class="sla-bar-track">
            <div
              class="sla-bar-fill"
              :class="s.medianDays > s.targetDays ? 'over' : 'ok'"
              :style="{ width: `${(s.medianDays / maxSlaDays) * 100}%` }"
            >
              <span>{{ s.medianDays }} วัน</span>
            </div>
          </div>
          <div class="small muted sla-target">เป้า {{ s.targetDays }} วัน</div>
        </div>
      </div>
    </div>

    <div class="card">
      <div class="card-h">
        <div>
          <h3>ขั้นตอนที่ต้องติดตาม · เรียงตามอัตราเกิน SLA ↓</h3>
          <div class="small muted">สถานะตัดสินจากเวลามัธยฐานเทียบกับเป้าหมาย (บางขั้นตอนอาจมีคำขอเกินเป้าหมายบางส่วน แต่ค่ามัธยฐานยังอยู่ในเกณฑ์)</div>
        </div>
      </div>
      <div class="tbl-wrap">
        <table class="tbl">
          <thead>
            <tr>
              <th>ขั้นตอน</th>
              <th>เป้าหมายตั้งต้น (ล็อก)</th>
              <th>เป้าหมายปัจจุบัน (วัน)</th>
              <th>เวลามัธยฐาน (วัน)</th>
              <th>เกินเป้าหมาย (%)</th>
              <th>สถานะ</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="s in sortedStepsByOver" :key="s.step">
              <td>{{ s.step }}</td>
              <td class="muted">{{ s.initialTargetDays }} วัน 🔒</td>
              <td>
                <div class="toolbar">
                  <input v-model.number="s.targetDays" type="number" min="1" max="90" class="input" style="width: 72px; padding: 4px 8px;">
                  <button type="button" class="btn btn-outline btn-sm" @click="saveSlaTarget(s)">บันทึก</button>
                </div>
              </td>
              <td><strong>{{ s.medianDays }}</strong></td>
              <td>{{ s.overTargetPct }}%</td>
              <td>
                <span
                  class="badge"
                  :class="s.medianDays > s.targetDays ? 'err' : 'ok'"
                  :style="s.medianDays > s.targetDays ? 'font-weight: 700;' : ''"
                >
                  {{ s.medianDays > s.targetDays ? '⚠ เกินเป้าหมาย' : 'ตามเกณฑ์' }}
                </span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <div class="small muted" style="margin-top: 8px;">
        เกณฑ์สถานะ: เกินเป้าหมาย = เวลามัธยฐาน มากกว่า เป้าหมาย · ตามเกณฑ์ = เวลามัธยฐาน น้อยกว่าหรือเท่ากับ เป้าหมาย
      </div>
    </div>

    <div v-if="sla.auditLogs?.length > 0" class="card">
      <div class="card-h">
        <h3>ประวัติการปรับเป้าหมาย SLA</h3>
      </div>
      <div class="tbl-wrap">
        <table class="tbl">
          <thead>
            <tr>
              <th>ขั้นตอน</th>
              <th>เดิม → ใหม่</th>
              <th>เป้าหมายตั้งต้น (ล็อก)</th>
              <th>ผู้แก้ไข</th>
              <th>วันเวลา</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="log in sla.auditLogs" :key="log.id">
              <td>{{ log.step }}</td>
              <td>{{ log.fromDays }} → <strong>{{ log.toDays }} วัน</strong></td>
              <td class="muted">{{ log.initialLockedDays }} วัน 🔒</td>
              <td>{{ log.by }}</td>
              <td class="small muted">{{ log.at }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </template>
</template>

<style scoped>
.sla-bar-row { display: flex; align-items: center; gap: 12px; }
.sla-bar-label { width: 180px; flex-shrink: 0; }
.sla-bar-track { flex: 1; background: rgba(13, 50, 67, 0.08); border-radius: 6px; overflow: hidden; }
.sla-bar-fill {
  min-width: 48px;
  padding: 4px 10px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 600;
  color: #fff;
}
.sla-bar-fill.ok { background: #0D3243; }
.sla-bar-fill.over { background: #b91c1c; }
.sla-target { width: 88px; text-align: right; flex-shrink: 0; }
</style>
