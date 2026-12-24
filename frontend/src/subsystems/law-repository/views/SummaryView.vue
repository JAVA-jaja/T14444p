<script setup>
/* 3.5 Plain-language summary per version. The latest summary shows only when it passed verification;
   older summaries can be read and are clearly marked as old. */
import { computed } from 'vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import LawSelect from '@/subsystems/law-repository/components/LawSelect.vue'
import SummaryBody from '@/subsystems/law-repository/components/SummaryBody.vue'
import VerificationBadge from '@/subsystems/law-repository/components/VerificationBadge.vue'
import { useLawQuery } from '@/subsystems/law-repository/composables/useLawQuery'
import { currentVersion, versionsDesc, summaryOf, verificationStatus } from '@/subsystems/law-repository/store/repository'
import OfficialSourceBadge from '@/subsystems/law-repository/components/OfficialSourceBadge.vue'
import { useLawReader } from '@/subsystems/law-repository/composables/useLawReader'
import { fmtD, fmtDL } from '@/shared/utils/format'

const { lawId, law, setQuery, route } = useLawQuery()
const { readLaw } = useLawReader()
const cur = computed(() => currentVersion(law.value))
const selNo = computed(() => { const n = Number(route.query.ver); return law.value.versions.some(v => v.no === n) ? n : cur.value.no })
const isCurrent = computed(() => selNo.value === cur.value.no)
const summary = computed(() => summaryOf(law.value.id, selNo.value))
const check = computed(() => (summary.value ? verificationStatus(law.value.id, 'summary', selNo.value) : { status: 'none' }))
const verifiedOld = computed(() => versionsDesc(law.value).find(v => v.no !== cur.value.no && summaryOf(law.value.id, v.no) && verificationStatus(law.value.id, 'summary', v.no).status === 'pass'))
const options = computed(() => versionsDesc(law.value).map(v => {
  const s = summaryOf(law.value.id, v.no)
  return { v, has: !!s, status: s ? verificationStatus(law.value.id, 'summary', v.no).status : null }
}))
const pickVersion = no => setQuery({ ver: no })
const pickLaw = id => setQuery({ law: id, ver: undefined })
</script>

<template>
  <PageHeader title="สรุปกฎหมาย" sub="สรุปด้วยภาษาที่เข้าใจง่าย เพื่อช่วยให้เข้าใจสาระสำคัญ ไม่ใช้แทนตัวบทกฎหมาย"
              :crumbs="[{ label: 'หน้าหลัก', to: { name: 'home' } }, { label: 'รายละเอียดกฎหมาย', to: { name: 'law', params: { id: lawId } } }, { label: 'สรุปกฎหมาย' }]">
    <template #actions><BaseButton variant="outline" icon="external-link" :href="law.sourceUrl">เปิดแหล่งที่มาต้นฉบับ</BaseButton></template>
  </PageHeader>

  <div class="card tight">
    <FormField id="sum-law" label="กฎหมายที่ต้องการอ่านสรุป"><LawSelect id="sum-law" :model-value="lawId" @update:model-value="pickLaw" /></FormField>
  </div>

  <div class="split">
    <div class="stack">
      <template v-if="isCurrent">
        <template v-if="summary && check.status === 'pass'">
          <InfoBanner tone="ok" icon="check-circle" title="สรุปฉบับล่าสุดที่ผ่านการตรวจสอบแล้ว" :message="`สรุปนี้ตรงกับกฎหมายฉบับที่ ${cur.no} (ฉบับปัจจุบัน) · ตรวจสอบเมื่อ ${fmtDL(check.last.verifiedAt)}`" />
          <SummaryBody :law="law" :summary="summary" :check="check" />
        </template>
        <template v-else>
          <InfoBanner tone="neu" icon="minus-circle" title="ยังไม่มีสรุปฉบับล่าสุดที่ผ่านการตรวจสอบ"
                      :message="summary ? `สรุปของฉบับที่ ${cur.no} มีแล้วแต่ยังไม่ผ่านการตรวจสอบ ระบบจึงยังไม่แสดงเป็นสรุปที่ตรวจสอบแล้ว` : `กฎหมายฉบับที่ ${cur.no} ยังไม่มีสรุป`" />
          <StateBlock kind="waiting" title="สรุปฉบับล่าสุดยังไม่พร้อมให้อ่าน" :message="`เมื่อผู้ตรวจสอบยืนยันความถูกต้องแล้ว สรุปจะแสดงที่นี่พร้อมวันที่ตรวจสอบ ระหว่างนี้คุณอ่านเนื้อหาฉบับเต็มได้${verifiedOld ? ' หรือเลือกอ่านสรุปฉบับเก่า' : ''}`">
            <BaseButton icon="file-text" :to="readLaw(law.id, cur.no)">อ่านเนื้อหาฉบับเต็ม</BaseButton>
            <BaseButton v-if="verifiedOld" variant="outline" icon="history" @click="pickVersion(verifiedOld.no)">อ่านสรุปฉบับเก่า (ฉบับที่ {{ verifiedOld.no }})</BaseButton>
          </StateBlock>
        </template>
      </template>
      <template v-else>
        <InfoBanner tone="warn" icon="history" title="คุณกำลังอ่านสรุปฉบับเก่า ไม่ใช่ฉบับล่าสุด" :message="`สรุปนี้จัดทำสำหรับกฎหมายฉบับที่ ${selNo} ซึ่งไม่ใช่ฉบับปัจจุบันแล้ว ข้อมูลบางส่วนอาจเปลี่ยนไป`" />
        <SummaryBody v-if="summary" :law="law" :summary="summary" :check="check" />
        <StateBlock v-else title="ฉบับนี้ไม่มีสรุป" message="เลือกฉบับอื่นจากรายการด้านขวา" />
      </template>
    </div>

    <aside class="stack">
      <section class="card" aria-labelledby="h-vpick">
        <h3 id="h-vpick">เลือกฉบับสรุปที่ต้องการอ่าน</h3>
        <div class="stack s8" role="radiogroup" aria-labelledby="h-vpick">
          <label v-for="o in options" :key="o.v.no" class="choice" :aria-disabled="!o.has || null">
            <input type="radio" name="sumv" :value="o.v.no" :checked="o.v.no === selNo" :disabled="!o.has" @change="pickVersion(o.v.no)">
            <span class="stack" style="gap:4px">
              <span class="strong">ฉบับที่ {{ o.v.no }} · {{ o.v.no === cur.no ? 'ปัจจุบัน' : 'ฉบับเก่า' }}</span>
              <span class="cap t2 num">ใช้บังคับ {{ fmtD(o.v.effectiveOn) }}</span>
              <VerificationBadge v-if="o.has" :status="o.status" />
              <span v-else class="cap muted">ไม่มีสรุปสำหรับฉบับนี้</span>
            </span>
          </label>
        </div>
      </section>
      <section class="card tight">
        <h3>แหล่งที่มาต้นฉบับ</h3>
        <p class="t2 cap">{{ law.source }} <OfficialSourceBadge :law="law" /></p>
        <BaseButton variant="outline" icon="external-link" :href="law.sourceUrl">เปิดเอกสารต้นฉบับ</BaseButton>
      </section>
    </aside>
  </div>
</template>
