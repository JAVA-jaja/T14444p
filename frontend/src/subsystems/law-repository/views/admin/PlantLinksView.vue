<script setup>
/* 3.8 Admin: link laws to plants by plantId from the external plant registry.
   Only plantId + relation are stored here; plant data is never created or edited. */
import { computed, ref, watch } from 'vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import LawSelect from '@/subsystems/law-repository/components/LawSelect.vue'
import { useLawQuery } from '@/subsystems/law-repository/composables/useLawQuery'
import { toast, confirmDialog, saveFailed } from '@/shared/composables/useFeedback'
import { plantRegistryApi } from '@/shared/services/plantRegistryApi'
import { actions } from '@/subsystems/law-repository/store/repository'
import { PLANT_RELATIONS } from '@/subsystems/law-repository/config/lookups'

const { lawId, law, setQuery } = useLawQuery()
const input = ref('')
const relation = ref(PLANT_RELATIONS[0])
const check = ref(null) // { found, plantId, name }
const checking = ref(false)
const lookupFailed = ref(false)

const normalized = computed(() => input.value.trim().toUpperCase())
const alreadyLinked = computed(() => check.value?.found && law.value.plants.some(p => p.plantId === check.value.plantId))
const canSave = computed(() => check.value?.found && check.value.plantId === normalized.value && !alreadyLinked.value)
watch(lawId, () => { input.value = ''; check.value = null; relation.value = PLANT_RELATIONS[0] })

async function lookup () {
  lookupFailed.value = false
  if (!normalized.value) { check.value = { found: false, plantId: '(ว่าง)' }; return }
  checking.value = true; check.value = null
  try { check.value = await plantRegistryApi.lookup(normalized.value) } catch { lookupFailed.value = true } finally { checking.value = false }
}
async function save () {
  if (!canSave.value) { toast('err', 'ยังไม่ได้ยืนยัน plantId', 'กด “ตรวจสอบ” เพื่อยืนยันว่า plantId มีอยู่ในทะเบียนพืชก่อนบันทึก'); return }
  const { plantId, name } = check.value
  try {
    await actions.linkPlant(law.value.id, plantId, relation.value)
    toast('ok', 'บันทึกการเชื่อมโยงแล้ว', `${law.value.name} ↔ ${name} (${plantId})`)
    input.value = ''; check.value = null; relation.value = PLANT_RELATIONS[0]
  } catch (e) { saveFailed(e) }
}
async function unlink (p) {
  const ok = await confirmDialog({ title: 'ยกเลิกการเชื่อมโยงพืช', danger: true, okLabel: 'ยกเลิกการเชื่อมโยง', intro: 'ลบเฉพาะความเชื่อมโยงในระบบนี้ ข้อมูลในทะเบียนพืชไม่ได้รับผลกระทบ',
    rows: [['กฎหมาย', law.value.name], ['plantId', p.plantId], ['ชื่อพืช', p.plantName || '–']] })
  if (!ok) return
  try { await actions.unlinkPlant(law.value.id, p.plantId); toast('ok', 'ยกเลิกการเชื่อมโยงแล้ว', `${p.plantId} · ${p.plantName || ''}`) } catch (e) { saveFailed(e) }
}
</script>

<template>
  <PageHeader title="เชื่อมโยงกฎหมายกับข้อมูลพืช" sub="อ้างอิงพืชด้วย plantId จากทะเบียนพืชภายนอกเท่านั้น"
              :crumbs="[{ label: 'หน้าหลัก', to: { name: 'home' } }, { label: 'จัดการข้อมูลกฎหมาย', to: { name: 'laws' } }, { label: 'เชื่อมโยงกฎหมายกับข้อมูลพืช' }]" />
  <InfoBanner title="ระบบนี้ไม่สร้างหรือแก้ไขข้อมูลพืช" message="เก็บเฉพาะ plantId และความสัมพันธ์ ชื่อพืชอ่านจากทะเบียนพืช ขณะนี้ใช้ทะเบียนจำลอง ยังไม่ได้เชื่อม API ของระบบทะเบียนพันธุ์พืช" />
  <div class="card tight">
    <FormField id="pl-law" label="เลือกกฎหมาย" required><LawSelect id="pl-law" :model-value="lawId" @update:model-value="id => setQuery({ law: id })" /></FormField>
  </div>

  <div class="split">
    <section class="card" aria-labelledby="h-pll">
      <h2 id="h-pll">ข้อมูลพืชที่เชื่อมโยงแล้ว ({{ law.plants.length }})</h2>
      <div v-if="law.plants.length" class="tbl-wrap cards">
        <table class="tbl cards">
          <thead><tr><th>plantId</th><th>ชื่อพืช (จากทะเบียนพืช)</th><th>ความสัมพันธ์</th><th><span class="sr">การดำเนินการ</span></th></tr></thead>
          <tbody>
            <tr v-for="p in law.plants" :key="p.plantId">
              <td data-label="plantId" class="strong num">{{ p.plantId }}</td>
              <td data-label="ชื่อพืช (จากทะเบียนพืช)">{{ p.plantName || '(ไม่พบในทะเบียนพืช)' }}</td>
              <td data-label="ความสัมพันธ์"><span class="tag plant">{{ p.relation }}</span></td>
              <td><BaseButton variant="ghost" icon="trash" @click="unlink(p)">ยกเลิกการเชื่อมโยง</BaseButton></td>
            </tr>
          </tbody>
        </table>
      </div>
      <StateBlock v-else title="ยังไม่มีข้อมูลพืชที่เชื่อมโยง" message="เพิ่มการเชื่อมโยงด้วย plantId จากแบบฟอร์มด้านขวา" />
    </section>

    <form class="card" novalidate aria-labelledby="h-pla" @submit.prevent="save">
      <h3 id="h-pla">เพิ่มการเชื่อมโยง</h3>
      <FormField id="pl-id" label="plantId" required help="ตัวอย่าง: PLT-000450, PLT-000615, PLT-000720">
        <div class="row" style="gap:8px;flex-wrap:nowrap">
          <input id="pl-id" v-model="input" class="input" placeholder="เช่น PLT-000450" autocomplete="off" style="flex:1">
          <BaseButton variant="outline" :icon="checking ? 'loader' : 'search'" :icon-spin="checking" :disabled="checking" @click="lookup">ตรวจสอบ</BaseButton>
        </div>
      </FormField>
      <div aria-live="polite">
        <p v-if="checking" class="cap t2 row" style="gap:6px"><AppIcon name="loader" :size="16" spin />กำลังตรวจสอบกับทะเบียนพืช…</p>
        <InfoBanner v-else-if="lookupFailed" tone="err" icon="alert-circle" title="เชื่อมต่อทะเบียนพืชไม่สำเร็จ" message="กรุณาลองตรวจสอบอีกครั้ง" />
        <template v-else-if="check">
          <InfoBanner v-if="check.found && alreadyLinked" tone="warn" icon="alert-circle" title="plantId นี้เชื่อมโยงกับกฎหมายนี้อยู่แล้ว" :message="`${check.plantId} · ${check.name}`" />
          <InfoBanner v-else-if="check.found" tone="ok" icon="check-circle" :title="`พบในทะเบียนพืช: ${check.name}`" :message="`plantId ${check.plantId} พร้อมเชื่อมโยง`" />
          <InfoBanner v-else tone="err" icon="alert-circle" title="ไม่พบ plantId นี้ในทะเบียนพืช" :message="`ตรวจสอบรหัส “${check.plantId}” อีกครั้ง ระบบบันทึกได้เฉพาะ plantId ที่มีอยู่จริงในทะเบียนพืช`" />
        </template>
      </div>
      <FormField id="pl-rel" label="ความสัมพันธ์ระหว่างกฎหมายกับพืช" required>
        <select id="pl-rel" v-model="relation" class="select"><option v-for="r in PLANT_RELATIONS" :key="r">{{ r }}</option></select>
      </FormField>
      <BaseButton type="submit" icon="link" :disabled="!canSave">บันทึกการเชื่อมโยง</BaseButton>
      <span v-if="!canSave" class="help">กด “ตรวจสอบ” ให้พบ plantId ก่อน จึงจะบันทึกได้</span>
    </form>
  </div>
</template>
