<script setup>
import { computed, onMounted } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import PaginationBar from '@/shared/ui/PaginationBar.vue'
import LawStatusBadge from '@/subsystems/law-repository/components/LawStatusBadge.vue'
import VersionBadge from '@/subsystems/law-repository/components/VersionBadge.vue'
import VerificationBadge from '@/subsystems/law-repository/components/VerificationBadge.vue'
import TopicTags from '@/subsystems/law-repository/components/TopicTags.vue'
import PlantTags from '@/subsystems/law-repository/components/PlantTags.vue'
import { search, conditionList, removeCondition, resetCriteria, runSearch, NEED_CONDITION_MSG } from '@/subsystems/law-repository/composables/useSearch'
import { lawById, currentVersion, verificationStatus } from '@/subsystems/law-repository/store/repository'
import { useLawReader } from '@/subsystems/law-repository/composables/useLawReader'
import { fmtD } from '@/shared/utils/format'

const PER_PAGE = 5
const { readLaw } = useLawReader()
const conds = computed(() => conditionList(search.criteria))
const laws = computed(() => (search.resultIds || []).map(lawById).filter(Boolean))
const pageItems = computed(() => laws.value.slice((search.page - 1) * PER_PAGE, search.page * PER_PAGE))
const info = l => { const c = currentVersion(l); return { c, s: verificationStatus(l.id, 'version', c.no) } }

// Opening the results page directly runs the current conditions; with none, the page asks for one (U8).
onMounted(() => { if (!search.loading && !search.error && !search.resultIds) runSearch() })
const removeAndRun = k => { removeCondition(k); runSearch() }
const clearAndRun = () => { resetCriteria(); runSearch() }
const setPage = p => { search.page = p; window.scrollTo(0, 0) }
</script>

<template>
  <PageHeader title="ผลการค้นหา" :crumbs="[{ label: 'หน้าหลัก', to: { name: 'home' } }, { label: 'ค้นหากฎหมายและมาตรฐาน', to: { name: 'search' } }, { label: 'ผลการค้นหา' }]">
    <template #actions><BaseButton variant="outline" icon="filter" :to="{ name: 'search' }">แก้ไขเงื่อนไข</BaseButton></template>
  </PageHeader>

  <div class="card tight" style="flex-direction:row;flex-wrap:wrap;align-items:center">
    <h2 class="num" style="font-size:18px">{{ search.loading ? 'กำลังค้นหา…' : search.error ? 'ค้นหาไม่สำเร็จ' : search.needsCondition ? 'ยังไม่ได้ระบุเงื่อนไข' : `พบ ${laws.length} รายการ` }}</h2>
    <div class="tags" style="flex:1">
      <span v-for="[k, l] in conds" :key="k" class="chip">{{ l }}<button type="button" :aria-label="`ลบเงื่อนไข ${l}`" @click="removeAndRun(k)"><AppIcon name="x" :size="14" /></button></span>
      <span v-if="!conds.length" class="cap t2">ไม่มีเงื่อนไข</span>
    </div>
    <BaseButton v-if="conds.length" variant="ghost" @click="clearAndRun">ล้างทั้งหมด</BaseButton>
  </div>

  <template v-if="search.loading">
    <div v-for="n in 3" :key="n" class="result" aria-hidden="true"><div class="skel" style="width:60%;height:18px" /><div class="skel" style="width:30%" /><div class="skel" style="width:85%" /></div>
    <StateBlock kind="loading" title="กำลังค้นหาข้อมูล…" message="กรุณารอสักครู่" />
  </template>
  <StateBlock v-else-if="search.needsCondition" kind="empty" title="กรุณาระบุเงื่อนไขการค้นหา" :message="NEED_CONDITION_MSG">
    <BaseButton icon="search" :to="{ name: 'search' }">ไปหน้าค้นหา</BaseButton>
  </StateBlock>
  <StateBlock v-else-if="search.error" kind="error" title="ไม่สามารถค้นหาได้ในขณะนี้" message="เกิดข้อผิดพลาดในการเชื่อมต่อ เงื่อนไขที่เลือกยังอยู่ครบ กรุณาลองใหม่อีกครั้ง">
    <BaseButton icon="refresh" @click="runSearch">ลองใหม่อีกครั้ง</BaseButton>
  </StateBlock>
  <StateBlock v-else-if="!laws.length" title="ไม่พบกฎหมายที่ตรงกับเงื่อนไข" message="ลองลดจำนวนเงื่อนไข ตรวจสอบการสะกดชื่อพืช หรือค้นหาด้วยหัวข้อกฎหมายแทน">
    <BaseButton variant="outline" icon="x" @click="clearAndRun">ล้างเงื่อนไข</BaseButton>
    <BaseButton icon="search" :to="{ name: 'search' }">แก้ไขการค้นหา</BaseButton>
  </StateBlock>
  <template v-else>
    <div class="stack s12">
      <article v-for="l in pageItems" :key="l.id" class="result">
        <div class="row top">
          <div class="stack s8" style="flex:1 1 300px">
            <h3>{{ l.name }}</h3>
            <div class="row" style="gap:8px"><span class="tag">{{ l.type }}</span><LawStatusBadge :status="l.status" /><VersionBadge :law="l" :no="info(l).c.no" /></div>
          </div>
          <BaseButton variant="outline" icon="chevron-right" :to="readLaw(l.id)">ดูรายละเอียด</BaseButton>
        </div>
        <div class="rmeta">
          <div class="stack s8"><span class="ftag">หัวข้อที่เกี่ยวข้อง</span><TopicTags :ids="l.topicIds" /></div>
          <div class="stack s8"><span class="ftag">พืชที่เกี่ยวข้อง (อ้างอิง plantId)</span><PlantTags :plants="l.plants" /></div>
          <div class="stack s8">
            <span class="ftag">ตรวจสอบความถูกต้องล่าสุด</span>
            <div><VerificationBadge :status="info(l).s.status" /></div>
            <span class="cap t2">{{ info(l).s.last ? `${fmtD(info(l).s.last.verifiedAt)} · ฉบับที่ ${info(l).c.no}` : 'ยังไม่มีผลการตรวจสอบฉบับปัจจุบัน' }}</span>
          </div>
        </div>
      </article>
    </div>
    <PaginationBar :total="laws.length" :page="search.page" :per-page="PER_PAGE" @update:page="setPage" />
    <p class="small muted row" style="gap:6px"><AppIcon name="history" :size="14" />ระบบบันทึกประวัติการค้นหา: {{ conds.length }} เงื่อนไข · ผลลัพธ์ {{ laws.length }} รายการ</p>
  </template>
</template>
