<script setup>
/* 3.6 Items waiting for verification: main data, each version, each summary. */
import { computed, ref, watch } from 'vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import PaginationBar from '@/shared/ui/PaginationBar.vue'
import VerificationBadge from '@/subsystems/law-repository/components/VerificationBadge.vue'
import VersionBadge from '@/subsystems/law-repository/components/VersionBadge.vue'
import { verificationItems } from '@/subsystems/law-repository/store/repository'
import { TARGET_LABEL } from '@/subsystems/law-repository/config/lookups'
import { useLawReader } from '@/subsystems/law-repository/composables/useLawReader'
import { fmtD } from '@/shared/utils/format'

const PER_PAGE = 8
const { readLaw } = useLawReader()
const ORDER = { fail: 0, pending: 1, none: 2, pass: 3 }
const type = ref('')
const status = ref('todo')
const page = ref(1)
watch([type, status], () => { page.value = 1 })

const all = computed(() => verificationItems())
const count = k => all.value.filter(x => x.check.status === k).length
const rows = computed(() => all.value
  .filter(x => (!type.value || x.target === type.value) && (status.value === 'all' || (status.value === 'todo' ? x.check.status !== 'pass' : x.check.status === status.value)))
  .sort((a, b) => ORDER[a.check.status] - ORDER[b.check.status] || b.law.updatedAt.localeCompare(a.law.updatedAt)))
const safePage = computed(() => Math.min(page.value, Math.max(1, Math.ceil(rows.value.length / PER_PAGE))))
const pageRows = computed(() => rows.value.slice((safePage.value - 1) * PER_PAGE, safePage.value * PER_PAGE))
const stats = [['none', 'ข้อมูลที่ยังไม่เคยตรวจ'], ['pending', 'รอตรวจซ้ำหลังมีการแก้ไข'], ['fail', 'ไม่ผ่าน รอผู้ดูแลแก้ไข']]
</script>

<template>
  <PageHeader title="รายการข้อมูลที่ต้องตรวจสอบ" sub="ข้อมูลหลัก เนื้อหาแต่ละเวอร์ชัน และสรุปกฎหมาย ที่ยังไม่ได้ตรวจ รอตรวจซ้ำ หรือไม่ผ่าน"
              :crumbs="[{ label: 'หน้าหลัก', to: { name: 'home' } }, { label: 'รายการข้อมูลที่ต้องตรวจสอบ' }]" />

  <div class="grid3">
    <div v-for="[k, l] in stats" :key="k" class="card tight statcard">
      <span class="n">{{ count(k) }}</span>
      <div class="stack" style="gap:4px"><div><VerificationBadge :status="k" /></div><span class="cap t2">{{ l }}</span></div>
    </div>
  </div>

  <div class="toolbar">
    <FormField id="wl-type" label="ประเภทข้อมูล" style="flex:1 1 220px">
      <select id="wl-type" v-model="type" class="select"><option value="">ทุกประเภท</option><option v-for="(l, k) in TARGET_LABEL" :key="k" :value="k">{{ l }}</option></select>
    </FormField>
    <FormField id="wl-st" label="สถานะการตรวจสอบ" style="flex:1 1 220px">
      <select id="wl-st" v-model="status" class="select">
        <option value="todo">ต้องดำเนินการ (ทั้งหมดที่ยังไม่ผ่าน)</option><option value="none">ยังไม่ได้ตรวจสอบ</option><option value="pending">รอตรวจสอบ</option>
        <option value="fail">ไม่ผ่านการตรวจสอบ</option><option value="pass">ตรวจสอบแล้ว</option><option value="all">ทุกสถานะ</option>
      </select>
    </FormField>
  </div>

  <template v-if="rows.length">
    <div class="tbl-wrap cards">
      <table class="tbl cards">
        <thead><tr><th>ชื่อกฎหมาย</th><th>เวอร์ชัน</th><th>ประเภทข้อมูล</th><th>สถานะการตรวจสอบ</th><th>ตรวจสอบล่าสุด</th><th><span class="sr">การดำเนินการ</span></th></tr></thead>
        <tbody>
          <tr v-for="x in pageRows" :key="`${x.law.id}-${x.target}-${x.versionNo}`">
            <td class="name" data-label="ชื่อกฎหมาย">{{ x.law.name }}</td>
            <td data-label="เวอร์ชัน"><VersionBadge v-if="x.versionNo" :law="x.law" :no="x.versionNo" /><span v-else class="nil">–</span></td>
            <td data-label="ประเภทข้อมูล"><span class="tag">{{ TARGET_LABEL[x.target] }}</span></td>
            <td data-label="สถานะการตรวจสอบ"><VerificationBadge :status="x.check.status" /></td>
            <td data-label="ตรวจสอบล่าสุด" class="num"><template v-if="x.check.last">{{ fmtD(x.check.last.verifiedAt) }}</template><span v-else class="nil">ยังไม่มี</span></td>
            <td><div class="row" style="gap:8px"><BaseButton variant="outline" icon="eye" :to="readLaw(x.law.id, x.target === 'main' ? undefined : x.versionNo)">ดูรายละเอียด</BaseButton><BaseButton icon="clipboard-check" :to="{ name: 'verify', query: { law: x.law.id, target: x.target, ver: x.versionNo ?? undefined } }">ตรวจสอบ</BaseButton></div></td>
          </tr>
        </tbody>
      </table>
    </div>
    <PaginationBar :total="rows.length" :page="safePage" :per-page="PER_PAGE" @update:page="p => (page = p)" />
  </template>
  <StateBlock v-else title="ไม่มีรายการที่ต้องตรวจสอบ" message="ข้อมูลตามตัวกรองนี้ผ่านการตรวจสอบครบแล้ว" />
</template>
