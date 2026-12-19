<script setup>
import { computed, watch } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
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
import { useLawQuery, rememberLaw } from '@/subsystems/law-repository/composables/useLawQuery'
import { useSession } from '@/shared/auth/session'
import { repo, lawById, currentVersion, versionsDesc, summaryOf, verificationStatus } from '@/subsystems/law-repository/store/repository'
import { fmtD, fmtDL, fmtDT } from '@/shared/utils/format'

const { setQuery, route } = useLawQuery()
const law = computed(() => lawById(route.params.id))
watch(() => law.value?.id, rememberLaw, { immediate: true })
const { isAdmin, canVerify, canSeeEdits, can } = useSession()
const canReadSummary = computed(() => can('law.summary.read')) // FR9–10 / U9: not General Public

const tabs = computed(() => [
  ['info', 'ข้อมูลทั่วไป'], ['content', 'เนื้อหากฎหมายฉบับเต็ม'], ['versions', 'เวอร์ชันกฎหมาย'], ...(canReadSummary.value ? [['summary', 'สรุปกฎหมาย']] : []),
  ...(canSeeEdits.value ? [['edits', 'ประวัติการแก้ไข']] : []), ['verify', 'ข้อมูลการตรวจสอบ']
])
const tab = computed(() => (tabs.value.some(t => t[0] === route.query.tab) ? route.query.tab : 'info'))
const cur = computed(() => currentVersion(law.value))
const mainCheck = computed(() => verificationStatus(law.value.id, 'version', cur.value.no))
const viewNo = computed(() => { const n = Number(route.query.ver); return law.value.versions.some(v => v.no === n) ? n : cur.value.no })
const viewVersion = computed(() => law.value.versions.find(v => v.no === viewNo.value))
const curSummary = computed(() => summaryOf(law.value.id, cur.value.no))
const curSummaryCheck = computed(() => (curSummary.value ? verificationStatus(law.value.id, 'summary', cur.value.no) : { status: 'none' }))
const lawEdits = computed(() => repo.edits.filter(e => e.lawId === law.value.id).sort((a, b) => b.editedAt.localeCompare(a.editedAt)))
const lawVerifs = computed(() => repo.verifications.filter(v => v.lawId === law.value.id).sort((a, b) => b.verifiedAt.localeCompare(a.verifiedAt)))

const openTab = t => setQuery({ tab: t })
const readVersion = no => setQuery({ tab: 'content', ver: no })
</script>

<template>
  <template v-if="law">
    <PageHeader :title="law.name" :crumbs="[{ label: 'หน้าหลัก', to: { name: 'home' } }, { label: 'ผลการค้นหา', to: { name: 'results' } }, { label: 'รายละเอียดกฎหมาย' }]">
      <template #actions>
        <BaseButton v-if="canReadSummary" variant="secondary" icon="book-open" :to="{ name: 'summary', query: { law: law.id } }">อ่านสรุปกฎหมาย</BaseButton>
        <BaseButton variant="outline" icon="external-link" :href="law.sourceUrl">เปิดแหล่งที่มาต้นฉบับ</BaseButton>
      </template>
    </PageHeader>
    <div class="row" style="gap:8px;margin-top:-12px">
      <LawStatusBadge :status="law.status" /><VersionBadge :law="law" :no="cur.no" />
      <VerificationBadge :status="mainCheck.status" :extra="mainCheck.last ? fmtD(mainCheck.last.verifiedAt) : ''" />
      <span class="cap t2">{{ law.type }}</span>
    </div>

    <div class="tabs" role="tablist" aria-label="ส่วนของรายละเอียดกฎหมาย">
      <button v-for="[k, l] in tabs" :key="k" type="button" class="tab" role="tab" :aria-selected="tab === k" @click="openTab(k)">{{ l }}</button>
    </div>

    <div class="stack s24" role="tabpanel">
      <!-- ข้อมูลทั่วไป -->
      <div v-if="tab === 'info'" class="split">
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
          <div class="stack s8"><span class="cap muted">หัวข้อกฎหมายที่เกี่ยวข้อง</span><TopicTags :ids="law.topicIds" /></div>
          <div class="stack s8"><span class="cap muted">ข้อมูลพืชที่เกี่ยวข้อง (อ้างอิง plantId จากทะเบียนพืชภายนอก)</span><PlantTags :plants="law.plants" /></div>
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
            <BaseButton variant="ghost" icon="git-branch" @click="openTab('versions')">ดูเวอร์ชันทั้งหมด</BaseButton>
            <BaseButton variant="ghost" icon="history" @click="openTab('verify')">ดูข้อมูลการตรวจสอบ</BaseButton>
            <BaseButton v-if="isAdmin" variant="ghost" icon="pencil" :to="{ name: 'law-form', params: { id: law.id } }">แก้ไขข้อมูลกฎหมาย</BaseButton>
          </section>
        </aside>
      </div>

      <!-- เนื้อหาฉบับเต็ม -->
      <template v-else-if="tab === 'content'">
        <div class="toolbar">
          <FormField id="law-ver" label="เลือกเวอร์ชันที่ต้องการอ่าน" style="flex:1 1 280px">
            <select id="law-ver" class="select" :value="viewNo" @change="readVersion(Number($event.target.value))">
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
      <div v-else-if="tab === 'versions'" class="card" style="padding:0;gap:0">
        <VersionTimeline :law="law" @read="readVersion" />
      </div>

      <!-- สรุป: show only a verified summary here -->
      <template v-else-if="tab === 'summary'">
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
      <template v-else-if="tab === 'edits'">
        <InfoBanner icon="pencil" title="ประวัติการแก้ไขข้อมูล" message="แสดงการเปลี่ยนแปลงข้อมูลโดยผู้ดูแลระบบ แยกจากประวัติการตรวจสอบความถูกต้อง" />
        <EditHistoryTable v-if="lawEdits.length" :edits="lawEdits" :show-law="false" />
        <StateBlock v-else title="ยังไม่มีประวัติการแก้ไข" message="กฎหมายนี้ยังไม่เคยถูกแก้ไขหลังจากเพิ่มเข้าระบบ" />
      </template>

      <!-- ข้อมูลการตรวจสอบ -->
      <template v-else-if="tab === 'verify'">
        <VerificationTable v-if="lawVerifs.length" :records="lawVerifs" :show-law="false" />
        <StateBlock v-else title="ยังไม่มีประวัติการตรวจสอบ" message="กฎหมายนี้ยังไม่ได้รับการตรวจสอบความถูกต้อง" />
        <div class="actions">
          <BaseButton variant="outline" icon="calendar-check" :to="{ name: 'latest', query: { law: law.id } }">ดูวันที่ตรวจสอบล่าสุด</BaseButton>
          <BaseButton v-if="canVerify" icon="clipboard-check" :to="{ name: 'verify', query: { law: law.id, target: 'main' } }">ตรวจสอบข้อมูลนี้</BaseButton>
        </div>
      </template>
    </div>
  </template>
  <StateBlock v-else title="ไม่พบกฎหมายที่ต้องการ" message="กฎหมายนี้อาจถูกลบหรือลิงก์ไม่ถูกต้อง">
    <BaseButton icon="search" :to="{ name: 'search' }">ค้นหากฎหมาย</BaseButton>
  </StateBlock>
</template>
