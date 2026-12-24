<script setup>
/* Everything stored in one version of a requirement (Admin view): data, applicability, documents, references.
   editFor = requirement id → shows a link to the page that edits each part (they edit the draft only). */
import { onMounted, watch } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PermitBadge from './PermitBadge.vue'
import StateBadge from './StateBadge.vue'
import { JURISDICTION, activityLabel } from '@/subsystems/plant-activity/config/lookups'
import { loadRegistry, loadVarietiesOf, plantName, varietyName, countryName } from '@/subsystems/plant-activity/composables/useRegistry'
import { fmtD, fmtDT } from '@/shared/utils/format'
import { hostOf } from '@/subsystems/plant-activity/lib/citations'

const props = defineProps({
  version: { type: Object, required: true },
  references: { type: Array, default: () => [] },
  editFor: { type: String, default: '' }
})
onMounted(loadRegistry)
watch(() => props.version.applicability, loadVarietiesOf, { immediate: true })
const refOf = id => props.references.find(r => r.id === id)
const edit = name => ({ name, query: { id: props.editFor } })
</script>

<template>
  <div class="stack" style="gap:16px">
    <section class="card" aria-label="ข้อมูลข้อกำหนด">
      <div class="row"><h3>ข้อมูลข้อกำหนด</h3><span class="spacer" />
        <BaseButton v-if="editFor" variant="ghost" size="sm" icon="pencil" :to="{ name: 'plant.requirement-form', params: { id: editFor } }">แก้ไข</BaseButton></div>
      <h4 style="font-size:18px">{{ version.title }}</h4>
      <dl class="kv">
        <div><dt>สถานะเวอร์ชัน</dt><dd><StateBadge :value="version.state" /></dd></div>
        <div><dt>ผลด้านการขออนุญาต</dt><dd><PermitBadge :value="version.permit" /></dd></div>
        <div><dt>เขตอำนาจ</dt><dd><span class="tag">{{ JURISDICTION[version.jurisdiction] }}</span></dd></div>
        <div><dt>วันที่มีผลบังคับใช้</dt><dd>{{ version.effectiveFrom ? fmtD(version.effectiveFrom) : 'ยังไม่ได้กำหนด' }}</dd></div>
        <div v-if="version.endsOn"><dt>ใช้ถึงวันที่</dt><dd>{{ fmtD(version.endsOn) }} · {{ version.endNote }}<div class="cap t2">กำหนดเมื่อ {{ fmtDT(version.endedAt) }} · {{ version.endedBy }}</div></dd></div>
        <div><dt>แสดงสถานะพันธุ์จากทะเบียน</dt><dd>{{ version.checksVarietyStatus ? 'แสดง' : 'ไม่แสดง' }}</dd></div>
        <div><dt>หมายเหตุการเปลี่ยนแปลง</dt><dd><template v-if="version.note">{{ version.note }}</template><span v-else class="nil">ไม่มี</span></dd></div>
        <div><dt>สร้างเมื่อ</dt><dd>{{ fmtDT(version.createdAt) }} · {{ version.createdBy }}</dd></div>
        <div><dt>เผยแพร่เมื่อ</dt><dd>{{ version.publishedAt ? `${fmtDT(version.publishedAt)} · ${version.publishedBy}` : 'ยังไม่เผยแพร่' }}</dd></div>
      </dl>
      <div><span class="ftag">รายละเอียดเงื่อนไข</span><p style="white-space:pre-wrap;margin:6px 0 0;padding-left:12px">{{ version.conditions }}</p></div>
      <div><span class="ftag">สรุปง่าย ๆ สำหรับเกษตรกร</span><p style="white-space:pre-wrap;margin:6px 0 0;padding-left:12px">{{ version.plainSummary || '–' }}</p></div>
    </section>

    <section class="card" aria-label="ชนิดพืชและกิจกรรม">
      <div class="row"><h3>ใช้กับชนิดพืชและกิจกรรม</h3><span class="spacer" />
        <BaseButton v-if="editFor" variant="ghost" size="sm" icon="link" :to="edit('plant.relations')">แก้ไข</BaseButton></div>
      <p v-if="!version.applicability.length" class="t2"><AppIcon name="alert-circle" :size="16" /> ยังไม่ได้กำหนด — ข้อกำหนดนี้จะไม่ถูกจับคู่กับการตรวจสอบใด</p>
      <div v-else class="tbl-wrap cards">
        <table class="tbl cards">
          <thead><tr><th>ชนิดพืช</th><th>พันธุ์</th><th>กิจกรรม</th><th v-if="version.jurisdiction === 'DEST'">ประเทศปลายทาง</th></tr></thead>
          <tbody>
            <tr v-for="a in version.applicability" :key="a.plantId">
              <td class="name" data-label="ชนิดพืช">{{ plantName(a.plantId) }}<div class="cap t2" style="font-weight:400">{{ a.plantId }}</div></td>
              <td data-label="พันธุ์"><div class="tags"><template v-if="a.varietyIds"><span v-for="v in a.varietyIds" :key="v" class="tag plant">{{ varietyName(a.plantId, v) }}</span></template><span v-else class="tag plant">ทุกพันธุ์</span></div></td>
              <td data-label="กิจกรรม"><div class="tags"><span v-for="x in a.activities" :key="x" class="tag">{{ activityLabel(x) }}</span></div></td>
              <td v-if="version.jurisdiction === 'DEST'" data-label="ประเทศปลายทาง"><div class="tags"><span v-for="c in a.countries || []" :key="c" class="tag">{{ countryName(c) }}</span></div></td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <div class="grid2">
      <section class="card" aria-label="เอกสารที่ต้องเตรียม">
        <div class="row"><h3>เอกสารที่ต้องเตรียม</h3><span class="spacer" />
          <BaseButton v-if="editFor" variant="ghost" size="sm" icon="file-text" :to="edit('plant.documents')">แก้ไข</BaseButton></div>
        <p v-if="!version.documents.length" class="t2">ยังไม่มีรายการเอกสาร</p>
        <ol v-else class="doclist"><li v-for="d in version.documents" :key="d.name">{{ d.name }}<span v-if="d.mandatory === false" class="badge b-neu" style="margin-left:6px">ไม่บังคับ</span><span v-if="d.issuingAgency" class="cap t2"> · ออกโดย {{ d.issuingAgency }}</span><span v-if="d.note" class="cap t2"> — {{ d.note }}</span><a v-if="d.formUrl" :href="d.formUrl" target="_blank" rel="noopener" class="cap" style="margin-left:6px">แบบฟอร์ม ({{ hostOf(d.formUrl) }})</a></li></ol>
      </section>
      <section class="card" aria-label="แหล่งอ้างอิงกฎหมาย">
        <div class="row"><h3>แหล่งอ้างอิงกฎหมาย</h3><span class="spacer" />
          <BaseButton v-if="editFor" variant="ghost" size="sm" icon="scale" :to="{ name: 'plant.references', query: { id: editFor, tab: 'bind' } }">แก้ไข</BaseButton></div>
        <p v-if="!version.referenceIds.length" class="t2">ยังไม่มีแหล่งอ้างอิง</p>
        <ul v-else class="doclist">
          <li v-for="id in version.referenceIds" :key="id">
            {{ refOf(id)?.title || id }}<span v-if="refOf(id)?.section" class="cap t2"> · {{ refOf(id).section }}</span>
            <span class="cap t2"> · {{ refOf(id)?.kind === 'law' ? 'ระบบคลังกฎหมาย' : 'ลิงก์ภายนอก' }}</span>
          </li>
        </ul>
      </section>
    </div>
  </div>
</template>
