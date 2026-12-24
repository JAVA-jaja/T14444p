<script setup>
/* หน้าหลัก of the Administrator (agreed in Phase 2): requirement counts by state, requirements still missing
   documents or legal references, and the latest published versions with their effective dates.
   On top: requirements whose cited law changed in ระบบคลังกฎหมายและมาตรฐาน after they were published. */
import { onMounted, ref } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import DemoDataNotice from '@/subsystems/plant-activity/components/PlantDataNotice.vue'
import StateBadge from '@/subsystems/plant-activity/components/StateBadge.vue'
import { plantAdminApi } from '@/subsystems/plant-activity/services/plantCheckApi'
import { useSession } from '@/shared/auth/session'
import { useDetailQuery } from '@/shared/composables/useDetailQuery'
import { fmtD } from '@/shared/utils/format'

const { user } = useSession()
const { link: openReq } = useDetailQuery('req')
const data = ref(null)
const error = ref('')
async function load () {
  error.value = ''; data.value = null
  try { data.value = await plantAdminApi.summary() } catch (e) { error.value = e.message || 'ไม่สามารถโหลดข้อมูลได้' }
}
onMounted(load)

const STATS = [
  ['total', 'ข้อกำหนดทั้งหมด', 'list-checks', ''],
  ['active', 'ใช้ตรวจสอบอยู่', 'check-circle', 'b-ok'],
  ['scheduled', 'เผยแพร่แล้ว · รอวันมีผล', 'clock', 'b-olive'],
  ['ended', 'สิ้นสุดการใช้แล้ว', 'x', 'b-err'],
  ['unpublished', 'ยังไม่เคยเผยแพร่', 'minus-circle', 'b-neu'],
  ['withDraft', 'มีร่างรอเผยแพร่', 'pencil', 'b-warn']
]
const statValue = k => (k === 'total' ? data.value.total : data.value.counts[k])
const LINKS = [
  ['plant.requirements', 'จัดการข้อกำหนด', 'list-checks'], ['plant.relations', 'ความสัมพันธ์พืชและกิจกรรม', 'link'],
  ['plant.documents', 'เอกสารที่จำเป็น', 'file-text'], ['plant.references', 'แหล่งอ้างอิงกฎหมาย', 'scale'],
  ['plant.versions', 'เวอร์ชันและวันที่มีผล', 'git-branch'], ['plant.publish', 'เผยแพร่เวอร์ชันใหม่', 'check-square']
]
</script>

<template>
  <PageHeader title="ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม" :sub="`สวัสดี ${user.name} · ภาพรวมข้อกำหนดที่ใช้ตรวจสอบกิจกรรมของเกษตรกร`" :crumbs="[{ label: 'หน้าหลัก' }]">
    <template #actions><BaseButton icon="plus" :to="{ name: 'plant.requirement-form' }">เพิ่มข้อกำหนด</BaseButton></template>
  </PageHeader>
  <DemoDataNotice />

  <StateBlock v-if="error" kind="error" title="ไม่สามารถโหลดภาพรวมได้" :message="error"><BaseButton icon="refresh" @click="load">ลองอีกครั้ง</BaseButton></StateBlock>
  <StateBlock v-else-if="!data" kind="loading" title="กำลังโหลด…" />
  <template v-else>
    <section v-if="data.lawChanged?.length" class="card pa-law" aria-labelledby="h-pa-law">
      <div class="row"><h2 id="h-pa-law"><AppIcon name="alert-circle" :size="18" /> กฎหมายที่อ้างอิงมีการเปลี่ยนแปลง</h2><span class="spacer" /><span class="badge b-err">{{ data.lawChanged.length }} ข้อกำหนด</span></div>
      <p class="cap t2">กฎหมายเหล่านี้มีฉบับใหม่หรือถูกยกเลิกในคลังกฎหมาย หลังจากเผยแพร่ข้อกำหนด ควรตรวจว่าข้อกำหนดยังถูกต้องหรือไม่</p>
      <ul class="pa-law-list">
        <li v-for="r in data.lawChanged" :key="r.id">
          <RouterLink :to="openReq(r.id)"><strong>{{ r.code }} · {{ r.title }}</strong></RouterLink>
          <ul class="cap"><li v-for="a in r.lawAlerts" :key="a.lawId">{{ a.lawId }} {{ a.lawName }} — {{ a.message }}</li></ul>
        </li>
      </ul>
    </section>

    <section aria-labelledby="h-pa-stats">
      <h2 id="h-pa-stats" class="sr">จำนวนข้อกำหนดแยกตามสถานะ</h2>
      <div class="grid3 pa-stats">
        <RouterLink v-for="[k, label, icon, badge] in STATS" :key="k" class="card tight statcard pa-stat"
                    :to="k === 'withDraft' ? { name: 'plant.publish' } : { name: 'plant.requirements', query: k === 'total' ? {} : { state: k } }">
          <span class="n">{{ statValue(k) }}</span>
          <div class="stack" style="gap:4px">
            <span v-if="badge" :class="['badge', badge]">{{ label }}</span><strong v-else>{{ label }}</strong>
            <span class="cap t2"><AppIcon :name="icon" :size="14" /> ดูรายการ</span>
          </div>
        </RouterLink>
      </div>
    </section>

    <div class="split">
      <section class="card" aria-labelledby="h-pa-missing">
        <div class="row"><h2 id="h-pa-missing">ข้อกำหนดที่ยังไม่มีเอกสารหรือแหล่งอ้างอิง</h2><span class="spacer" /><span class="badge b-warn">{{ data.missing.length }} รายการ</span></div>
        <p class="cap t2">ดูจากฉบับที่กำลังทำงานอยู่ (ร่าง ถ้ามี) · เกษตรกรจะเห็นข้อความว่าไม่มีข้อมูลเมื่อข้อกำหนดขาดส่วนนี้</p>
        <StateBlock v-if="!data.missing.length" title="ข้อกำหนดทุกรายการมีเอกสารและแหล่งอ้างอิงแล้ว" />
        <div v-else class="tbl-wrap cards">
          <table class="tbl cards">
            <thead><tr><th>ข้อกำหนด</th><th>สถานะ</th><th>ยังขาด</th><th>การดำเนินการ</th></tr></thead>
            <tbody>
              <tr v-for="r in data.missing" :key="r.id">
                <td class="name" data-label="ข้อกำหนด">{{ r.code }} · {{ r.title }}</td>
                <td data-label="สถานะ"><StateBadge kind="requirement" :value="r.state" /></td>
                <td data-label="ยังขาด"><div class="tags"><span v-if="!r.documentCount" class="tag">เอกสาร</span><span v-if="!r.referenceCount" class="tag">แหล่งอ้างอิง</span></div></td>
                <td>
                  <div class="row" style="gap:4px;flex-wrap:nowrap">
                    <BaseButton v-if="!r.documentCount" variant="ghost" size="sm" icon="file-text" :to="{ name: 'plant.documents', query: { id: r.id } }">เอกสาร</BaseButton>
                    <BaseButton v-if="!r.referenceCount" variant="ghost" size="sm" icon="scale" :to="{ name: 'plant.references', query: { id: r.id, tab: 'bind' } }">แหล่งอ้างอิง</BaseButton>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>

      <nav class="card" aria-labelledby="h-pa-links">
        <h2 id="h-pa-links">ทางลัด</h2>
        <div class="stack s8">
          <RouterLink v-for="[name, label, icon] in LINKS" :key="name" class="list-btn" :to="{ name }"><AppIcon :name="icon" :size="16" /><span>{{ label }}</span><AppIcon name="chevron-right" :size="16" /></RouterLink>
        </div>
      </nav>
    </div>

    <section class="card" aria-labelledby="h-pa-latest">
      <div class="row"><h2 id="h-pa-latest">เวอร์ชันที่เผยแพร่ล่าสุด</h2><span class="spacer" />
        <BaseButton variant="ghost" icon="chevron-right" :to="{ name: 'plant.versions' }">จัดการเวอร์ชัน</BaseButton></div>
      <StateBlock v-if="!data.latestPublished.length" title="ยังไม่มีเวอร์ชันที่เผยแพร่" />
      <div v-else class="tbl-wrap cards">
        <table class="tbl cards">
          <thead><tr><th>ข้อกำหนด</th><th>ฉบับที่</th><th>วันที่มีผลบังคับใช้</th><th>เผยแพร่เมื่อ</th><th>สถานะ</th></tr></thead>
          <tbody>
            <tr v-for="v in data.latestPublished" :key="`${v.id}-${v.no}`">
              <td class="name" data-label="ข้อกำหนด"><RouterLink :to="openReq(v.id)">{{ v.code }} · {{ v.title }}</RouterLink></td>
              <td data-label="ฉบับที่" class="num">{{ v.no }}</td>
              <td data-label="วันที่มีผลบังคับใช้" class="num">{{ fmtD(v.effectiveFrom) }}</td>
              <td data-label="เผยแพร่เมื่อ" class="num">{{ fmtD(v.publishedAt) }}</td>
              <td data-label="สถานะ"><StateBadge :value="v.state" /></td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </template>
</template>

<style scoped>
.pa-stats{grid-template-columns:repeat(auto-fit,minmax(260px,1fr))}
.pa-stat{color:inherit;text-decoration:none}
.pa-stat:hover{border-color:var(--olive)}
.pa-law{border-color:var(--err, #c0392b);margin-bottom:16px}
.pa-law h2{display:inline-flex;align-items:center;gap:6px}
.pa-law-list{margin:8px 0 0;padding-left:18px;display:grid;gap:8px}
.pa-law-list ul{margin:4px 0 0;padding-left:18px;color:var(--text-2)}
</style>
