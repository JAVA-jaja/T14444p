<script setup>
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '@/shared/ui/AppIcon.vue'
import LawDataNotice from '@/subsystems/law-repository/components/LawDataNotice.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import LawStatusBadge from '@/subsystems/law-repository/components/LawStatusBadge.vue'
import VerificationBadge from '@/subsystems/law-repository/components/VerificationBadge.vue'
import { QUICK_LINKS } from '@/subsystems/law-repository/navigation'
import { useSession } from '@/shared/auth/session'
import { breadcrumbs } from '@/shared/composables/useLayout'
import { resetCriteria, runSearch, NEED_CONDITION_MSG } from '@/subsystems/law-repository/composables/useSearch'
import { toast } from '@/shared/composables/useFeedback'
import { repo, currentVersion, verificationStatus } from '@/subsystems/law-repository/store/repository'
import { byEffectiveDesc } from '@/subsystems/law-repository/lib/officialSource'
import OfficialSourceBadge from '@/subsystems/law-repository/components/OfficialSourceBadge.vue'
import { useLawReader } from '@/subsystems/law-repository/composables/useLawReader'
import { fmtD } from '@/shared/utils/format'

const router = useRouter()
const { readLaw } = useLawReader()
const { state, can } = useSession()
breadcrumbs.value = [{ label: 'หน้าหลัก' }]

const keyword = ref('')
const quick = computed(() => QUICK_LINKS[state.role])
/* Newest laws by the date their current wording took effect (from the official source), not by when we edited them. */
const recent = computed(() => byEffectiveDesc(repo.laws).slice(0, 4))
const rowCheck = l => { const c = currentVersion(l); return { c, s: verificationStatus(l.id, 'version', c.no) } }

function searchFor (kw) {
  if (!kw.trim()) { toast('err', 'ยังไม่ได้ระบุคำค้นหา', NEED_CONDITION_MSG); return }
  resetCriteria({ keyword: kw.trim() })
  runSearch()
  router.push({ name: 'results' })
}
</script>

<template>
  <LawDataNotice />
  <section class="hero" aria-labelledby="h-hero">
    <h1 id="h-hero">คลังกฎหมายและมาตรฐาน</h1>
    <p>ค้นหากฎหมาย ประกาศ และมาตรฐานที่เกี่ยวกับพันธุ์พืช อ่านสรุปภาษาที่เข้าใจง่าย และดูว่าข้อมูลได้รับการตรวจสอบความถูกต้องล่าสุดเมื่อใด</p>
    <form role="search" @submit.prevent="searchFor(keyword)">
      <div class="inwrap">
        <AppIcon name="search" />
        <label class="sr" for="hero-q">คำค้นหา</label>
        <input id="hero-q" v-model="keyword" class="input" placeholder="พิมพ์ชื่อกฎหมาย ชื่อพืช หรือหัวข้อ เช่น “ขึ้นทะเบียนพันธุ์ข้าว”">
      </div>
      <BaseButton type="submit" size="lg" icon="search">ค้นหา</BaseButton>
    </form>
    <div class="pills">
      <span style="opacity:.8">ค้นหายอดนิยม:</span>
      <button v-for="q in ['ข้าว', 'การขึ้นทะเบียนพันธุ์', 'GAP', 'สิทธิผู้ปรับปรุงพันธุ์']" :key="q" type="button" @click="searchFor(q)">{{ q }}</button>
    </div>
  </section>

  <div class="quick">
    <RouterLink v-for="[r, t, d, i] in quick" :key="r" class="qcard" :to="{ name: r }">
      <span class="ib"><AppIcon :name="i" :size="24" /></span>
      <h3>{{ t }}</h3>
      <span class="t2">{{ d }}</span>
      <span class="go">ไปที่หน้านี้ <AppIcon name="chevron-right" :size="16" /></span>
    </RouterLink>
  </div>

  <section class="card" aria-labelledby="h-recent">
    <div class="row">
      <h2 id="h-recent">กฎหมายที่มีผลใช้บังคับล่าสุด</h2>
      <span class="spacer" />
      <BaseButton v-if="can('law.manage')" variant="ghost" icon="chevron-right" :to="{ name: 'laws' }">ดูรายการกฎหมายทั้งหมด</BaseButton>
    </div>
    <div class="tbl-wrap cards">
      <table class="tbl cards">
        <thead><tr><th>ชื่อกฎหมาย</th><th>ประเภท</th><th>สถานะ</th><th>มีผลใช้บังคับ (ฉบับปัจจุบัน)</th><th>ตรวจสอบความถูกต้องล่าสุด</th><th><span class="sr">การดำเนินการ</span></th></tr></thead>
        <tbody>
          <tr v-for="l in recent" :key="l.id">
            <td class="name" data-label="ชื่อกฎหมาย">{{ l.name }}<div><OfficialSourceBadge :law="l" /></div></td>
            <td data-label="ประเภท"><span class="tag">{{ l.type }}</span></td>
            <td data-label="สถานะ"><LawStatusBadge :status="l.status" /></td>
            <td data-label="มีผลใช้บังคับ (ฉบับปัจจุบัน)" class="num">{{ rowCheck(l).c.effectiveOn ? fmtD(rowCheck(l).c.effectiveOn) : '–' }}</td>
            <td data-label="ตรวจสอบความถูกต้องล่าสุด (ฉบับปัจจุบัน)">
              <div class="stack">
                <VerificationBadge :status="rowCheck(l).s.status" />
                <span class="cap t2">{{ rowCheck(l).s.last ? `${fmtD(rowCheck(l).s.last.verifiedAt)} · ฉบับที่ ${rowCheck(l).c.no}` : 'ยังไม่มีผลการตรวจสอบฉบับนี้' }}</span>
              </div>
            </td>
            <td><BaseButton variant="outline" :to="readLaw(l.id)">ดูรายละเอียด</BaseButton></td>
          </tr>
        </tbody>
      </table>
    </div>
  </section>
</template>
