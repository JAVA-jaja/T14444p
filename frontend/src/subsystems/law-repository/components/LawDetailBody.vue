<script setup>
/* Everything stored about one law, in tabs. Used on the law page (tab and version in the URL) and in LawDetailDialog. */
import { computed } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import FormField from '@/shared/ui/FormField.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import LawStatusBadge from '@/subsystems/law-repository/components/LawStatusBadge.vue'
import OfficialSourceBadge from '@/subsystems/law-repository/components/OfficialSourceBadge.vue'
import VersionBadge from '@/subsystems/law-repository/components/VersionBadge.vue'
import VerificationBadge from '@/subsystems/law-repository/components/VerificationBadge.vue'
import TopicTags from '@/subsystems/law-repository/components/TopicTags.vue'
import PlantTags from '@/subsystems/law-repository/components/PlantTags.vue'
import VersionTimeline from '@/subsystems/law-repository/components/VersionTimeline.vue'
import SummaryBody from '@/subsystems/law-repository/components/SummaryBody.vue'
import EditHistoryTable from '@/subsystems/law-repository/components/EditHistoryTable.vue'
import VerificationTable from '@/subsystems/law-repository/components/VerificationTable.vue'
import { useSession } from '@/shared/auth/session'
import { repo, currentVersion, versionsDesc, summaryOf, verificationStatus } from '@/subsystems/law-repository/store/repository'
import { fmtD, fmtDL, fmtDT } from '@/shared/utils/format'

const props = defineProps({
  law: { type: Object, required: true },
  tab: { type: String, default: 'info' },
  ver: { type: Number, default: null } // version shown in the full-text tab; null = the current one
})
defineEmits(['update:tab', 'read'])
const { isAdmin, canVerify, canSeeEdits, can } = useSession()
const canReadSummary = computed(() => can('law.summary.read')) // FR9–10 / U9: not General Public

const tabs = computed(() => [
  ['info', 'ข้อมูลทั่วไป'], ['content', 'เนื้อหากฎหมายฉบับเต็ม'], ['versions', 'เวอร์ชันกฎหมาย'], ...(canReadSummary.value ? [['summary', 'สรุปกฎหมาย']] : []),
  ...(canSeeEdits.value ? [['edits', 'ประวัติการแก้ไข']] : []), ['verify', 'ข้อมูลการตรวจสอบ']
])
const current = computed(() => (tabs.value.some(t => t[0] === props.tab) ? props.tab : 'info'))
const cur = computed(() => currentVersion(props.law))
const mainCheck = computed(() => verificationStatus(props.law.id, 'version', cur.value.no))
const viewNo = computed(() => (props.law.versions.some(v => v.no === props.ver) ? props.ver : cur.value.no))
const viewVersion = computed(() => props.law.versions.find(v => v.no === viewNo.value))
const curSummary = computed(() => summaryOf(props.law.id, cur.value.no))
const curSummaryCheck = computed(() => (curSummary.value ? verificationStatus(props.law.id, 'summary', cur.value.no) : { status: 'none' }))
const lawEdits = computed(() => repo.edits.filter(e => e.lawId === props.law.id).sort((a, b) => b.editedAt.localeCompare(a.editedAt)))
const lawVerifs = computed(() => repo.verifications.filter(v => v.lawId === props.law.id).sort((a, b) => b.verifiedAt.localeCompare(a.verifiedAt)))
</script>

<template>
<div class="tabs" role="tablist" aria-label="ส่วนของรายละเอียดกฎหมาย">
  <button v-for="[k, l] in tabs" :key="k" type="button" class="tab" role="tab" :aria-selected="current === k" @click="$emit('update:tab', k)">{{ l }}</button>
</div>

<div class="stack s24" role="tabpanel">
  <!-- ข้อมูลทั่วไป -->
  <div v-if="current === 'info'" class="split">
    <section class="card" aria-labelledby="h-gi">
      <h2 id="h-gi">ข้อมูลทั่วไป</h2>
      <dl class="kv">
        <div><dt>ชื่อกฎหมาย</dt><dd>{{ law.name }}</dd></div>
        <div><dt>ประเภทกฎหมาย</dt><dd>{{ law.type }}</dd></div>
        <div><dt>สถานะ</dt><dd><LawStatusBadge :status="law.status" /></dd></div>
        <div><dt>แหล่งที่มา</dt><dd><a :href="law.sourceUrl" target="_blank" rel="noopener">{{ law.source }} <AppIcon name="external-link" :size="14" /></a> <OfficialSourceBadge :law="law" /></dd></div>
        <div><dt>วันที่ประกาศ (ฉบับปัจจุบัน)</dt><dd class="num">{{ fmtDL(cur.publishedOn) }}</dd></div>
        <div><dt>วันที่มีผลใช้บังคับ (ฉบับปัจจุบัน)</dt><dd class="num">{{ fmtDL(cur.effectiveOn) }}</dd></div>
        <div><dt>เวอร์ชัน</dt><dd>ฉบับที่ {{ cur.no }} (ฉบับปัจจุบัน) · มีทั้งหมด {{ law.versions.length }} ฉบับ</dd></div>
        <div><dt>ปรับปรุงข้อมูลล่าสุด</dt><dd class="num">{{ fmtDT(law.updatedAt) }}</dd></div>
        <div style="grid-column:1/-1"><dt>รายละเอียดโดยย่อ</dt><dd style="font-weight:400">{{ law.description || '–' }}</dd></div>
      </dl>
      <div class="stack s8"><span class="ftag">หัวข้อกฎหมายที่เกี่ยวข้อง</span><TopicTags :ids="law.topicIds" /></div>
      <div class="stack s8"><span class="ftag">ข้อมูลพืชที่เกี่ยวข้อง (อ้างอิง plantId จากทะเบียนพืชภายนอก)</span><PlantTags :plants="law.plants" /></div>
    </section>
    <aside class="stack">
      <section class="card" aria-labelledby="h-vsum">
        <h3 id="h-vsum">การตรวจสอบความถูกต้อง</h3>
        <div><VerificationBadge :status="mainCheck.status" /></div>
        <dl class="kv" style="grid-template-columns:1fr">
          <div><dt>ตรวจสอบล่าสุด (ฉบับปัจจุบัน)</dt><dd class="num">{{ mainCheck.last ? fmtDL(mainCheck.last.verifiedAt) : 'ยังไม่มีการตรวจสอบ' }}</dd></div>
          <div><dt>ฉบับที่ตรวจสอบ</dt><dd>ฉบับที่ {{ cur.no }}</dd></div>
        </dl>
        <p class="cap t2" style="background:var(--subtle);border-radius:8px;padding:12px">วันที่ตรวจสอบความถูกต้องเป็นคนละข้อมูลกับวันที่ปรับปรุงข้อมูล ({{ fmtD(law.updatedAt) }})</p>
      </section>
      <section class="card tight">
        <h3>ทางลัด</h3>
        <BaseButton v-if="canReadSummary" variant="ghost" icon="book-open" :to="{ name: 'summary', query: { law: law.id } }">อ่านสรุปกฎหมาย (ภาษาง่าย)</BaseButton>
        <BaseButton variant="ghost" icon="git-branch" @click="$emit('update:tab', 'versions')">ดูเวอร์ชันทั้งหมด</BaseButton>
        <BaseButton variant="ghost" icon="history" @click="$emit('update:tab', 'verify')">ดูข้อมูลการตรวจสอบ</BaseButton>
        <BaseButton v-if="isAdmin" variant="ghost" icon="pencil" :to="{ name: 'law-form', params: { id: law.id } }">แก้ไขข้อมูลกฎหมาย</BaseButton>
      </section>
    </aside>
  </div>

  <!-- เนื้อหาฉบับเต็ม -->
  <template v-else-if="current === 'content'">
    <div class="toolbar">
      <FormField id="law-ver" label="เลือกเวอร์ชันที่ต้องการอ่าน" style="flex:1 1 280px">
        <select id="law-ver" class="select" :value="viewNo" @change="$emit('read', Number($event.target.value))">
          <option v-for="v in versionsDesc(law)" :key="v.no" :value="v.no">ฉบับที่ {{ v.no }}{{ v.no === cur.no ? ' (ฉบับปัจจุบัน)' : ' (ฉบับเก่า)' }}</option>
        </select>
      </FormField>
      <div class="row" style="gap:8px"><VersionBadge :law="law" :no="viewNo" /><VerificationBadge :status="verificationStatus(law.id, 'version', viewNo).status" /></div>
    </div>
    <InfoBanner v-if="viewNo !== cur.no" tone="warn" icon="history" title="คุณกำลังอ่านฉบับเก่า" :message="`ฉบับนี้ไม่ใช่ฉบับปัจจุบัน ฉบับปัจจุบันคือฉบับที่ ${cur.no}`" />
    <article class="legal-box" :aria-label="`เนื้อหากฎหมายฉบับที่ ${viewNo}`">
      <div class="row cap t2" style="margin-bottom:16px">วันที่ประกาศ {{ fmtDL(viewVersion.publishedOn) }} · มีผลใช้บังคับ {{ fmtDL(viewVersion.effectiveOn) }}</div>
      <div class="legal">{{ viewVersion.content }}</div>
    </article>
  </template>

  <!-- เวอร์ชัน -->
  <div v-else-if="current === 'versions'" class="card" style="padding:0;gap:0">
    <VersionTimeline :law="law" @read="no => $emit('read', no)" />
  </div>

  <!-- สรุป: show only a verified summary here -->
  <template v-else-if="current === 'summary'">
    <div class="card">
      <InfoBanner v-if="curSummary && curSummaryCheck.status === 'pass'" tone="ok" icon="check-circle" title="มีสรุปฉบับล่าสุดที่ผ่านการตรวจสอบแล้ว" :message="`สรุปของฉบับที่ ${cur.no} ตรวจสอบเมื่อ ${fmtD(curSummaryCheck.last.verifiedAt)}`" />
      <InfoBanner v-else tone="neu" icon="minus-circle" title="ยังไม่มีสรุปฉบับล่าสุดที่ผ่านการตรวจสอบ" :message="curSummary ? 'สรุปของฉบับปัจจุบันอยู่ระหว่างรอตรวจสอบ' : 'ฉบับปัจจุบันยังไม่มีสรุป'" />
      <div class="actions">
        <BaseButton icon="book-open" :to="{ name: 'summary', query: { law: law.id } }">{{ curSummary && curSummaryCheck.status === 'pass' ? 'เลือกอ่านสรุปฉบับอื่น' : 'ไปหน้าสรุปกฎหมาย (อ่านสรุปฉบับเก่า)' }}</BaseButton>
      </div>
    </div>
    <SummaryBody v-if="curSummary && curSummaryCheck.status === 'pass'" :law="law" :summary="curSummary" :check="curSummaryCheck" />
  </template>

  <!-- ประวัติการแก้ไข -->
  <template v-else-if="current === 'edits'">
    <InfoBanner icon="pencil" title="ประวัติการแก้ไขข้อมูล" message="แสดงการเปลี่ยนแปลงข้อมูลโดยผู้ดูแลระบบ แยกจากประวัติการตรวจสอบความถูกต้อง" />
    <EditHistoryTable v-if="lawEdits.length" :edits="lawEdits" :show-law="false" />
    <StateBlock v-else title="ยังไม่มีประวัติการแก้ไข" message="กฎหมายนี้ยังไม่เคยถูกแก้ไขหลังจากเพิ่มเข้าระบบ" />
  </template>

  <!-- ข้อมูลการตรวจสอบ -->
  <template v-else-if="current === 'verify'">
    <VerificationTable v-if="lawVerifs.length" :records="lawVerifs" :show-law="false" />
    <StateBlock v-else title="ยังไม่มีประวัติการตรวจสอบ" message="กฎหมายนี้ยังไม่ได้รับการตรวจสอบความถูกต้อง" />
    <div class="actions">
      <BaseButton variant="outline" icon="calendar-check" :to="{ name: 'latest', query: { law: law.id } }">ดูวันที่ตรวจสอบล่าสุด</BaseButton>
      <BaseButton v-if="canVerify" icon="clipboard-check" :to="{ name: 'verify', query: { law: law.id, target: 'main' } }">ตรวจสอบข้อมูลนี้</BaseButton>
    </div>
  </template>
</div>
</template>
