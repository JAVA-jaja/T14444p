<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import { toast } from '@/shared/composables/useFeedback'
import { FILTER_OPTIONS } from '../mocks/analyticsMock'
import { fetchSearchAnalytics, createContentImprovement } from '../services/analyticsApi'

const router = useRouter()
const period = ref('30d')
const granularity = ref('weekly')
const activeTab = ref('plants')
const loading = ref(false)
const loadError = ref('')
const analytics = ref({ sufficient: true, topPlants: [], topLaws: [], trend: [], zeroResultQueries: [] })

async function load () {
  loading.value = true
  loadError.value = ''
  try {
    analytics.value = await fetchSearchAnalytics({ period: period.value, granularity: granularity.value })
  } catch (e) {
    loadError.value = e?.message || 'ไม่สามารถโหลดสถิติการค้นหาได้'
  } finally {
    loading.value = false
  }
}

onMounted(load)
watch([period, granularity], load)

async function sendToImprovement (z) {
  const res = await createContentImprovement({
    sourceType: 'U10-04',
    sourceKey: z.id || z.query,
    title: `เพิ่มคำสำคัญและเนื้อหาสำหรับ "${z.query}"`,
    targetLink: '/platform/9',
    targetLabel: 'ระบบคลังกฎหมายและมาตรฐาน'
  })
  if (!res.ok && res.reason === 'DUPLICATE') {
    toast('info', 'มีรายการปรับปรุงคำค้นนี้อยู่แล้ว กำลังพาไปดูรายการ')
  } else {
    toast('ok', `ส่งคำค้น "${z.query}" ไปยังรายการปรับปรุงเนื้อหาแล้ว`)
  }
  router.push({ name: 'analytics.improvements' })
}

const maxTrend = computed(() => Math.max(1, ...(analytics.value.trend || []).map(t => t.searches)))

const totalSearches = computed(() => (analytics.value.trend || []).reduce((acc, t) => acc + (t.searches || 0), 0))
const zeroResultTotal = computed(() => (analytics.value.zeroResultQueries || []).reduce((acc, z) => acc + (z.count || 0), 0))
const foundRate = computed(() => {
  if (!totalSearches.value) return '–'
  const pct = Math.max(0, Math.min(100, Math.round(((totalSearches.value - zeroResultTotal.value) / totalSearches.value) * 100)))
  return `${pct}%`
})
const topKeyword = computed(() => analytics.value.topPlants?.[0]?.name || '–')
const plantSearchTotal = computed(() => (analytics.value.topPlants || []).reduce((acc, p) => acc + (p.count || 0), 0))
const lawSearchTotal = computed(() => (analytics.value.topLaws || []).reduce((acc, l) => acc + (l.count || 0), 0))
</script>

<template>
  <PageHeader
    title="วิเคราะห์การค้นหา"
    sub="สถิติพืช กฎหมาย แนวโน้มการค้นหา และคำค้นที่ไม่พบผลลัพธ์"
    :crumbs="[{ label: 'ระบบรายงานและสถิติ', to: { name: 'analytics.home' } }, { label: 'วิเคราะห์การค้นหา' }]"
  />

  <DemoDataNotice />

  <div class="card">
    <div class="grid2">
      <FormField label="ช่วงเวลา">
        <select v-model="period" class="input">
          <option v-for="o in FILTER_OPTIONS.periods" :key="o.value" :value="o.value">{{ o.label }}</option>
        </select>
      </FormField>
      <FormField label="รอบเวลา (ระดับการสรุป)">
        <select v-model="granularity" class="input">
          <option v-for="o in FILTER_OPTIONS.granularities" :key="o.value" :value="o.value">{{ o.label }}</option>
        </select>
      </FormField>
    </div>
  </div>

  <StateBlock v-if="loading" kind="loading" title="กำลังโหลดสถิติการค้นหา..." />

  <StateBlock v-else-if="loadError" kind="error" title="โหลดข้อมูลไม่สำเร็จ" :sub="loadError">
    <template #actions>
      <BaseButton size="sm" @click="load">ลองใหม่</BaseButton>
    </template>
  </StateBlock>

  <InfoBanner
    v-else-if="!analytics.sufficient"
    tone="warn"
    title="ตัวอย่างข้อมูลไม่เพียงพอ"
    text="จำนวนการค้นหาในช่วงเวลาที่เลือกต่ำกว่าเกณฑ์ขั้นต่ำ ไม่สามารถแสดงสถิติได้"
  />

  <template v-else>
    <div class="kpi-grid4">
      <div class="card statcard">
        <div class="muted small">การค้นหาทั้งหมด</div>
        <div class="big">{{ totalSearches }}</div>
        <div class="small muted">ในช่วงเวลาที่เลือก</div>
      </div>
      <div class="card statcard">
        <div class="muted small">คำค้นยอดนิยม</div>
        <div class="big" style="font-size: 20px;">{{ topKeyword }}</div>
        <div class="small muted">{{ analytics.topPlants?.[0]?.count || 0 }} ครั้ง</div>
      </div>
      <div class="card statcard">
        <div class="muted small">ไม่พบผลลัพธ์</div>
        <div class="big">{{ zeroResultTotal }}</div>
        <div class="small muted">{{ analytics.zeroResultQueries.length }} คำค้น</div>
      </div>
      <div class="card statcard">
        <div class="muted small">พบผลลัพธ์</div>
        <div class="big">{{ foundRate }}</div>
        <div class="small muted">อัตราการค้นหาที่พบข้อมูล</div>
      </div>
    </div>

    <div class="grid2">
      <div class="card">
        <div class="card-h">
          <h3>แนวโน้มการค้นหา ({{ FILTER_OPTIONS.granularities.find(g => g.value === granularity)?.label }})</h3>
        </div>
        <div class="stack">
          <div v-for="t in analytics.trend" :key="t.label" class="trend-row">
            <div class="small trend-label">{{ t.label }}</div>
            <div class="trend-track">
              <div class="trend-fill" :style="{ width: `${(t.searches / maxTrend) * 100}%` }">
                <span>{{ t.searches }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div class="card">
        <div class="card-h"><h3>ประเภทเนื้อหาและคำค้นที่ไม่พบผลลัพธ์</h3></div>
        <div class="stack">
          <div class="kv">
            <span>ค้นหาพันธุ์พืช</span>
            <strong>{{ plantSearchTotal }} ครั้ง</strong>
          </div>
          <div class="kv">
            <span>ค้นหากฎหมายและมาตรฐาน</span>
            <strong>{{ lawSearchTotal }} ครั้ง</strong>
          </div>
          <div class="kv">
            <span>คำค้นที่ไม่พบผลลัพธ์</span>
            <strong>{{ zeroResultTotal }} ครั้ง</strong>
          </div>
        </div>
      </div>
    </div>

    <div class="card">
      <div class="card-h">
        <h3>คำค้นยอดนิยม · เรียงตามจำนวนครั้ง ↓</h3>
        <div class="tabs">
          <button type="button" class="tab" :class="{ active: activeTab === 'plants' }" @click="activeTab = 'plants'">
            พันธุ์พืชยอดนิยม
          </button>
          <button type="button" class="tab" :class="{ active: activeTab === 'laws' }" @click="activeTab = 'laws'">
            กฎหมายยอดนิยม
          </button>
          <button type="button" class="tab" :class="{ active: activeTab === 'zero' }" @click="activeTab = 'zero'">
            ไม่พบผลลัพธ์
          </button>
        </div>
      </div>

      <div v-if="activeTab === 'plants'" class="tbl-wrap">
        <table class="tbl">
          <thead>
            <tr><th>อันดับ</th><th>ชื่อพืช</th><th>จำนวนครั้ง</th></tr>
          </thead>
          <tbody>
            <tr v-for="(p, i) in analytics.topPlants" :key="p.name">
              <td>{{ i + 1 }}</td>
              <td>{{ p.name }}</td>
              <td><strong>{{ p.count }}</strong></td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-else-if="activeTab === 'laws'" class="tbl-wrap">
        <table class="tbl">
          <thead>
            <tr><th>อันดับ</th><th>ชื่อกฎหมาย / มาตรฐาน</th><th>จำนวนครั้ง</th></tr>
          </thead>
          <tbody>
            <tr v-for="(l, i) in analytics.topLaws" :key="l.name">
              <td>{{ i + 1 }}</td>
              <td>{{ l.name }}</td>
              <td><strong>{{ l.count }}</strong></td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-else class="tbl-wrap">
        <table class="tbl">
          <thead>
            <tr><th>คำค้น</th><th>จำนวนครั้ง</th><th>ล่าสุด</th><th>จัดการ</th></tr>
          </thead>
          <tbody>
            <tr v-for="z in analytics.zeroResultQueries" :key="z.id || z.query">
              <td>{{ z.query }}</td>
              <td><span class="badge warn">{{ z.count }}</span></td>
              <td class="small muted">{{ z.lastSearched || z.lastSeen }}</td>
              <td>
                <BaseButton size="sm" variant="outline" icon="plus" @click="sendToImprovement(z)">
                  ส่งไปปรับปรุงเนื้อหา
                </BaseButton>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </template>
</template>

<style scoped>
.kpi-grid4 {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}
@media (max-width: 1000px) {
  .kpi-grid4 { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
.trend-row { display: flex; align-items: center; gap: 12px; }
.trend-label { width: 88px; flex-shrink: 0; }
.trend-track { flex: 1; background: rgba(13, 50, 67, 0.08); border-radius: 6px; overflow: hidden; }
.trend-fill {
  min-width: 32px;
  background: #0D3243;
  color: #fff;
  padding: 4px 10px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 600;
}
.tbl td, .tbl th { white-space: normal; word-break: break-word; }
</style>
