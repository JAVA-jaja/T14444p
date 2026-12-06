<script setup>
/* U13: publish a draft version. Choose a draft → see what changed and a checklist (errors block publishing,
   warnings do not) → confirm the review (DRAFT → REVIEWED) → publish (REVIEWED → PUBLISHED) → the version is used
   for checking from its effective date. Editing a reviewed draft sends it back to draft. */
import { computed, onMounted, ref, watch } from 'vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import DemoDataNotice from '@/subsystems/plant-activity/components/PlantDataNotice.vue'
import StateBadge from '@/subsystems/plant-activity/components/StateBadge.vue'
import VersionContent from '@/subsystems/plant-activity/components/VersionContent.vue'
import { toast, confirmDialog } from '@/shared/composables/useFeedback'
import { plantAdminApi, publishCheck } from '@/subsystems/plant-activity/services/plantCheckApi'
import { useAdminRequirement } from '@/subsystems/plant-activity/composables/useAdminRequirement'
import { fmtD } from '@/shared/utils/format'

const { id, detail, loading, error, draft } = useAdminRequirement()
const drafts = ref(null)
const references = ref([])
const published = ref(null) // version just published (success panel)
async function loadDrafts () { drafts.value = await plantAdminApi.listDrafts().catch(() => []) }
onMounted(async () => { await loadDrafts(); references.value = await plantAdminApi.listReferences().catch(() => []) })
watch(id, () => { published.value = null })

const check = computed(() => (draft.value ? publishCheck(draft.value) : { errors: [], warnings: [] }))
const base = computed(() => detail.value?.versions.find(v => v.status === 'published') || null) // latest published (versions are newest first)
const FIELDS = [
  ['title', 'ชื่อข้อกำหนด'], ['conditions', 'รายละเอียดเงื่อนไข'], ['plainSummary', 'สรุปง่าย ๆ สำหรับเกษตรกร'], ['jurisdiction', 'เขตอำนาจ'], ['permit', 'ผลด้านการขออนุญาต'],
  ['checksVarietyStatus', 'การแสดงสถานะพันธุ์'], ['applicability', 'ชนิดพืชและกิจกรรม'], ['documents', 'เอกสารที่ต้องเตรียม'],
  ['referenceIds', 'แหล่งอ้างอิง'], ['effectiveFrom', 'วันที่มีผลบังคับใช้']
]
const changed = computed(() => (draft.value && base.value
  ? FIELDS.filter(([k]) => JSON.stringify(draft.value[k] ?? '') !== JSON.stringify(base.value[k] ?? '')).map(([, l]) => l)
  : null))
const today = new Date().toISOString().slice(0, 10)
const startsText = v => (v.effectiveFrom <= today ? 'ใช้ตรวจสอบทันทีหลังเผยแพร่' : `เริ่มใช้ตรวจสอบตั้งแต่ ${fmtD(v.effectiveFrom)}`)

const busy = ref(false)
const reviewed = computed(() => draft.value?.status === 'reviewed')
async function review () {
  const d = draft.value
  const ok = await confirmDialog({
    title: `ยืนยันการตรวจทานฉบับที่ ${d.no}?`, icon: 'check-circle', okLabel: 'ยืนยันการตรวจทาน',
    intro: 'ยืนยันว่าได้ตรวจทานเนื้อหาของร่างนี้แล้ว จากนั้นจึงเผยแพร่ได้ ถ้าแก้ไขร่างอีก ต้องตรวจทานใหม่',
    rows: [['ข้อกำหนด', `${detail.value.code} · ${d.title}`], ['ฉบับที่', String(d.no)]]
  })
  if (!ok) return
  busy.value = true
  try {
    detail.value = await plantAdminApi.reviewDraft(id.value)
    toast('ok', `ตรวจทาน ${detail.value.code} ฉบับที่ ${d.no} แล้ว`, 'เผยแพร่ได้เมื่อพร้อม')
    await loadDrafts()
  } catch (e) { toast('err', 'ยืนยันการตรวจทานไม่สำเร็จ', e.message) } finally { busy.value = false }
}
async function publish () {
  const d = draft.value
  const ok = await confirmDialog({
    title: `เผยแพร่ฉบับที่ ${d.no}?`, icon: 'check-square', okLabel: 'เผยแพร่',
    intro: 'หลังเผยแพร่แล้วแก้ไขฉบับนี้ไม่ได้ ถ้าต้องแก้ต้องสร้างร่างใหม่',
    rows: [['ข้อกำหนด', `${detail.value.code} · ${d.title}`], ['ฉบับที่', String(d.no)], ['วันที่มีผลบังคับใช้', fmtD(d.effectiveFrom)], ['การใช้ตรวจสอบ', startsText(d)]]
  })
  if (!ok) return
  busy.value = true
  try {
    detail.value = await plantAdminApi.publishDraft(id.value)
    published.value = detail.value.versions.find(v => v.no === d.no)
    toast('ok', `เผยแพร่ ${detail.value.code} ฉบับที่ ${d.no} แล้ว`, startsText(d))
    await loadDrafts()
  } catch (e) { toast('err', 'เผยแพร่ไม่สำเร็จ', e.message) } finally { busy.value = false }
}
</script>

<template>
  <PageHeader title="เผยแพร่ข้อกำหนดเวอร์ชันใหม่" sub="ร่างที่เผยแพร่แล้วจะถูกใช้ตรวจสอบตั้งแต่วันที่มีผลบังคับใช้"
              :crumbs="[{ label: 'หน้าหลัก', to: { name: 'plant.home' } }, { label: 'เผยแพร่ข้อกำหนดเวอร์ชันใหม่' }]" />
  <DemoDataNotice />

  <section class="card" aria-labelledby="h-pub-list">
    <h2 id="h-pub-list">ร่างที่รอเผยแพร่</h2>
    <StateBlock v-if="!drafts" kind="loading" title="กำลังโหลด…" />
    <StateBlock v-else-if="!drafts.length" title="ไม่มีร่างที่รอเผยแพร่" message="สร้างร่างได้จากหน้าจัดการเวอร์ชัน หรือแก้ไขข้อกำหนด">
      <BaseButton variant="outline" icon="git-branch" :to="{ name: 'plant.versions' }">จัดการเวอร์ชัน</BaseButton>
    </StateBlock>
    <div v-else class="tbl-wrap cards">
      <table class="tbl cards">
        <thead><tr><th>ข้อกำหนด</th><th>ฉบับที่</th><th>วันที่มีผล</th><th>ความพร้อม</th><th>การดำเนินการ</th></tr></thead>
        <tbody>
          <tr v-for="d in drafts" :key="d.id" :aria-current="d.id === id ? 'true' : null" :style="d.id === id ? 'background:var(--subtle)' : null">
            <td class="name" data-label="ข้อกำหนด">{{ d.code }} · {{ d.title }}<div v-if="d.note" class="cap t2" style="font-weight:400">{{ d.note }}</div></td>
            <td data-label="ฉบับที่" class="num">{{ d.no }}</td>
            <td data-label="วันที่มีผล" class="num">{{ d.effectiveFrom ? fmtD(d.effectiveFrom) : '–' }}</td>
            <td data-label="ความพร้อม">
              <span v-if="d.errors.length" class="badge b-err">ยังขาด {{ d.errors.length }} ข้อ</span>
              <span v-else-if="d.status === 'reviewed'" class="badge b-sage">ตรวจทานแล้ว · พร้อมเผยแพร่</span>
              <span v-else-if="d.warnings.length" class="badge b-warn">พร้อม · มีคำเตือน {{ d.warnings.length }}</span>
              <span v-else class="badge b-ok">ข้อมูลครบ · รอตรวจทาน</span>
            </td>
            <td><BaseButton variant="ghost" icon="eye" @click="id = d.id">ตรวจสอบก่อนเผยแพร่</BaseButton></td>
          </tr>
        </tbody>
      </table>
    </div>
  </section>

  <template v-if="id">
    <StateBlock v-if="error" kind="error" title="ไม่พบข้อมูลข้อกำหนด" :message="error" />
    <StateBlock v-else-if="loading || !detail" kind="loading" title="กำลังโหลด…" />
    <InfoBanner v-else-if="published" tone="ok" icon="check-circle" :title="`เผยแพร่ ${detail.code} ฉบับที่ ${published.no} แล้ว`" :message="startsText(published)">
      <div class="row" style="gap:8px"><StateBadge :value="published.state" />
        <BaseButton variant="ghost" size="sm" icon="git-branch" :to="{ name: 'plant.versions', query: { id } }">ดูเวอร์ชันทั้งหมด</BaseButton></div>
    </InfoBanner>
    <StateBlock v-else-if="!draft" title="ข้อกำหนดนี้ไม่มีร่างรอเผยแพร่" message="สร้างร่างจากฉบับล่าสุดได้ที่หน้าจัดการเวอร์ชัน">
      <BaseButton variant="outline" icon="git-branch" :to="{ name: 'plant.versions', query: { id } }">จัดการเวอร์ชัน</BaseButton>
    </StateBlock>
    <template v-else>
      <section class="card" aria-labelledby="h-pub-check">
        <h2 id="h-pub-check">ตรวจสอบก่อนเผยแพร่: {{ detail.code }} ฉบับที่ {{ draft.no }}</h2>
        <InfoBanner v-if="check.errors.length" tone="err" icon="alert-circle" title="ยังเผยแพร่ไม่ได้ กรุณาแก้ไขข้อมูลต่อไปนี้">
          <ul class="doclist"><li v-for="e in check.errors" :key="e">{{ e }}</li></ul>
        </InfoBanner>
        <InfoBanner v-if="check.warnings.length" tone="warn" icon="alert-circle" title="คำเตือน (เผยแพร่ได้)">
          <ul class="doclist"><li v-for="w in check.warnings" :key="w">{{ w }}</li></ul>
        </InfoBanner>
        <InfoBanner v-if="!check.errors.length && !check.warnings.length" tone="ok" icon="check-circle" :title="reviewed ? 'ข้อมูลครบถ้วน ตรวจทานแล้ว พร้อมเผยแพร่' : 'ข้อมูลครบถ้วน'" />
        <p><strong>สถานะร่าง: </strong><StateBadge :value="reviewed ? 'reviewed' : 'draft'" />
          <span class="cap t2" style="margin-left:6px">{{ reviewed ? 'ตรวจทานแล้ว เผยแพร่ได้' : 'ต้องยืนยันการตรวจทานก่อนเผยแพร่' }}</span></p>
        <p><strong>เปลี่ยนจากฉบับที่เผยแพร่ล่าสุด: </strong>
          <template v-if="changed === null">ฉบับแรกของข้อกำหนดนี้</template>
          <template v-else-if="!changed.length">ไม่มีส่วนที่เปลี่ยน</template>
          <span v-else class="tags" style="display:inline-flex"><span v-for="c in changed" :key="c" class="tag">{{ c }}</span></span>
        </p>
        <p class="t2">{{ draft.effectiveFrom ? startsText(draft) : 'ยังไม่ได้กำหนดวันที่มีผลบังคับใช้' }}</p>
        <div class="form-foot">
          <BaseButton variant="outline" icon="pencil" :to="{ name: 'plant.requirement', params: { id } }">กลับไปแก้ไข</BaseButton>
          <BaseButton v-if="!reviewed" :icon="busy ? 'loader' : 'check-circle'" :icon-spin="busy" :disabled="busy || !!check.errors.length" @click="review">ยืนยันการตรวจทานฉบับที่ {{ draft.no }}</BaseButton>
          <BaseButton v-else :icon="busy ? 'loader' : 'check-square'" :icon-spin="busy" :disabled="busy || !!check.errors.length" @click="publish">เผยแพร่ฉบับที่ {{ draft.no }}</BaseButton>
        </div>
      </section>
      <VersionContent :version="draft" :references="references" :edit-for="id" />
    </template>
  </template>
</template>
