<script setup>
import BaseButton from '@/shared/ui/BaseButton.vue'
import { useLawReader } from '@/subsystems/law-repository/composables/useLawReader'
import VerificationBadge from '@/subsystems/law-repository/components/VerificationBadge.vue'
import { lawById } from '@/subsystems/law-repository/store/repository'
import { TARGET_LABEL } from '@/subsystems/law-repository/config/lookups'
import { fmtDT } from '@/shared/utils/format'

const { readLaw } = useLawReader()
defineProps({
  records: { type: Array, required: true },
  showLaw: { type: Boolean, default: true }
})
</script>

<template>
  <div class="tbl-wrap cards">
    <table class="tbl cards">
      <thead>
        <tr><th>วันที่ตรวจสอบ</th><th v-if="showLaw">ชื่อกฎหมาย</th><th>ประเภทข้อมูล / เวอร์ชัน</th><th>ผลการตรวจสอบ</th><th>หมายเหตุ</th><th>ผู้ตรวจสอบ</th><th v-if="showLaw"><span class="sr">การดำเนินการ</span></th></tr>
      </thead>
      <tbody>
        <tr v-for="v in records" :key="v.id">
          <td data-label="วันที่ตรวจสอบ" class="num strong">{{ fmtDT(v.verifiedAt) }}</td>
          <td v-if="showLaw" class="name" data-label="ชื่อกฎหมาย">{{ lawById(v.lawId)?.name }}</td>
          <td data-label="ประเภทข้อมูล / เวอร์ชัน"><span class="tag">{{ TARGET_LABEL[v.target] }}{{ v.versionNo ? ` · ฉบับที่ ${v.versionNo}` : '' }}</span></td>
          <td data-label="ผลการตรวจสอบ"><VerificationBadge v-if="v.result === 'pass'" status="pass" extra="ผ่าน" /><VerificationBadge v-else status="fail" /></td>
          <td data-label="หมายเหตุ"><template v-if="v.note">{{ v.note }}</template><span v-else class="nil">ไม่มี</span></td>
          <td data-label="ผู้ตรวจสอบ">{{ v.verifiedBy }}</td>
          <td v-if="showLaw"><BaseButton variant="outline" icon="eye" :to="readLaw(v.lawId, v.target === 'main' ? undefined : v.versionNo)">ดูรายละเอียด</BaseButton></td>
        </tr>
      </tbody>
    </table>
  </div>
</template>
