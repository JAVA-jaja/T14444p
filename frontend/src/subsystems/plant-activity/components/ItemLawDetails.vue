<script setup>
/* Where one requirement of a check result comes from: its version, the summary from the law text, the legal references
   with the law's own words, and who published and reviewed it. Shown in a pop-up on screen and in full on paper. */
import { useRouter } from 'vue-router'
import AppIcon from '@/shared/ui/AppIcon.vue'
import CitedSummary from './CitedSummary.vue'
import { useDetailQuery } from '@/shared/composables/useDetailQuery'
import { JURISDICTION, SUMMARY_LABEL, EXPERT_REVIEW } from '@/subsystems/plant-activity/config/lookups'
import { hostOf, isGovernmentHost, isOfficialText } from '@/subsystems/plant-activity/lib/citations'
import { fmtD } from '@/shared/utils/format'

defineProps({
  it: { type: Object, required: true },
  idPrefix: { type: String, required: true }
})
/* Law references open ระบบคลังกฎหมายและมาตรฐาน only when that subsystem is installed in this app. */
const hasLawPage = useRouter().hasRoute('law')
const { link: readLaw } = useDetailQuery('read')
/* Where a reference can be read in its official form: the law's source (Office of the Council of State) or the link. */
const officialLink = ref => ref.law?.sourceUrl || ref.url || null
const officialHost = ref => hostOf(officialLink(ref))
const sectionLabels = ref => (ref.sections || []).map(s => s.label).join(', ')
</script>

<template>
  <div class="stack s12">
    <div class="tags num">
      <span class="tag">{{ JURISDICTION[it.jurisdiction] }}{{ it.countryName ? ` · ${it.countryName}` : '' }}</span>
      <span class="tag">รหัส {{ it.code }}</span><span class="tag">ฉบับที่ {{ it.versionNo }}</span><span class="tag" title="วันที่ผู้ดูแลระบบกำหนดให้ข้อกำหนดฉบับนี้เริ่มใช้ในระบบ ไม่ใช่วันที่กฎหมายมีผล">ข้อกำหนดฉบับนี้ใช้ตั้งแต่ {{ fmtD(it.effectiveFrom) }}</span>
    </div>
    <div v-if="it.plainSummary" class="stack s8">
      <div class="row" style="gap:8px"><span class="ftag">สรุปเงื่อนไขจากตัวบท</span><span class="badge b-neu">{{ SUMMARY_LABEL }}</span></div>
      <CitedSummary :text="it.conditions" :references="it.references" :terms="it.terms" :id-prefix="`${idPrefix}-${it.requirementId}`" />
    </div>
    <p v-if="it.references.some(x => x.sections?.length) || it.terms?.length" class="cap t2">กดที่เลขมาตราหรือคำที่ขีดเส้นประ เพื่อดูถ้อยคำและความหมายในกฎหมาย ถ้าข้อความสรุปต่างจากตัวบท ให้ยึดตัวบท</p>
    <div class="stack s8">
      <span class="ftag">แหล่งอ้างอิงกฎหมาย</span>
      <ul v-if="it.references.length" class="doclist">
        <li v-for="ref in it.references" :key="ref.title" class="ref-li">
          <RouterLink v-if="ref.kind === 'law' && ref.lawId && hasLawPage" :to="readLaw(ref.lawId)">{{ ref.title }}</RouterLink>
          <a v-else-if="ref.url" :href="ref.url" target="_blank" rel="noopener">{{ ref.title }} <AppIcon name="external-link" :size="14" /></a>
          <span v-else>{{ ref.title }}</span>
          <span v-if="ref.section"> · {{ ref.section }}</span>
          <span class="cap t2"> · {{ ref.kind === 'law' ? 'ระบบคลังกฎหมายและมาตรฐาน' : 'แหล่งภายนอก' }}</span>
          <div v-if="ref.law" class="cap t2 ref-meta">
            <span v-if="ref.law.versionNo">ฉบับที่ {{ ref.law.versionNo }} ในคลังกฎหมาย</span>
            <span v-if="ref.law.effectiveOn"> · ถ้อยคำมีผลใช้บังคับ {{ fmtD(ref.law.effectiveOn) }}</span>
            <span v-if="ref.law.status"> · สถานะ {{ ref.law.status }}</span>
            <span v-if="ref.law.changeNote" class="ref-note">ที่มาของฉบับนี้: {{ ref.law.changeNote }}</span>
          </div>
          <div v-if="officialLink(ref)" class="cap t2 ref-meta">
            ต้นฉบับทางราชการ:
            <a :href="officialLink(ref)" target="_blank" rel="noopener">{{ ref.law?.source || officialHost(ref) }} <AppIcon name="external-link" :size="14" /></a>
            <span v-if="isOfficialText(ref.law)" class="badge b-sage" style="margin-left:6px" :title="`ข้อความตัวบทนำเข้าจาก ${officialHost(ref)}`">ตัวบทจากแหล่งทางราชการ</span>
            <span v-else-if="isGovernmentHost(officialHost(ref))" class="badge b-sage" style="margin-left:6px">เว็บไซต์หน่วยงานรัฐ ({{ officialHost(ref) }})</span>
          </div>
          <details v-if="ref.sections?.length" class="law-details">
            <summary>ดูถ้อยคำในกฎหมาย ({{ sectionLabels(ref) }})</summary>
            <div v-for="s in ref.sections" :key="s.key" class="stack s8">
              <span class="cap strong">{{ s.label }}</span>
              <blockquote>{{ s.text }}</blockquote>
            </div>
          </details>
        </li>
      </ul>
      <p v-else class="cap t2">ไม่มีข้อมูลแหล่งอ้างอิงกฎหมายที่เกี่ยวข้อง</p>
    </div>
    <div class="provenance cap t2">
      <span class="ftag">ที่มาและการตรวจทานของข้อมูลนี้</span>
      <ul class="doclist">
        <li v-if="it.publishedAt">เรียบเรียงและเผยแพร่โดยผู้ดูแลระบบ{{ it.publishedBy ? ` (${it.publishedBy})` : '' }} เมื่อ {{ fmtD(it.publishedAt) }}</li>
        <li v-if="it.lawsReviewedAt">ทบทวนการเปลี่ยนแปลงของกฎหมายที่อ้างอิงล่าสุด {{ fmtD(it.lawsReviewedAt) }}</li>
        <li>{{ EXPERT_REVIEW }}</li>
      </ul>
    </div>
  </div>
</template>
