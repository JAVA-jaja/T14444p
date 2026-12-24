<script setup>
/* Plain-language summary of one law version. Shows a warning when it has not passed verification —
   an unverified summary is never labelled as verified. */
import AppIcon from '@/shared/ui/AppIcon.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import VersionBadge from '@/subsystems/law-repository/components/VersionBadge.vue'
import VerificationBadge from '@/subsystems/law-repository/components/VerificationBadge.vue'
import { LAW_USE_MOCK } from '@/subsystems/law-repository/services/lawRepositoryApi'
import { fmtD } from '@/shared/utils/format'

defineProps({
  law: { type: Object, required: true },
  summary: { type: Object, required: true },
  check: { type: Object, required: true } // result of verificationStatus()
})
</script>

<template>
  <article class="card" :aria-label="`สรุปกฎหมาย ฉบับที่ ${summary.versionNo}`">
    <div class="row" style="gap:8px">
      <VersionBadge :law="law" :no="summary.versionNo" for-summary />
      <VerificationBadge :status="check.status" :extra="check.status === 'pass' ? fmtD(check.last.verifiedAt) : ''" />
    </div>
    <InfoBanner v-if="check.status !== 'pass'" tone="warn" icon="alert-circle" title="สรุปนี้ยังไม่ผ่านการตรวจสอบความถูกต้อง" message="โปรดใช้ข้อมูลด้วยความระมัดระวัง และตรวจสอบกับเนื้อหาฉบับเต็ม" />
    <section v-for="s in summary.sections" :key="s.title" class="stack s8">
      <h3>{{ s.title }}</h3>
      <p class="big" style="white-space:pre-line;max-width:68ch">{{ s.body }}</p>
    </section>
    <p class="cap t2 row" style="gap:8px;background:var(--subtle);border-radius:8px;padding:12px;flex-wrap:nowrap;align-items:flex-start">
      <AppIcon name="info" :size="16" /><span>{{ LAW_USE_MOCK ? 'ข้อความนี้เป็นข้อมูลสาธิต' : 'ข้อความนี้เป็นสรุปที่ทีมจัดทำ' }} ไม่ใช่สรุปกฎหมายทางการ หากต้องการข้อความที่ถูกต้องตามกฎหมาย โปรดอ่านจากแหล่งที่มาต้นฉบับ</span>
    </p>
  </article>
</template>
