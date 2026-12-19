<script setup>
/* 3.7 Latest verification date of a law (different from the last-updated date). */
import { computed } from 'vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import LawSelect from '@/subsystems/law-repository/components/LawSelect.vue'
import VerificationBadge from '@/subsystems/law-repository/components/VerificationBadge.vue'
import { useLawQuery } from '@/subsystems/law-repository/composables/useLawQuery'
import { useSession } from '@/shared/auth/session'
import { currentVersion, summaryOf, verificationStatus, latestVerificationOf } from '@/subsystems/law-repository/store/repository'
import { TARGET_LABEL } from '@/subsystems/law-repository/config/lookups'
import { fmtD, fmtDL, fmtDT } from '@/shared/utils/format'

const { lawId, law, setQuery } = useLawQuery()
const { canVerify } = useSession()
const title = 'วันที่ตรวจสอบความถูกต้องล่าสุด'
const cur = computed(() => currentVersion(law.value))
const last = computed(() => latestVerificationOf(law.value.id))
const parts = computed(() => [
  ['main', null, 'ข้อมูลหลักของกฎหมาย'], ['version', cur.value.no, `เนื้อหาฉบับที่ ${cur.value.no} (ปัจจุบัน)`],
  ...(summaryOf(law.value.id, cur.value.no) ? [['summary', cur.value.no, `สรุปของฉบับที่ ${cur.value.no}`]] : [])
].map(([t, v, label]) => ({ label, check: verificationStatus(law.value.id, t, v) })))
const day = d => new Date(d).getDate()
const monthYear = d => new Date(d).toLocaleDateString('th-TH', { month: 'short', year: '2-digit' })
</script>

<template>
  <PageHeader :title="title" sub="ดูว่าข้อมูลกฎหมายได้รับการตรวจสอบความถูกต้องครั้งล่าสุดเมื่อใด" :crumbs="[{ label: 'หน้าหลัก', to: { name: 'home' } }, { label: title }]" />
  <div class="card tight">
    <FormField id="lt-law" label="เลือกกฎหมาย" required><LawSelect id="lt-law" :model-value="lawId" @update:model-value="id => setQuery({ law: id })" /></FormField>
  </div>

  <template v-if="last">
    <section class="card" aria-labelledby="h-ld">
      <span class="cap muted">วันที่ตรวจสอบความถูกต้องล่าสุด</span>
      <div class="datebig">
        <div class="cal" aria-hidden="true"><b class="num">{{ day(last.verifiedAt) }}</b><span>{{ monthYear(last.verifiedAt) }}</span></div>
        <div class="stack s8">
          <span id="h-ld" class="dtxt num">{{ fmtDL(last.verifiedAt) }}</span>
          <div class="row" style="gap:8px">
            <VerificationBadge v-if="last.result === 'pass'" status="pass" extra="ผ่าน" /><VerificationBadge v-else status="fail" />
            <span class="t2 cap">{{ TARGET_LABEL[last.target] }}{{ last.versionNo ? ` · ฉบับที่ ${last.versionNo}` : '' }} · โดย {{ last.verifiedBy }}</span>
          </div>
        </div>
      </div>
      <div class="grid2">
        <div class="card tight" style="background:var(--subtle)"><span class="cap muted">วันที่ปรับปรุงข้อมูลล่าสุด (ไม่ใช่วันที่ตรวจสอบ)</span><span class="strong num">{{ fmtDT(law.updatedAt) }}</span></div>
        <div class="card tight" style="background:var(--subtle)"><span class="cap muted">ฉบับปัจจุบัน</span><span class="strong">ฉบับที่ {{ cur.no }} · มีผลใช้บังคับ {{ fmtD(cur.effectiveOn) }}</span></div>
      </div>
      <InfoBanner v-if="new Date(law.updatedAt) > new Date(last.verifiedAt)" tone="warn" icon="clock" title="ข้อมูลถูกปรับปรุงหลังการตรวจสอบครั้งล่าสุด" message="ส่วนที่แก้ไขอยู่ระหว่างรอตรวจสอบซ้ำ ดูสถานะแต่ละส่วนในตารางด้านล่าง" />
    </section>
    <section class="card" aria-labelledby="h-parts">
      <h2 id="h-parts">สถานะการตรวจสอบแต่ละส่วน</h2>
      <div class="tbl-wrap cards">
        <table class="tbl cards">
          <thead><tr><th>ข้อมูล</th><th>สถานะ</th><th>ตรวจสอบล่าสุด</th></tr></thead>
          <tbody>
            <tr v-for="p in parts" :key="p.label">
              <td class="name" data-label="ข้อมูล">{{ p.label }}</td>
              <td data-label="สถานะ"><VerificationBadge :status="p.check.status" /></td>
              <td data-label="ตรวจสอบล่าสุด" class="num">{{ p.check.last ? fmtD(p.check.last.verifiedAt) : 'ยังไม่มี' }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <div class="actions"><BaseButton variant="outline" icon="history" :to="{ name: 'vhistory', query: { law: law.id } }">ดูประวัติการตรวจสอบทั้งหมด</BaseButton></div>
    </section>
  </template>
  <StateBlock v-else title="ยังไม่มีประวัติการตรวจสอบความถูกต้อง" :message="`กฎหมายนี้ยังไม่เคยได้รับการตรวจสอบ ข้อมูลปรับปรุงล่าสุดเมื่อ ${fmtD(law.updatedAt)} แต่ยังไม่มีวันที่ตรวจสอบ`">
    <BaseButton v-if="canVerify" icon="clipboard-check" :to="{ name: 'verify', query: { law: law.id, target: 'main' } }">ไปตรวจสอบข้อมูลนี้</BaseButton>
  </StateBlock>
</template>
