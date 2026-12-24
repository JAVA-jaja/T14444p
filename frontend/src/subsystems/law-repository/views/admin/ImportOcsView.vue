<script setup>
/* Admin: import a real law from the law database of สำนักงานคณะกรรมการกฤษฎีกา (searchlaw.ocs.go.th).
   1. search by name → 2. read the full text → 3. import as a new law or as a new version of a law already here.
   The backend fetches the text again on import. The law then waits for verification like any new data. */
import { computed, nextTick, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import PaginationBar from '@/shared/ui/PaginationBar.vue'
import LawStatusBadge from '@/subsystems/law-repository/components/LawStatusBadge.vue'
import LawSelect from '@/subsystems/law-repository/components/LawSelect.vue'
import { toast, confirmDialog, saveFailed } from '@/shared/composables/useFeedback'
import { lawById, actions } from '@/subsystems/law-repository/store/repository'
import { LAW_TYPES, LAW_STATUSES } from '@/subsystems/law-repository/config/lookups'
import { fmtD } from '@/shared/utils/format'
import { useLawReader } from '@/subsystems/law-repository/composables/useLawReader'

const { readLaw } = useLawReader()

const router = useRouter()
const STATE = { '01': 'ใช้บังคับ', '02': 'ยังไม่มีผลใช้บังคับ' }
const PER_PAGE = 10
/** "กฎกระทรวง" or "กฎกระทรวง / ประกาศ" — the OCS groups in a list of regulations. */
const kinds = list => [...new Set(list.map(r => r.kind).filter(Boolean))].join(' / ') || 'กฎหมายลำดับรอง'

/* ---- 1. search ---- */
const q = ref('')
const qErr = ref('')
const searched = ref('') // words of the result on screen
const page = ref(1)
const result = ref(null)
const searching = ref(false)
const searchError = ref('')

async function search (p = 1) {
  const words = (p === 1 ? q.value : searched.value).trim()
  qErr.value = words.length < 2 ? 'กรุณาพิมพ์ชื่อกฎหมายอย่างน้อย 2 ตัวอักษร' : ''
  if (qErr.value) { document.getElementById('oc-q')?.focus(); return }
  searching.value = true; searchError.value = ''
  try {
    result.value = await actions.searchOcs(words, p)
    searched.value = words; page.value = p
  } catch (e) {
    searchError.value = e.message
  } finally { searching.value = false }
}

/* ---- 2. preview ---- */
const doc = ref(null)
const loadingId = ref('')
const previewError = ref('')
const form = reactive({ mode: 'new', type: '', status: '', description: '', lawId: '', changeNote: '', withHistory: false })
const err = ref({})

async function open (item) {
  loadingId.value = item.timelineId; previewError.value = ''
  try {
    const d = await actions.previewOcs(item.timelineId)
    doc.value = d
    Object.assign(form, {
      mode: d.existingLawId ? 'version' : 'new', type: d.suggestedType || '', status: d.suggestedStatus || '',
      description: '', lawId: d.existingLawId || '', changeNote: '', withHistory: false
    })
    err.value = {}
    await nextTick(); document.getElementById('oc-preview')?.focus()
  } catch (e) {
    previewError.value = e.message
  } finally { loadingId.value = '' }
}
const existing = computed(() => (doc.value?.existingLawId ? lawById(doc.value.existingLawId) : null))
/* Versions OCS keeps before the previewed one (amendment history), oldest first. */
const earlier = computed(() => {
  const h = doc.value?.history || []
  const i = h.findIndex(x => x.current)
  return i > 0 ? h.slice(0, i) : []
})
const target = computed(() => (form.mode === 'version' ? lawById(form.lawId) : null))

/* ---- 3. import ---- */
const importing = ref(false)
function validate () {
  const e = {}
  if (form.mode === 'new') {
    if (!form.type) e.type = 'กรุณาเลือกประเภทกฎหมาย'
    if (!form.status) e.status = 'กรุณาเลือกสถานะทางกฎหมาย'
  } else if (!target.value) e.lawId = 'กรุณาเลือกกฎหมายที่จะเพิ่มเวอร์ชันใหม่'
  return e
}
async function submit () {
  err.value = validate()
  if (Object.keys(err.value).length) { await nextTick(); document.querySelector('#oc-form .has-err select')?.focus(); return }
  const d = doc.value
  const asNew = form.mode === 'new'
  const ok = await confirmDialog({
    title: asNew ? 'ยืนยันการนำเข้ากฎหมาย' : 'ยืนยันการนำเข้าเป็นเวอร์ชันใหม่', icon: 'file-plus', okLabel: 'นำเข้า',
    intro: 'ระบบจะดึงเนื้อหาจากเว็บไซต์กฤษฎีกาอีกครั้งแล้วบันทึก ข้อมูลที่นำเข้าจะรอผู้ตรวจสอบยืนยันความถูกต้อง',
    rows: asNew
      ? [['กฎหมาย', d.name], ['ประเภท / สถานะ', `${form.type} · ${form.status}`], ['เนื้อหา', `${d.sectionCount} ส่วน · ${d.content.length.toLocaleString('th-TH')} ตัวอักษร`],
         ...(form.withHistory && earlier.value.length ? [['ประวัติการแก้ไข', `นำเข้าฉบับก่อนหน้า ${earlier.value.length} ฉบับเป็นเวอร์ชันแรก ๆ`]] : [])]
      : [['เพิ่มเวอร์ชันใหม่ให้', target.value.name], ['เนื้อหาจาก', `${d.name} (${d.versionCode || d.lawCode})`]]
  })
  if (!ok) return
  importing.value = true
  try {
    const r = await actions.importOcs({
      timelineId: d.timelineId, type: form.type, status: form.status, description: form.description.trim(),
      lawId: asNew ? '' : form.lawId, changeNote: asNew ? '' : form.changeNote.trim(),
      withHistory: asNew && form.withHistory && earlier.value.length > 0
    })
    toast('ok', asNew ? 'นำเข้ากฎหมายแล้ว' : `เพิ่มฉบับที่ ${r.no} แล้ว`, 'ขั้นต่อไป: ตรวจทานเนื้อหา เชื่อมโยงพืชและหัวข้อ แล้วส่งให้ผู้ตรวจสอบ')
    router.push({ name: 'law', params: { id: r.id } })
  } catch (e) {
    saveFailed(e)
  } finally { importing.value = false }
}
</script>

<template>
  <PageHeader title="นำเข้ากฎหมายจากกฤษฎีกา" sub="ค้นหาพระราชบัญญัติ พระราชกำหนด และกฎกระทรวงที่ออกตามกฎหมายนั้น จากฐานข้อมูลกฎหมายของสำนักงานคณะกรรมการกฤษฎีกา ตรวจดูเนื้อหา แล้วนำเข้าคลัง"
              :crumbs="[{ label: 'หน้าหลัก', to: { name: 'home' } }, { label: 'จัดการข้อมูลกฎหมาย', to: { name: 'laws' } }, { label: 'นำเข้ากฎหมายจากกฤษฎีกา' }]" />

  <InfoBanner icon="info" title="ข้อมูลจริงจาก searchlaw.ocs.go.th · ต้องตรวจทานก่อนใช้งาน"
              message="ระบบดึงข้อมูลเฉพาะตอนที่กดค้นหาหรือนำเข้า กฎหมายที่นำเข้าจะรอผู้ตรวจสอบยืนยัน ส่วนการเชื่อมโยงพืช หัวข้อ และสรุปภาษาง่าย ต้องเพิ่มเอง กฎกระทรวงอยู่ใต้ชื่อพระราชบัญญัติที่ให้อำนาจออก (กด “ดูเนื้อหา” เพื่อนำเข้า) ส่วนประกาศกรมและมาตรฐาน มกษ. ไม่มีที่กฤษฎีกา ต้องเพิ่มที่หน้า “จัดการข้อมูลกฎหมาย”" />

  <form class="toolbar" novalidate @submit.prevent="search(1)">
    <FormField id="oc-q" label="ชื่อกฎหมาย" :error="qErr" style="flex:2 1 320px">
      <div class="inwrap"><AppIcon name="search" /><input id="oc-q" v-model="q" class="input" maxlength="100" placeholder="เช่น พันธุ์พืช, คุ้มครองพันธุ์พืช" :aria-invalid="!!qErr"></div>
    </FormField>
    <div style="align-self:flex-end"><BaseButton type="submit" :icon="searching ? 'loader' : 'search'" :icon-spin="searching" :disabled="searching">ค้นหาที่กฤษฎีกา</BaseButton></div>
  </form>

  <StateBlock v-if="searchError" kind="error" title="ค้นหาไม่สำเร็จ" :message="searchError"><BaseButton variant="outline" icon="refresh" @click="search(page)">ลองอีกครั้ง</BaseButton></StateBlock>
  <StateBlock v-else-if="searching && !result" kind="loading" title="กำลังค้นหาที่เว็บไซต์กฤษฎีกา…" />
  <template v-else-if="result">
    <p class="cap t2" role="status">พบ {{ result.total.toLocaleString('th-TH') }} รายการสำหรับ “{{ searched }}”</p>
    <div v-if="result.items.length" class="tbl-wrap cards">
      <table class="tbl cards">
        <thead><tr><th>ชื่อกฎหมาย</th><th>วันที่ประกาศ</th><th>สถานะ</th><th>ในคลังของเรา</th><th>การดำเนินการ</th></tr></thead>
        <tbody>
          <template v-for="it in result.items" :key="it.timelineId">
          <tr :class="{ sel: doc?.timelineId === it.timelineId }">
            <td class="name" data-label="ชื่อกฎหมาย">{{ it.name }}<div class="cap t2" style="font-weight:400">รหัส {{ it.lawCode }}</div></td>
            <td data-label="วันที่ประกาศ" class="num">{{ fmtD(it.publishedOn) }}</td>
            <td data-label="สถานะ"><LawStatusBadge v-if="STATE[it.state]" :status="STATE[it.state]" /><span v-else class="t2">–</span></td>
            <td data-label="ในคลังของเรา">
              <RouterLink v-if="it.existingLawId" :to="readLaw(it.existingLawId)">มีแล้ว ({{ it.existingLawId }})</RouterLink>
              <span v-else class="t2">ยังไม่มี</span>
            </td>
            <td>
              <div class="row" style="gap:4px;flex-wrap:nowrap">
                <BaseButton variant="ghost" :icon="loadingId === it.timelineId ? 'loader' : 'eye'" :icon-spin="loadingId === it.timelineId" :disabled="!!loadingId" @click="open(it)">ดูเนื้อหา</BaseButton>
                <BaseButton variant="ghost" icon="external-link" :href="it.sourceUrl">ต้นฉบับ</BaseButton>
              </div>
            </td>
          </tr>
          <!-- laws issued under it (กฎกระทรวง …), listed by OCS with the found law; imported the same way -->
          <tr v-if="it.regulations?.length" class="oc-subrow">
            <td colspan="5">
              <details :open="it.regulations.some(r => r.timelineId === doc?.timelineId)">
                <summary>{{ kinds(it.regulations) }}ที่ออกตาม{{ it.name }} ({{ it.regulations.length }} ฉบับ)</summary>
                <ul class="oc-subs">
                  <li v-for="r in it.regulations" :key="r.timelineId" :class="{ sel: doc?.timelineId === r.timelineId }">
                    <div class="oc-subname">{{ r.name }}<div class="cap t2">{{ r.kind }} · ประกาศ {{ fmtD(r.publishedOn) }}<template v-if="STATE[r.state]"> · {{ STATE[r.state] }}</template> ·
                      <RouterLink v-if="r.existingLawId" :to="readLaw(r.existingLawId)">มีในคลังแล้ว ({{ r.existingLawId }})</RouterLink><span v-else>ยังไม่มีในคลัง</span></div>
                    </div>
                    <div class="row" style="gap:4px;flex-wrap:nowrap">
                      <BaseButton variant="ghost" :icon="loadingId === r.timelineId ? 'loader' : 'eye'" :icon-spin="loadingId === r.timelineId" :disabled="!!loadingId" @click="open(r)">ดูเนื้อหา</BaseButton>
                      <BaseButton variant="ghost" icon="external-link" :href="r.sourceUrl">ต้นฉบับ</BaseButton>
                    </div>
                  </li>
                </ul>
              </details>
            </td>
          </tr>
          </template>
        </tbody>
      </table>
    </div>
    <StateBlock v-else title="ไม่พบกฎหมายที่ตรงกับคำค้น" message="ลองใช้คำที่สั้นลง เช่น “พันธุ์พืช” แทนชื่อเต็ม" />
    <PaginationBar v-if="result.total > PER_PAGE" :total="result.total" :page="page" :per-page="PER_PAGE" @update:page="search" />
  </template>

  <StateBlock v-if="previewError" kind="error" title="เปิดเนื้อหาไม่สำเร็จ" :message="previewError" />

  <section v-if="doc" id="oc-preview" class="card" tabindex="-1" style="gap:16px" aria-labelledby="oc-h">
    <div class="row" style="justify-content:space-between;gap:8px;flex-wrap:wrap">
      <h2 id="oc-h" style="margin:0">{{ doc.name }}</h2>
      <BaseButton variant="outline" icon="external-link" :href="doc.sourceUrl">เปิดต้นฉบับที่กฤษฎีกา</BaseButton>
    </div>
    <dl class="grid2" style="margin:0">
      <div><dt class="cap t2">รหัสกฎหมาย / ฉบับ</dt><dd>{{ doc.lawCode }}<span v-if="doc.versionCode"> · {{ doc.versionCode }}</span></dd></div>
      <div v-if="doc.nameEn"><dt class="cap t2">ชื่อภาษาอังกฤษ</dt><dd>{{ doc.nameEn }}</dd></div>
      <div><dt class="cap t2">วันที่ประกาศ</dt><dd>{{ fmtD(doc.publishedOn) }}</dd></div>
      <div><dt class="cap t2">ข้อความฉบับนี้มีผลตั้งแต่</dt><dd>{{ fmtD(doc.effectiveOn) }}</dd></div>
      <div><dt class="cap t2">สถานะที่กฤษฎีกา</dt><dd>{{ STATE[doc.state] || 'ไม่ระบุ' }}</dd></div>
      <div><dt class="cap t2">เนื้อหา</dt><dd>{{ doc.sectionCount }} ส่วน · {{ doc.content.length.toLocaleString('th-TH') }} ตัวอักษร</dd></div>
    </dl>
    <div v-if="doc.history?.length > 1 || doc.gazette?.length" class="grid2">
      <div v-if="doc.history?.length > 1">
        <p class="cap t2" style="margin:0 0 6px">ประวัติการแก้ไขที่กฤษฎีกา ({{ doc.history.length }} ฉบับ)</p>
        <ol class="oc-list">
          <li v-for="h in doc.history" :key="h.timelineId">
            <a :href="h.sourceUrl" target="_blank" rel="noopener">{{ h.versionCode || 'ไม่มีรหัส' }}</a>
            · เริ่มใช้ {{ h.date ? fmtD(h.date) : 'ไม่ระบุ' }}<strong v-if="h.current"> · ฉบับที่กำลังดู</strong>
          </li>
        </ol>
      </div>
      <div v-if="doc.gazette?.length">
        <p class="cap t2" style="margin:0 0 6px">การประกาศในราชกิจจานุเบกษา (จากเชิงอรรถ)</p>
        <ul class="oc-list"><li v-for="g in doc.gazette" :key="g">{{ g }}</li></ul>
      </div>
    </div>
    <InfoBanner v-if="!doc.content" tone="warn" icon="alert-circle" title="เอกสารนี้ไม่มีเนื้อหาให้นำเข้า" message="อาจมีเฉพาะไฟล์ PDF กรุณาเพิ่มด้วยตนเองที่หน้า “จัดการข้อมูลกฎหมาย”" />
    <template v-else>
      <div>
        <p class="cap t2" style="margin:0 0 6px">เนื้อหาที่จะนำเข้า (ตรวจดูให้ครบก่อนนำเข้า)</p>
        <pre class="oc-text" tabindex="0" aria-label="เนื้อหาที่จะนำเข้า">{{ doc.content }}</pre>
      </div>

      <InfoBanner v-if="existing" tone="warn" icon="alert-circle" :title="`มีกฎหมายนี้ในคลังแล้ว: ${existing.name} (${existing.id})`"
                  message="ถ้าเนื้อหาที่กฤษฎีกาเปลี่ยนไป ให้นำเข้าเป็นเวอร์ชันใหม่ของกฎหมายนั้น" />

      <form id="oc-form" class="stack" novalidate style="gap:16px" @submit.prevent="submit">
        <fieldset class="fsec">
          <legend>นำเข้าเป็น</legend>
          <label class="row" style="gap:8px"><input v-model="form.mode" type="radio" value="new" :disabled="!!existing"> กฎหมายใหม่ในคลัง</label>
          <label class="row" style="gap:8px"><input v-model="form.mode" type="radio" value="version"> เวอร์ชันใหม่ของกฎหมายที่มีอยู่</label>
        </fieldset>
        <fieldset v-if="form.mode === 'new'" class="fsec">
          <legend>ข้อมูลหลัก</legend>
          <p class="fsec-d">ชื่อ แหล่งที่มา วันที่ และเนื้อหา มาจากกฤษฎีกา · เลือกประเภทและสถานะให้ตรงกับคลังของเรา</p>
          <div class="grid2">
            <FormField id="oc-type" label="ประเภทกฎหมาย" required :error="err.type">
              <select id="oc-type" v-model="form.type" class="select" :aria-invalid="!!err.type"><option value="">เลือกประเภทกฎหมาย</option><option v-for="t in LAW_TYPES" :key="t">{{ t }}</option></select>
            </FormField>
            <FormField id="oc-status" label="สถานะทางกฎหมาย" required :error="err.status">
              <select id="oc-status" v-model="form.status" class="select" :aria-invalid="!!err.status"><option value="">เลือกสถานะ</option><option v-for="s in LAW_STATUSES" :key="s">{{ s }}</option></select>
            </FormField>
          </div>
          <FormField id="oc-desc" label="รายละเอียดโดยย่อ"><textarea id="oc-desc" v-model="form.description" class="textarea" rows="2" placeholder="อธิบายว่ากฎหมายนี้เกี่ยวกับอะไร" /></FormField>
          <label v-if="earlier.length" class="row" style="gap:8px;align-items:flex-start">
            <input v-model="form.withHistory" type="checkbox" style="margin-top:4px">
            <span>นำเข้าประวัติการแก้ไขด้วย ({{ earlier.length }} ฉบับก่อนหน้า) · ฉบับเก่าสุดเป็นเวอร์ชันที่ 1 และฉบับที่กำลังดูเป็นเวอร์ชันล่าสุด</span>
          </label>
        </fieldset>
        <fieldset v-else class="fsec">
          <legend>เวอร์ชันใหม่</legend>
          <FormField id="oc-law" label="กฎหมายที่จะเพิ่มเวอร์ชันใหม่" required :error="err.lawId">
            <LawSelect id="oc-law" v-model="form.lawId" all-label="เลือกกฎหมาย" />
          </FormField>
          <FormField id="oc-note" label="สิ่งที่เปลี่ยนจากฉบับก่อน" help="เว้นว่างได้ ระบบจะบันทึกว่านำเข้าจากกฤษฎีกาฉบับรหัสใดและเมื่อไร">
            <input id="oc-note" v-model="form.changeNote" class="input" maxlength="300">
          </FormField>
        </fieldset>
        <div class="form-foot">
          <BaseButton variant="outline" @click="doc = null">ปิด</BaseButton>
          <BaseButton type="submit" :icon="importing ? 'loader' : 'file-plus'" :icon-spin="importing" :disabled="importing">{{ form.mode === 'new' ? 'นำเข้ากฎหมาย' : 'นำเข้าเป็นเวอร์ชันใหม่' }}</BaseButton>
        </div>
      </form>
    </template>
  </section>
</template>

<style scoped>
.oc-text { white-space: pre-wrap; word-break: break-word; max-height: 420px; overflow: auto; margin: 0; padding: 12px 14px;
  border: 1px solid var(--border); border-radius: 8px; background: var(--bg-2); font: inherit; line-height: 1.7; }
tr.sel td, .oc-subs li.sel { background: var(--bg-2); }
.oc-subrow td { padding-top: 0; }
.oc-subrow summary { cursor: pointer; color: var(--olive-ink); font-weight: 600; padding: 6px 0; }
.oc-subs { list-style: none; margin: 4px 0 0; padding: 0; display: grid; gap: 4px; }
.oc-subs li { display: flex; gap: 8px; align-items: center; justify-content: space-between; padding: 8px 10px; border: 1px solid var(--border); border-radius: 8px; }
.oc-subname { flex: 1; min-width: 0; }
.oc-list{margin:0;padding-left:20px;font-size:14px;display:grid;gap:4px}
</style>
