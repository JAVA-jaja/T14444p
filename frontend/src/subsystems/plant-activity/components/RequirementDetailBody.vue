<script setup>
/* Everything stored about one requirement: law-change alerts, then any version (draft, in use, older).
   Used on the requirement page and in RequirementDialog. */
import { computed, onMounted, ref, watch } from 'vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import FormField from '@/shared/ui/FormField.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import StateBadge from './StateBadge.vue'
import VersionContent from './VersionContent.vue'
import { plantAdminApi } from '@/subsystems/plant-activity/services/plantCheckApi'
import { lawCatalogAvailable as hasLaws } from '@/subsystems/plant-activity/services/lawCatalog'
import { useDetailQuery } from '@/shared/composables/useDetailQuery'
import { VERSION_STATE } from '@/subsystems/plant-activity/config/lookups'
import { fmtD } from '@/shared/utils/format'
import { toast, saveFailed, confirmDialog } from '@/shared/composables/useFeedback'

const props = defineProps({
  id: { type: String, required: true },
  detail: { type: Object, required: true },
  draft: { type: Object, default: null },
  inUse: { type: Object, default: null }
})
const emit = defineEmits(['changed'])
const { link: readLaw } = useDetailQuery('read')
const references = ref([])
onMounted(async () => { references.value = await plantAdminApi.listReferences().catch(() => []) })

const selectedNo = ref(null)
watch(() => props.detail, d => { selectedNo.value = d ? (props.draft || props.inUse || d.versions[0]).no : null }, { immediate: true })
const selected = computed(() => props.detail?.versions.find(v => v.no === selectedNo.value) || null)
/* A cited law changed after the version in use was published: publish a new version, or confirm it is not affected. */
const alerts = computed(() => props.detail?.lawAlerts || [])
const confirming = ref(false)
async function confirmNotAffected () {
  const ok = await confirmDialog({
    title: 'ยืนยันว่าข้อกำหนดยังถูกต้อง?', icon: 'check-circle', okLabel: 'ยืนยัน ไม่กระทบ',
    intro: `ยืนยันว่าได้อ่านการเปลี่ยนแปลงของกฎหมายแล้ว และฉบับที่ ${props.detail.lawAlertVersionNo} ยังใช้ได้โดยไม่ต้องแก้ ถ้าต้องแก้ ให้สร้างร่างฉบับใหม่แทน`,
    rows: alerts.value.map(a => [a.lawId, a.message])
  })
  if (!ok) return
  confirming.value = true
  try { await plantAdminApi.confirmLawChangesReviewed(props.id); toast('ok', 'บันทึกการตรวจทานแล้ว'); emit('changed') } catch (e) { saveFailed(e) } finally { confirming.value = false }
}
</script>

<template>
  <section v-if="alerts.length" class="card rd-law" role="alert" aria-labelledby="h-rd-law">
    <h2 id="h-rd-law">กฎหมายที่อ้างอิงเปลี่ยนหลังเผยแพร่ฉบับที่ {{ detail.lawAlertVersionNo }}</h2>
    <ul>
      <li v-for="a in alerts" :key="a.lawId">
        <RouterLink v-if="hasLaws && a.kind !== 'missing'" :to="readLaw(a.lawId)">{{ a.lawId }} · {{ a.lawName }}</RouterLink><span v-else>{{ a.lawId }} · {{ a.lawName }}</span>
        — {{ a.message }}<template v-if="a.effectiveOn"> (มีผล {{ fmtD(a.effectiveOn) }})</template>
      </li>
    </ul>
    <p class="cap t2">ถ้าข้อกำหนดต้องเปลี่ยนตาม ให้สร้างร่างฉบับใหม่แล้วเผยแพร่ ถ้าไม่กระทบ ให้ยืนยันเพื่อปิดการแจ้งเตือนนี้</p>
    <div class="row" style="gap:8px;flex-wrap:wrap">
      <BaseButton icon="pencil" :to="{ name: 'plant.requirement-form', params: { id } }">{{ draft ? `แก้ไขร่างฉบับที่ ${draft.no}` : 'สร้างร่างฉบับใหม่' }}</BaseButton>
      <BaseButton variant="outline" icon="check-circle" :disabled="confirming" @click="confirmNotAffected">ตรวจแล้ว ไม่กระทบ</BaseButton>
    </div>
  </section>
  <div class="card tight" style="flex-flow:row wrap;align-items:flex-end;gap:16px 32px">
    <div><span class="ftag">สถานะข้อกำหนด</span><div><StateBadge kind="requirement" :value="detail.state" /></div></div>
    <div><span class="ftag">ฉบับที่ใช้ตรวจสอบวันนี้</span><div><strong>{{ inUse ? `ฉบับที่ ${inUse.no} · มีผล ${fmtD(inUse.effectiveFrom)}` : 'ยังไม่มี' }}</strong></div></div>
    <span class="spacer" />
    <FormField id="rd-ver" label="ดูเวอร์ชัน" style="min-width:260px">
      <select id="rd-ver" v-model="selectedNo" class="select">
        <option v-for="v in detail.versions" :key="v.no" :value="v.no">ฉบับที่ {{ v.no }} · {{ VERSION_STATE[v.state].label }}</option>
      </select>
    </FormField>
  </div>
  <InfoBanner v-if="selected && !['draft', 'reviewed'].includes(selected.state)" tone="neu" icon="lock" :title="`ฉบับที่ ${selected.no} เผยแพร่แล้ว อ่านได้อย่างเดียว`"
              message="การแก้ไขทุกส่วนจะทำในร่างฉบับใหม่ แล้วเผยแพร่เมื่อพร้อม" />
  <VersionContent v-if="selected" :version="selected" :references="references" :edit-for="['draft', 'reviewed'].includes(selected.state) ? id : ''" />
</template>

<style scoped>
.rd-law{border-color:var(--err, #c0392b);margin-bottom:16px}
.rd-law ul{margin:8px 0;padding-left:18px;display:grid;gap:4px}
</style>
