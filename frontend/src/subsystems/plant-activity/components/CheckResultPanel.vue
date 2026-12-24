<script setup>
/* U4: the result of a requirement check — used on the result step, the history detail and the print page.
   Shows the overall verdict (strictest wins), every requirement used with its version, documents,
   legal references, variety status and warnings. When nothing matches it says so, never "no permit needed". */
import { computed, ref } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import DetailDialog from '@/shared/ui/DetailDialog.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import PermitBadge from './PermitBadge.vue'
import CitedSummary from './CitedSummary.vue'
import ItemLawDetails from './ItemLawDetails.vue'
import { activityLabel, PERMIT, VERDICT, DISCLAIMER, SUMMARY_LABEL, PLAIN_LABEL, TODO_LEAD } from '@/subsystems/plant-activity/config/lookups'
import { hostOf, isGovernmentHost, isOfficialText, latestEffectiveOn } from '@/subsystems/plant-activity/lib/citations'
import { fmtD, fmtDT } from '@/shared/utils/format'

const props = defineProps({ result: { type: Object, required: true } })
const lawOf = ref(null) // the requirement whose legal details are open
const r = computed(() => props.result)
const hasDocs = computed(() => r.value.documents.length > 0)
/** A document's form link, only when it points to a government (.go.th) page. */
const formLink = d => (d?.formUrl && /^https?:\/\//i.test(d.formUrl) && isGovernmentHost(hostOf(d.formUrl)) ? d.formUrl : null)
/* One line per requirement that asks for the document, with that requirement's note on it (for example "เฉพาะการแลกเปลี่ยนเพื่อการค้า"); older saved results have only "from". */
const docUses = d => d.uses?.length ? d.uses : (d.from || []).map(code => ({ code, note: d.from.length === 1 ? (d.note || '') : null })) // null = not known
const lawRefs = it => it.references.filter(x => x.kind === 'law')
const otherRefs = it => it.references.filter(x => x.kind !== 'law')
/* null = the registry does not say; never shown as "no" */
const statusText = (v, yes, no, unknown) => (v == null ? unknown : v ? yes : no)
</script>

<template>
  <section class="card" aria-labelledby="h-sel">
    <h2 id="h-sel" style="font-size:18px">ข้อมูลที่ใช้ตรวจสอบ</h2>
    <dl class="kv">
      <div><dt>ชนิดพืช</dt><dd>{{ r.input.plantName }} <span class="cap t2">({{ r.input.plantId }})</span></dd></div>
      <div><dt>กิจกรรม</dt><dd>{{ activityLabel(r.input.activity) }}</dd></div>
      <div v-if="r.input.varietyName"><dt>พันธุ์พืช</dt><dd>{{ r.input.varietyName }}</dd></div>
      <div v-if="r.input.countryName"><dt>ประเทศปลายทาง</dt><dd>{{ r.input.countryName }}</dd></div>
      <div><dt>วันที่เรียกดูผล</dt><dd class="num">{{ fmtDT(r.checkedAt) }}</dd></div>
    </dl>
  </section>

  <section :class="['verdict', r.overall]" aria-labelledby="h-verdict">
    <span class="vi"><AppIcon :name="PERMIT[r.overall].icon" :size="28" /></span>
    <div class="stack s8">
      <span class="cap strong">ผลรวมการตรวจสอบ</span>
      <h2 id="h-verdict">{{ VERDICT[r.overall].title }}</h2>
      <p>{{ VERDICT[r.overall].text }}</p>
      <span v-if="r.items.length" class="cap t2">คำนวณจากข้อกำหนด {{ r.items.length }} รายการ ·
        <template v-for="(k, i) in ['required', 'conditional', 'not_required'].filter(k => r.items.some(x => x.permit === k))" :key="k">{{ i ? ' · ' : '' }}{{ PERMIT[k].label }} {{ r.items.filter(x => x.permit === k).length }}</template>
      </span>
    </div>
  </section>

  <InfoBanner v-for="w in r.warnings" :key="w" tone="warn" icon="alert-circle" title="ข้อมูลไม่เพียงพอหรือมีเงื่อนไขเพิ่มเติม" :message="w" />

  <section v-if="r.varietyStatus" class="card tight" aria-labelledby="h-vstat">
    <h3 id="h-vstat">สถานะพันธุ์พืชจากทะเบียนพันธุ์พืช</h3>
    <div class="row" style="gap:8px">
      <b>{{ r.varietyStatus.name }}</b>
      <span v-if="r.varietyStatus.registryStatus" class="badge b-sage">{{ r.varietyStatus.registryStatus }}</span>
      <span :class="['badge', r.varietyStatus.registered ? 'b-ok' : 'b-neu']">{{ statusText(r.varietyStatus.registered, 'ขึ้นทะเบียนแล้ว', 'ยังไม่ขึ้นทะเบียน', 'ไม่มีข้อมูลการขึ้นทะเบียน') }}</span>
      <span :class="['badge', r.varietyStatus.protected ? 'b-warn' : 'b-neu']">{{ statusText(r.varietyStatus.protected, 'เป็นพันธุ์ที่ได้รับความคุ้มครอง', 'ไม่ได้รับความคุ้มครอง', 'ไม่มีข้อมูลการคุ้มครอง') }}</span>
    </div>
    <p v-if="r.varietyStatus.registered == null || r.varietyStatus.protected == null" class="cap">ทะเบียนพันธุ์พืชไม่มีข้อมูลบางรายการ ควรตรวจกับกรมวิชาการเกษตรก่อนดำเนินการ</p>
    <p class="cap t2">ระบบนี้อ่านสถานะจากระบบทะเบียนพันธุ์พืชเท่านั้น ไม่ได้ดำเนินการจดทะเบียนหรือขึ้นทะเบียนพันธุ์</p>
  </section>

  <section v-if="r.items.length" class="stack s12" aria-labelledby="h-items">
    <h2 id="h-items" style="font-size:18px">ข้อกำหนดที่นำมาคำนวณ ({{ r.items.length }} รายการ)</h2>
    <article v-for="it in r.items" :key="it.requirementId" class="req-item">
      <div class="rh">
        <h3>{{ it.title }}</h3>
        <PermitBadge :value="it.permit" />
      </div>
      <InfoBanner v-if="it.lawAlerts?.length" tone="warn" icon="alert-circle" title="กฎหมายที่อ้างอิงมีการเปลี่ยนแปลงหลังผู้ดูแลระบบทบทวนข้อกำหนดนี้"
                  :message="`${it.lawAlerts.map(a => `${a.lawName}: ${a.message}`).join(' · ')} — ผู้ดูแลระบบยังไม่ได้ทบทวนข้อกำหนดนี้ ควรตรวจกับตัวบทล่าสุดก่อนใช้`" />

      <!-- 1. what the farmer has to do: the plain summary, or (without one) the summary from the law text -->
      <div v-if="it.plainSummary" class="todo stack s8">
        <h4 class="todo-h"><AppIcon name="clipboard-check" :size="20" />สิ่งที่คุณต้องรู้และต้องทำ</h4>
        <CitedSummary list :text="it.plainSummary" :references="it.references" :terms="it.terms" :id-prefix="`plain-${it.requirementId}`" />
        <span class="cap t2">{{ PLAIN_LABEL }}</span>
      </div>
      <div v-else class="todo stack s8">
        <h4 class="todo-h"><AppIcon name="clipboard-check" :size="20" />{{ TODO_LEAD[it.permit] }}</h4>
        <CitedSummary :text="it.conditions" :references="it.references" :terms="it.terms" :id-prefix="`law-${it.requirementId}`" />
        <span class="cap t2">{{ SUMMARY_LABEL }}</span>
      </div>

      <!-- 2. documents as a checklist -->
      <div v-if="it.documents.length" class="stack s8">
        <h4 class="todo-h"><AppIcon name="file-text" :size="20" />เอกสารที่ต้องเตรียม</h4>
        <ul class="checklist">
          <li v-for="d in it.documents" :key="d.name">
            <AppIcon name="check-square" :size="18" />
            <div><a v-if="formLink(d)" :href="formLink(d)" target="_blank" rel="noopener" class="strong" :title="`เปิดแบบฟอร์มบนเว็บไซต์ ${hostOf(formLink(d))}`">{{ d.name }} <AppIcon name="external-link" :size="14" /></a><span v-else class="strong">{{ d.name }}</span><span v-if="d.mandatory === false" class="badge b-neu" style="margin-left:6px">ไม่บังคับ</span>
              <span v-if="d.note || d.issuingAgency" class="cap t2 doc-sub">{{ [d.note, d.issuingAgency ? `ออกโดย ${d.issuingAgency}` : ''].filter(Boolean).join(' · ') }}</span>
              <span v-if="formLink(d)" class="cap doc-sub"><a :href="formLink(d)" target="_blank" rel="noopener">ดูแบบฟอร์ม</a> <span class="badge b-sage">แบบฟอร์มจากเว็บไซต์หน่วยงานรัฐ ({{ hostOf(formLink(d)) }})</span></span></div>
          </li>
        </ul>
      </div>

      <!-- 3. one line on where this comes from -->
      <p class="trust-line cap">
        <AppIcon name="shield-check" :size="16" />
        <span>อ้างอิงกฎหมาย {{ lawRefs(it).length }} ฉบับ<template v-if="lawRefs(it).some(x => isOfficialText(x.law))"> · ตัวบทจากสำนักงานคณะกรรมการกฤษฎีกา</template><template v-if="latestEffectiveOn(it.references)"> · กฎหมายที่อ้างอิงมีผลใช้บังคับ {{ fmtD(latestEffectiveOn(it.references)) }}</template><template v-if="otherRefs(it).length"> · เอกสารประกอบ {{ otherRefs(it).length }} รายการ</template></span>
      </p>

      <!-- 4. everything else: a pop-up on screen, in full on paper -->
      <div class="no-print"><BaseButton variant="outline" icon="scale" @click="lawOf = it">ที่มาและรายละเอียดตามกฎหมาย</BaseButton></div>
      <div class="print-only"><ItemLawDetails :it="it" id-prefix="print" /></div>
    </article>
  </section>

  <section v-if="r.items.length" class="card" aria-labelledby="h-docs">
    <h2 id="h-docs" style="font-size:18px">สรุปเอกสารที่ต้องเตรียมทั้งหมด</h2>
    <ul v-if="hasDocs" class="doclist">
      <li v-for="d in r.documents" :key="d.name">{{ d.name }}<span v-if="d.mandatory === false" class="badge b-neu" style="margin-left:6px">ไม่บังคับ</span>
        <span v-if="d.issuingAgency" class="cap t2"> · ออกโดย {{ d.issuingAgency }}</span>
        <a v-if="formLink(d)" :href="formLink(d)" target="_blank" rel="noopener" class="cap"> · แบบฟอร์ม ({{ hostOf(formLink(d)) }}) <AppIcon name="external-link" :size="14" /></a>
        <ul class="doc-uses cap t2">
          <li v-for="u in docUses(d)" :key="u.code">
            ตามข้อกำหนด {{ u.code }}<template v-if="u.note">: <span class="strong">{{ u.note }}</span></template>
          </li>
        </ul></li>
    </ul>
    <p v-else class="t2">ไม่มีข้อมูลเอกสารที่จำเป็นในรายการข้อกำหนดที่พบ</p>
  </section>

  <p class="cap t2 row" style="gap:8px;background:var(--subtle);border-radius:8px;padding:12px;flex-wrap:nowrap;align-items:flex-start">
    <AppIcon name="info" :size="16" /><span>{{ DISCLAIMER }}</span>
  </p>

  <DetailDialog v-if="lawOf" title="ที่มาและรายละเอียดตามกฎหมาย" :sub="lawOf.title" @close="lawOf = null">
    <template #tags><PermitBadge :value="lawOf.permit" /></template>
    <ItemLawDetails :it="lawOf" id-prefix="law" />
  </DetailDialog>
</template>
