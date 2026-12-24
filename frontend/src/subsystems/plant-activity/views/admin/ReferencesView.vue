<script setup>
/* U11: legal references. Tab "list": add / edit references — a law from ระบบคลังกฎหมายและมาตรฐาน (read only,
   by lawId) or an external source (title + link). Tab "bind": which references a requirement's draft cites.
   Saved farmer results keep a copy of each reference, so editing a reference never changes history. */
import { computed, nextTick, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import DemoDataNotice from '@/subsystems/plant-activity/components/PlantDataNotice.vue'
import RequirementPicker from '@/subsystems/plant-activity/components/RequirementPicker.vue'
import DraftGate from '@/subsystems/plant-activity/components/DraftGate.vue'
import { toast, saveFailed } from '@/shared/composables/useFeedback'
import { plantAdminApi } from '@/subsystems/plant-activity/services/plantCheckApi'
import { lawCatalogAvailable, listLaws } from '@/subsystems/plant-activity/services/lawCatalog'
import { useDetailQuery } from '@/shared/composables/useDetailQuery'
import { useAdminRequirement } from '@/subsystems/plant-activity/composables/useAdminRequirement'

const { link: readLaw } = useDetailQuery('read')
const route = useRoute()
const router = useRouter()
const tab = computed({
  get: () => (route.query.tab === 'bind' ? 'bind' : 'list'),
  set: t => router.replace({ query: { ...route.query, tab: t } })
})

/* ---------- list ---------- */
const refs = ref(null)
const laws = ref([])
const listError = ref('')
async function loadRefs () {
  listError.value = ''
  try { refs.value = await plantAdminApi.listReferences() } catch (e) { listError.value = e.message; refs.value = [] }
}
onMounted(async () => { await loadRefs(); laws.value = await listLaws().catch(() => []) })
const lawName = id => laws.value.find(l => l.id === id)?.name || `รหัสกฎหมาย ${id}`

const editing = ref(null) // null = closed · 'new' · reference id
const form = reactive({ kind: 'law', lawId: '', title: '', url: '', section: '' })
const ferr = ref({})
const saving = ref(false)
async function openForm (r = null) {
  editing.value = r ? r.id : 'new'
  Object.assign(form, { kind: r?.kind || (lawCatalogAvailable ? 'law' : 'external'), lawId: r?.lawId || '', title: r?.title || '', url: r?.url || '', section: r?.section || '' })
  ferr.value = {}
  await nextTick(); document.getElementById('ref-title')?.focus()
}
watch(() => form.lawId, id => { if (form.kind === 'law' && id && !form.title.trim()) form.title = lawName(id) })
async function saveRef () {
  const e = {}
  if (!form.title.trim()) e.title = 'กรุณาระบุชื่อแหล่งอ้างอิง'
  if (form.kind === 'law' && !form.lawId) e.lawId = 'กรุณาเลือกกฎหมายจากระบบคลังกฎหมาย'
  if (form.kind === 'external' && !/^https?:\/\/\S+\.\S+/.test(form.url.trim())) e.url = 'กรุณาระบุลิงก์ที่ขึ้นต้นด้วย http:// หรือ https://'
  ferr.value = e
  if (Object.keys(e).length) return
  const data = form.kind === 'law' ? { kind: 'law', lawId: form.lawId, title: form.title.trim() } : { kind: 'external', title: form.title.trim(), url: form.url.trim() }
  data.section = form.section.trim()
  saving.value = true
  try {
    if (editing.value === 'new') await plantAdminApi.createReference(data)
    else await plantAdminApi.updateReference(editing.value, data)
    toast('ok', editing.value === 'new' ? 'เพิ่มแหล่งอ้างอิงแล้ว' : 'บันทึกแหล่งอ้างอิงแล้ว', data.title)
    editing.value = null
    await loadRefs()
  } catch (er) { saveFailed(er) } finally { saving.value = false }
}

/* ---------- bind ---------- */
const { id, detail, loading, error, draft } = useAdminRequirement()
const chosen = ref([])
watch(draft, d => { chosen.value = [...(d?.referenceIds || [])] }, { immediate: true })
const binding = ref(false)
async function saveBind () {
  binding.value = true
  try {
    detail.value = await plantAdminApi.updateRequirementReferences(id.value, chosen.value)
    toast('ok', `บันทึกแหล่งอ้างอิงในร่างฉบับที่ ${draft.value.no} แล้ว`, `${chosen.value.length} รายการ`)
    await loadRefs()
  } catch (e) { saveFailed(e) } finally { binding.value = false }
}
const refTitle = rid => refs.value?.find(r => r.id === rid)?.title || rid
</script>

<template>
  <PageHeader title="จัดการแหล่งอ้างอิงกฎหมาย" sub="กฎหมายจากระบบคลังกฎหมายและมาตรฐาน หรือแหล่งภายนอก ที่ข้อกำหนดอ้างถึง"
              :crumbs="[{ label: 'หน้าหลัก', to: { name: 'plant.home' } }, { label: 'จัดการแหล่งอ้างอิงกฎหมาย' }]" />
  <DemoDataNotice />

  <div class="tabs" role="tablist" aria-label="ส่วนของแหล่งอ้างอิง">
    <button type="button" class="tab" role="tab" :aria-selected="tab === 'list'" @click="tab = 'list'">รายการแหล่งอ้างอิง</button>
    <button type="button" class="tab" role="tab" :aria-selected="tab === 'bind'" @click="tab = 'bind'">กำหนดแหล่งอ้างอิงของข้อกำหนด</button>
  </div>

  <template v-if="tab === 'list'">
    <div class="row"><span class="spacer" /><BaseButton icon="plus" :disabled="!!editing" @click="openForm()">เพิ่มแหล่งอ้างอิง</BaseButton></div>

    <form v-if="editing" class="card" novalidate style="max-width:880px" @submit.prevent="saveRef">
      <h3>{{ editing === 'new' ? 'เพิ่มแหล่งอ้างอิง' : 'แก้ไขแหล่งอ้างอิง' }}</h3>
      <div class="seg" role="group" aria-label="ประเภทแหล่งอ้างอิง">
        <button type="button" :aria-pressed="form.kind === 'law'" :disabled="!lawCatalogAvailable" @click="form.kind = 'law'">กฎหมายในระบบคลังกฎหมาย</button>
        <button type="button" :aria-pressed="form.kind === 'external'" @click="form.kind = 'external'">แหล่งภายนอก (ชื่อ + ลิงก์)</button>
      </div>
      <p v-if="!lawCatalogAvailable" class="cap t2">ระบบคลังกฎหมายไม่ได้อยู่ในแอปนี้ จึงเพิ่มได้เฉพาะแหล่งภายนอก</p>
      <FormField v-if="form.kind === 'law'" id="ref-law" label="กฎหมาย" required :error="ferr.lawId" help="อ่านจากระบบคลังกฎหมายและมาตรฐาน (ระบบนี้ไม่แก้ไขข้อมูลกฎหมาย)">
        <select id="ref-law" v-model="form.lawId" class="select"><option value="">เลือกกฎหมาย</option><option v-for="l in laws" :key="l.id" :value="l.id">{{ l.name }} ({{ l.type }})</option></select>
      </FormField>
      <FormField id="ref-title" label="ชื่อที่แสดงในผลการตรวจสอบ" required :error="ferr.title"><input id="ref-title" v-model="form.title" class="input"></FormField>
      <FormField v-if="form.kind === 'external'" id="ref-url" label="ลิงก์" required :error="ferr.url"><input id="ref-url" v-model="form.url" class="input" type="url" placeholder="https://"></FormField>
      <FormField id="ref-section" label="มาตราหรือข้อที่เกี่ยวข้อง" help="ไม่บังคับ เช่น มาตรา 14 หรือ ข้อ 3 · มาตราที่ระบุจะแสดงถ้อยคำจากคลังกฎหมายในผลการตรวจสอบ"><input id="ref-section" v-model="form.section" class="input"></FormField>
      <div class="form-foot">
        <BaseButton variant="outline" @click="editing = null">ยกเลิก</BaseButton>
        <BaseButton type="submit" :icon="saving ? 'loader' : 'save'" :icon-spin="saving" :disabled="saving">บันทึก</BaseButton>
      </div>
    </form>

    <StateBlock v-if="listError" kind="error" title="ไม่สามารถโหลดแหล่งอ้างอิงได้" :message="listError"><BaseButton icon="refresh" @click="loadRefs">ลองอีกครั้ง</BaseButton></StateBlock>
    <StateBlock v-else-if="!refs" kind="loading" title="กำลังโหลด…" />
    <StateBlock v-else-if="!refs.length" title="ยังไม่มีแหล่งอ้างอิง" />
    <div v-else class="tbl-wrap cards">
      <table class="tbl cards">
        <thead><tr><th>ชื่อแหล่งอ้างอิง</th><th>ประเภท</th><th>ที่มา</th><th>ใช้ในข้อกำหนด</th><th>การดำเนินการ</th></tr></thead>
        <tbody>
          <tr v-for="r in refs" :key="r.id">
            <td class="name" data-label="ชื่อแหล่งอ้างอิง">{{ r.title }}<div v-if="r.section"><span class="tag">{{ r.section }}</span></div></td>
            <td data-label="ประเภท"><span :class="['badge', r.kind === 'law' ? 'b-sage' : 'b-neu']">{{ r.kind === 'law' ? 'ระบบคลังกฎหมาย' : 'ลิงก์ภายนอก' }}</span></td>
            <td data-label="ที่มา">
              <RouterLink v-if="r.kind === 'law' && lawCatalogAvailable" :to="readLaw(r.lawId)">{{ lawName(r.lawId) }}</RouterLink>
              <template v-else-if="r.kind === 'law'">{{ lawName(r.lawId) }}</template>
              <a v-else :href="r.url" target="_blank" rel="noopener">{{ r.url }} <AppIcon name="external-link" :size="14" /></a>
            </td>
            <td data-label="ใช้ในข้อกำหนด"><div v-if="r.usedBy.length" class="tags"><span v-for="c in r.usedBy" :key="c" class="tag">{{ c }}</span></div><span v-else class="nil">ไม่มี</span></td>
            <td><BaseButton variant="ghost" icon="pencil" :disabled="!!editing" @click="openForm(r)">แก้ไข</BaseButton></td>
          </tr>
        </tbody>
      </table>
    </div>
    <p class="cap t2">ผลการตรวจสอบที่เกษตรกรบันทึกไว้แล้วเก็บสำเนาชื่อและลิงก์ ณ วันที่ตรวจ การแก้ไขที่นี่จึงไม่เปลี่ยนประวัติ</p>
  </template>

  <template v-else>
    <RequirementPicker v-model="id" id="bind-req" />
    <StateBlock v-if="!id" title="เลือกข้อกำหนดที่ต้องการกำหนดแหล่งอ้างอิง" />
    <StateBlock v-else-if="error" kind="error" title="ไม่พบข้อมูลข้อกำหนด" :message="error" />
    <StateBlock v-else-if="loading || !detail || !refs" kind="loading" title="กำลังโหลด…" />
    <DraftGate v-else :detail="detail" @update:detail="d => (detail = d)">
      <template #default>
        <div class="card" style="max-width:880px">
          <InfoBanner v-if="!chosen.length" tone="warn" icon="alert-circle" title="ยังไม่ได้เลือกแหล่งอ้างอิง" message="เกษตรกรจะเห็นข้อความว่าไม่มีข้อมูลแหล่งอ้างอิงที่เกี่ยวข้อง" />
          <fieldset class="fsec" style="border:0;padding:0;margin:0">
            <legend class="cap" style="font-weight:600">แหล่งอ้างอิงที่ข้อกำหนดนี้อ้างถึง</legend>
            <div class="stack" style="gap:4px">
              <label v-for="r in refs" :key="r.id" class="check"><input v-model="chosen" type="checkbox" :value="r.id">{{ r.title }}{{ r.section ? ` · ${r.section}` : '' }}
                <span class="cap t2">· {{ r.kind === 'law' ? 'ระบบคลังกฎหมาย' : 'ลิงก์ภายนอก' }}</span></label>
            </div>
          </fieldset>
          <div class="form-foot" style="justify-content:space-between">
            <BaseButton variant="outline" icon="plus" @click="tab = 'list'">ไม่มีในรายการ? เพิ่มแหล่งอ้างอิง</BaseButton>
            <BaseButton :icon="binding ? 'loader' : 'save'" :icon-spin="binding" :disabled="binding" @click="saveBind">บันทึกแหล่งอ้างอิง</BaseButton>
          </div>
        </div>
      </template>
      <template #readonly="{ latest }">
        <section class="card" style="max-width:880px">
          <h3>แหล่งอ้างอิงในฉบับที่ {{ latest.no }}</h3>
          <p v-if="!latest.referenceIds.length" class="t2">ยังไม่มีแหล่งอ้างอิง</p>
          <ul v-else class="doclist"><li v-for="rid in latest.referenceIds" :key="rid">{{ refTitle(rid) }}</li></ul>
        </section>
      </template>
    </DraftGate>
  </template>
</template>
