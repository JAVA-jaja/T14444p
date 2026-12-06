<script setup>
/* Edit history (who changed what, when). Click a row to see before / after. */
import { ref } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import { lawById } from '@/subsystems/law-repository/store/repository'
import { fmtDT } from '@/shared/utils/format'

defineProps({
  edits: { type: Array, required: true },
  showLaw: { type: Boolean, default: true }
})
const open = ref(null)
const toggle = id => { open.value = open.value === id ? null : id }
const badge = t => (t === 'สร้างเวอร์ชันใหม่' ? 'b-sage' : t === 'เพิ่มกฎหมาย' ? 'b-ok' : 'b-olive')
</script>

<template>
  <div class="tbl-wrap cards">
    <table class="tbl cards">
      <thead>
        <tr><th v-if="showLaw">ชื่อกฎหมาย</th><th>เวอร์ชัน</th><th>ผู้แก้ไข</th><th>วันเวลา</th><th>ประเภทการเปลี่ยนแปลง</th><th>รายละเอียด</th><th><span class="sr">ขยาย</span></th></tr>
      </thead>
      <tbody>
        <template v-for="e in edits" :key="e.id">
          <tr :class="['clickable', { open: open === e.id }]" tabindex="0" :aria-expanded="open === e.id"
              @click="toggle(e.id)" @keydown.enter.prevent="toggle(e.id)" @keydown.space.prevent="toggle(e.id)">
            <td v-if="showLaw" class="name" data-label="ชื่อกฎหมาย">{{ lawById(e.lawId)?.name }}</td>
            <td data-label="เวอร์ชัน">{{ e.versionNo ? `ฉบับที่ ${e.versionNo}` : 'ข้อมูลหลัก' }}</td>
            <td data-label="ผู้แก้ไข">{{ e.editedBy }}</td>
            <td data-label="วันเวลา" class="num">{{ fmtDT(e.editedAt) }}</td>
            <td data-label="ประเภทการเปลี่ยนแปลง"><span :class="['badge', badge(e.type)]">{{ e.type }}</span></td>
            <td data-label="รายละเอียด">{{ e.detail }}</td>
            <td><AppIcon :name="open === e.id ? 'chevron-down' : 'chevron-right'" :size="16" /></td>
          </tr>
          <tr v-if="open === e.id" class="detail">
            <td :colspan="showLaw ? 7 : 6">
              <div class="stack s8">
                <span class="strong cap">รายละเอียดการเปลี่ยนแปลง</span>
                <div class="diff">
                  <div class="before"><span class="small strong">ก่อนแก้ไข</span>{{ '\n' + e.before }}</div>
                  <div class="after"><span class="small strong">หลังแก้ไข</span>{{ '\n' + e.after }}</div>
                </div>
              </div>
            </td>
          </tr>
        </template>
      </tbody>
    </table>
  </div>
</template>
