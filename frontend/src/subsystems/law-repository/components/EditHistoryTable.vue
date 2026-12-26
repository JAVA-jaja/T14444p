<script setup>
/* Edit history (who changed what, when). Click a row to see before / after in a pop-up. */
import { ref } from 'vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import DetailDialog from '@/shared/ui/DetailDialog.vue'
import { lawById } from '@/subsystems/law-repository/store/repository'
import { fmtDT } from '@/shared/utils/format'

defineProps({
  edits: { type: Array, required: true },
  showLaw: { type: Boolean, default: true }
})
const open = ref(null) // the edit shown in the pop-up
const badge = t => (t === 'สร้างเวอร์ชันใหม่' ? 'b-sage' : t === 'เพิ่มกฎหมาย' ? 'b-ok' : 'b-olive')
</script>

<template>
  <div class="tbl-wrap cards">
    <table class="tbl cards">
      <thead>
        <tr><th v-if="showLaw">ชื่อกฎหมาย</th><th>เวอร์ชัน</th><th>ผู้แก้ไข</th><th>วันเวลา</th><th>ประเภทการเปลี่ยนแปลง</th><th>รายละเอียด</th><th><span class="sr">การดำเนินการ</span></th></tr>
      </thead>
      <tbody>
        <tr v-for="e in edits" :key="e.id" class="clickable" @click="open = e">
          <td v-if="showLaw" class="name" data-label="ชื่อกฎหมาย">{{ lawById(e.lawId)?.name }}</td>
          <td data-label="เวอร์ชัน"><span class="tag">{{ e.versionNo ? `ฉบับที่ ${e.versionNo}` : 'ข้อมูลหลัก' }}</span></td>
          <td data-label="ผู้แก้ไข">{{ e.editedBy }}</td>
          <td data-label="วันเวลา" class="num">{{ fmtDT(e.editedAt) }}</td>
          <td data-label="ประเภทการเปลี่ยนแปลง"><span :class="['badge', badge(e.type)]">{{ e.type }}</span></td>
          <td data-label="รายละเอียด">{{ e.detail }}</td>
          <td><BaseButton variant="outline" icon="eye" @click.stop="open = e">ดูรายละเอียด</BaseButton></td>
        </tr>
      </tbody>
    </table>
  </div>

  <DetailDialog v-if="open" title="รายละเอียดการแก้ไข" :sub="lawById(open.lawId)?.name" @close="open = null">
    <template #tags>
      <span :class="['badge', badge(open.type)]">{{ open.type }}</span>
      <span class="tag">{{ open.versionNo ? `ฉบับที่ ${open.versionNo}` : 'ข้อมูลหลัก' }}</span>
    </template>
    <dl class="kv">
      <div><dt>ผู้แก้ไข</dt><dd>{{ open.editedBy }}</dd></div>
      <div><dt>วันเวลา</dt><dd class="num">{{ fmtDT(open.editedAt) }}</dd></div>
      <div style="grid-column:1/-1"><dt>รายละเอียด</dt><dd>{{ open.detail }}</dd></div>
    </dl>
    <div class="diff">
      <div class="before"><span class="small strong">ก่อนแก้ไข</span>{{ '\n' + open.before }}</div>
      <div class="after"><span class="small strong">หลังแก้ไข</span>{{ '\n' + open.after }}</div>
    </div>
  </DetailDialog>
</template>
