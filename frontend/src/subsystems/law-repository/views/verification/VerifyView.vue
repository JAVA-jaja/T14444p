<script setup>
/* 3.6 Verifier reads the item and records the result, note, verifier and date.
   The system never verifies or approves automatically. */
import { computed, nextTick, ref, watch } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import LawSelect from '@/subsystems/law-repository/components/LawSelect.vue'
import LawStatusBadge from '@/subsystems/law-repository/components/LawStatusBadge.vue'
import VersionBadge from '@/subsystems/law-repository/components/VersionBadge.vue'
import VerificationBadge from '@/subsystems/law-repository/components/VerificationBadge.vue'
import TopicTags from '@/subsystems/law-repository/components/TopicTags.vue'
import PlantTags from '@/subsystems/law-repository/components/PlantTags.vue'
import { useLawQuery } from '@/subsystems/law-repository/composables/useLawQuery'
import { useSession } from '@/shared/auth/session'
import { toast, confirmDialog, saveFailed } from '@/shared/composables/useFeedback'
import { currentVersion, versionsDesc, summariesOf, verificationStatus, actions } from '@/subsystems/law-repository/store/repository'
import { TARGET_LABEL } from '@/subsystems/law-repository/config/lookups'
import { fmtD, fmtDL, fmtDT, nowISO } from '@/shared/utils/format'
import { hostOf } from '@/subsystems/law-repository/lib/officialSource'

const { lawId, law, setQuery, route } = useLawQuery()
const { user } = useSession()
const target = computed(() => (['main', 'version', 'summary'].includes(route.query.target) ? route.query.target : 'main'))
const cur = computed(() => currentVersion(law.value))
const sums = computed(() => summariesOf(law.value.id))
const verNo = computed(() => {
  const n = Number(route.query.ver)
  if (target.value === 'version') return law.value.versions.some(v => v.no === n) ? n : cur.value.no
  if (target.value === 'summary') return sums.value.some(s => s.versionNo === n) ? n : (sums.value[0]?.versionNo ?? null)
  return null
})
const version = computed(() => law.value.versions.find(v => v.no === verNo.value))
const summary = computed(() => sums.value.find(s => s.versionNo === verNo.value))
/* The original text to compare against. The source link is stored with the current version only. */
const sourceFor = no => (law.value.sourceUrl ? { url: law.value.sourceUrl, host: hostOf(law.value.sourceUrl), current: no === cur.value.no } : null)
const check = computed(() => (target.value === 'summary' && !verNo.value ? { status: 'none', records: [] } : verificationStatus(law.value.id, target.value, verNo.value)))

const result = ref('')
const note = ref('')
const err = ref({})
watch(() => [lawId.value, target.value, verNo.value], () => { result.value = ''; note.value = ''; err.value = {} })

async function submit () {
  const e = {}
  if (!result.value) e.result = 'กรุณาเลือกผลการตรวจสอบ'
  if (result.value === 'fail' && note.value.trim().length < 5) e.note = 'กรุณาระบุสิ่งที่ต้องแก้ไข (อย่างน้อย 5 ตัวอักษร)'
  err.value = e
  if (Object.keys(e).length) { await nextTick(); document.querySelector('.has-err input, .has-err textarea')?.focus(); return }
  const label = TARGET_LABEL[target.value] + (target.value !== 'main' ? ` · ฉบับที่ ${verNo.value}` : '')
  const ok = await confirmDialog({
    title: 'ยืนยันการบันทึกผลการตรวจสอบ', icon: 'clipboard-check', okLabel: 'ยืนยันและบันทึกผล',
    intro: 'ผลนี้มาจากการพิจารณาของคุณ และจะแสดงเป็นวันที่ตรวจสอบล่าสุดของข้อมูลนี้',
    rows: [['กฎหมาย', law.value.name], ['ข้อมูลที่ตรวจสอบ', label], ['ผลการตรวจสอบ', result.value === 'pass' ? 'ผ่าน — ข้อมูลถูกต้อง' : 'ไม่ผ่าน — ต้องแก้ไข'],
      ['หมายเหตุ', note.value.trim() || '–'], ['ผู้ตรวจสอบ', user.value.name], ['วันที่ตรวจสอบ', fmtDT(nowISO())]]
  })
  if (!ok) return
  try {
    await actions.recordVerification({ lawId: law.value.id, target: target.value, versionNo: verNo.value, result: result.value, note: note.value.trim() })
    toast('ok', 'บันทึกผลการตรวจสอบแล้ว', `${label} · ${law.value.name}`)
    result.value = ''; note.value = ''
  } catch (e2) { saveFailed(e2) }
}
const setTarget = t => setQuery({ target: t, ver: undefined })
const clearResultError = () => { const { result: _r, ...rest } = err.value; err.value = rest }
</script>

<template>
  <PageHeader title="ตรวจสอบความถูกต้อง" sub="อ่านข้อมูลแล้วบันทึกผลการพิจารณาของคุณ ระบบไม่ตรวจสอบหรืออนุมัติอัตโนมัติ"
              :crumbs="[{ label: 'หน้าหลัก', to: { name: 'home' } }, { label: 'รายการข้อมูลที่ต้องตรวจสอบ', to: { name: 'worklist' } }, { label: 'ตรวจสอบความถูกต้อง' }]" />

  <div class="card tight">
    <div class="grid2">
      <FormField id="vf-law" label="กฎหมาย" required><LawSelect id="vf-law" :model-value="lawId" @update:model-value="id => setQuery({ law: id, ver: undefined })" /></FormField>
      <div class="field">
        <span class="lbl">ข้อมูลที่ต้องการตรวจสอบ</span>
        <div class="seg" role="group" aria-label="ประเภทข้อมูล">
          <button v-for="[k, l] in [['main', 'ข้อมูลหลัก'], ['version', 'เนื้อหาเวอร์ชัน'], ['summary', 'สรุปกฎหมาย']]" :key="k" type="button" :aria-pressed="target === k" @click="setTarget(k)">{{ l }}</button>
        </div>
      </div>
    </div>
    <FormField v-if="target === 'version'" id="vf-ver" label="เลือกเวอร์ชัน">
      <select id="vf-ver" class="select" :value="verNo" @change="setQuery({ ver: Number($event.target.value) })">
        <option v-for="v in versionsDesc(law)" :key="v.no" :value="v.no">ฉบับที่ {{ v.no }}{{ v.no === cur.no ? ' (ฉบับปัจจุบัน)' : ' (ฉบับเก่า)' }}</option>
      </select>
    </FormField>
    <FormField v-if="target === 'summary' && sums.length" id="vf-sver" label="เลือกสรุปของเวอร์ชัน">
      <select id="vf-sver" class="select" :value="verNo" @change="setQuery({ ver: Number($event.target.value) })">
        <option v-for="s in sums" :key="s.versionNo" :value="s.versionNo">สรุปของฉบับที่ {{ s.versionNo }}{{ s.versionNo === cur.no ? ' (ฉบับปัจจุบัน)' : ' (ฉบับเก่า)' }}</option>
      </select>
    </FormField>
  </div>

  <div class="split">
    <section class="card" aria-labelledby="h-rev">
      <div class="row"><h2 id="h-rev">ข้อมูลที่กำลังตรวจสอบ: {{ TARGET_LABEL[target] }}</h2><span class="spacer" /><VerificationBadge :status="check.status" /></div>
      <dl v-if="target === 'main'" class="kv">
        <div><dt>ชื่อกฎหมาย</dt><dd>{{ law.name }}</dd></div>
        <div><dt>ประเภทกฎหมาย</dt><dd>{{ law.type }}</dd></div>
        <div><dt>สถานะ</dt><dd><LawStatusBadge :status="law.status" /></dd></div>
        <div><dt>แหล่งที่มา</dt><dd><a :href="law.sourceUrl" target="_blank" rel="noopener">{{ law.source }} <AppIcon name="external-link" :size="14" /></a></dd></div>
        <div><dt>หัวข้อ</dt><dd><TopicTags :ids="law.topicIds" /></dd></div>
        <div><dt>พืชที่เชื่อมโยง</dt><dd><PlantTags :plants="law.plants" /></dd></div>
        <div style="grid-column:1/-1"><dt>รายละเอียดโดยย่อ</dt><dd style="font-weight:400">{{ law.description }}</dd></div>
      </dl>
      <template v-else-if="target === 'version' && version">
        <div class="row cap t2 num" style="gap:24px"><VersionBadge :law="law" :no="version.no" /><span>ประกาศ {{ fmtDL(version.publishedOn) }}</span><span>มีผลใช้บังคับ {{ fmtDL(version.effectiveOn) }}</span></div>
        <p v-if="sourceFor(version.no)" class="src-link cap"><AppIcon name="external-link" :size="14" />
          <a :href="sourceFor(version.no).url" target="_blank" rel="noopener">เปิดตัวบทต้นฉบับเพื่อเทียบ ({{ sourceFor(version.no).host }})</a>
          <span v-if="!sourceFor(version.no).current" class="t2"> · ลิงก์นี้เป็นของฉบับปัจจุบัน</span>
        </p>
        <div class="legal" style="max-height:440px;overflow:auto;border:1px solid var(--border);border-radius:8px;padding:20px">{{ version.content }}</div>
      </template>
      <template v-else-if="target === 'summary'">
        <template v-if="summary">
          <div class="row" style="gap:8px"><VersionBadge :law="law" :no="summary.versionNo" /><span class="cap t2">ปรับปรุงสรุป {{ fmtD(summary.updatedAt) }}</span></div>
        <p v-if="sourceFor(summary.versionNo)" class="src-link cap"><AppIcon name="external-link" :size="14" />
          <a :href="sourceFor(summary.versionNo).url" target="_blank" rel="noopener">เปิดตัวบทต้นฉบับเพื่อเทียบ ({{ sourceFor(summary.versionNo).host }})</a>
          <span v-if="!sourceFor(summary.versionNo).current" class="t2"> · ลิงก์นี้เป็นของฉบับปัจจุบัน</span>
        </p>
          <div v-for="s in summary.sections" :key="s.title" class="stack s8"><h3>{{ s.title }}</h3><p class="big" style="white-space:pre-line">{{ s.body }}</p></div>
        </template>
        <StateBlock v-else title="กฎหมายนี้ยังไม่มีสรุป" message="เลือกประเภทข้อมูลอื่นเพื่อตรวจสอบ" />
      </template>
    </section>

    <aside class="stack">
      <form class="card" novalidate aria-labelledby="h-vres" @submit.prevent="submit">
        <h3 id="h-vres">บันทึกผลการตรวจสอบ</h3>
        <fieldset :class="['stack', 's8', { 'has-err': err.result }]" style="border:0;padding:0;margin:0">
          <legend class="strong cap" style="margin-bottom:6px">ผลการตรวจสอบ<span class="req">*</span></legend>
          <label class="choice"><input v-model="result" type="radio" name="vres" value="pass" @change="clearResultError">
            <span class="stack" style="gap:2px"><span class="strong"><AppIcon name="check-circle" :size="16" /> ผ่าน — ข้อมูลถูกต้อง</span><span class="cap t2">ตรงกับแหล่งที่มาต้นฉบับ</span></span></label>
          <label class="choice"><input v-model="result" type="radio" name="vres" value="fail" @change="clearResultError">
            <span class="stack" style="gap:2px"><span class="strong"><AppIcon name="x-circle" :size="16" /> ไม่ผ่าน — ต้องแก้ไข</span><span class="cap t2">ระบุสิ่งที่ต้องแก้ไขในหมายเหตุ</span></span></label>
          <span v-if="err.result" class="errmsg"><AppIcon name="alert-circle" :size="14" />{{ err.result }}</span>
        </fieldset>
        <FormField id="vf-note" label="หมายเหตุการตรวจสอบ" :required="result === 'fail'" :error="err.note" :help="result === 'fail' ? 'จำเป็นเมื่อผลไม่ผ่าน' : 'ไม่บังคับเมื่อผลผ่าน แต่แนะนำให้ระบุ'">
          <textarea id="vf-note" v-model="note" class="textarea" placeholder="เช่น ตรวจเทียบกับราชกิจจานุเบกษาแล้ว ถูกต้องครบทุกมาตรา" />
        </FormField>
        <dl class="kv" style="grid-template-columns:1fr 1fr;background:var(--subtle);border-radius:8px;padding:12px">
          <div><dt>ผู้ตรวจสอบ</dt><dd>{{ user.name }}</dd></div>
          <div><dt>วันที่ตรวจสอบ</dt><dd class="num">{{ fmtD(nowISO()) }}</dd></div>
        </dl>
        <BaseButton type="submit" icon="save" :disabled="target === 'summary' && !verNo">ยืนยันและบันทึกผล</BaseButton>
      </form>
      <section class="card tight">
        <h3>ประวัติของรายการนี้</h3>
        <template v-if="check.records.length">
          <div v-for="r in check.records.slice(0, 4)" :key="r.id" class="stack" style="gap:2px;border-top:1px solid var(--border);padding-top:8px">
            <div class="row" style="gap:8px"><VerificationBadge v-if="r.result === 'pass'" status="pass" extra="ผ่าน" /><VerificationBadge v-else status="fail" /><span class="cap num t2">{{ fmtD(r.verifiedAt) }}</span></div>
            <span class="cap">{{ r.note || '–' }}</span>
            <span class="small muted">โดย {{ r.verifiedBy }}</span>
          </div>
        </template>
        <p v-else class="cap t2">ยังไม่เคยตรวจสอบ</p>
      </section>
    </aside>
  </div>
</template>

<style scoped>
.src-link { display: flex; align-items: center; gap: 6px; margin: 12px 0; }
</style>
