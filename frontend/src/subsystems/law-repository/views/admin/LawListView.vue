<script setup>
/* 3.1 Admin: list of laws (main data) with filter by name and type. */
import { computed, ref } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import LawStatusBadge from '@/subsystems/law-repository/components/LawStatusBadge.vue'
import OfficialSourceBadge from '@/subsystems/law-repository/components/OfficialSourceBadge.vue'
import { repo, currentVersion } from '@/subsystems/law-repository/store/repository'
import { LAW_TYPES } from '@/subsystems/law-repository/config/lookups'
import { useLawReader } from '@/subsystems/law-repository/composables/useLawReader'
import { fmtD } from '@/shared/utils/format'

const { readLaw } = useLawReader()
const q = ref('')
const type = ref('')
const rows = computed(() => repo.laws.filter(l => (!q.value || l.name.includes(q.value.trim())) && (!type.value || l.type === type.value)))
</script>

<template>
  <PageHeader title="จัดการข้อมูลกฎหมาย" sub="ข้อมูลหลักของกฎหมายและมาตรฐานทั้งหมดในระบบ" :crumbs="[{ label: 'หน้าหลัก', to: { name: 'home' } }, { label: 'จัดการข้อมูลกฎหมาย' }]">
    <template #actions><BaseButton icon="plus" :to="{ name: 'law-form' }">เพิ่มกฎหมายใหม่</BaseButton></template>
  </PageHeader>

  <div class="toolbar">
    <FormField id="lf-q" label="ค้นหาชื่อกฎหมาย" style="flex:2 1 260px">
      <div class="inwrap"><AppIcon name="search" /><input id="lf-q" v-model="q" class="input" placeholder="พิมพ์ชื่อกฎหมาย"></div>
    </FormField>
    <FormField id="lf-type" label="ประเภท" style="flex:1 1 180px">
      <select id="lf-type" v-model="type" class="select"><option value="">ทุกประเภท</option><option v-for="t in LAW_TYPES" :key="t">{{ t }}</option></select>
    </FormField>
  </div>

  <div v-if="rows.length" class="tbl-wrap cards">
    <table class="tbl cards">
      <thead><tr><th>ชื่อกฎหมาย</th><th>ประเภท</th><th>สถานะ</th><th>แหล่งที่มา</th><th>มีผลใช้บังคับ (ฉบับปัจจุบัน)</th><th>การดำเนินการ</th></tr></thead>
      <tbody>
        <tr v-for="l in rows" :key="l.id">
          <td class="name" data-label="ชื่อกฎหมาย">{{ l.name }}<div><span class="tag">ฉบับปัจจุบัน · ฉบับที่ {{ currentVersion(l).no }}</span></div></td>
          <td data-label="ประเภท"><span class="tag">{{ l.type }}</span></td>
          <td data-label="สถานะ"><LawStatusBadge :status="l.status" /></td>
          <td data-label="แหล่งที่มา">{{ l.source }}<div><OfficialSourceBadge :law="l" /></div></td>
          <td data-label="มีผลใช้บังคับ (ฉบับปัจจุบัน)" class="num">{{ currentVersion(l).effectiveOn ? fmtD(currentVersion(l).effectiveOn) : '–' }}</td>
          <td>
            <div class="row" style="gap:4px;flex-wrap:nowrap">
              <BaseButton variant="ghost" icon="pencil" :to="{ name: 'law-form', params: { id: l.id } }">แก้ไข</BaseButton>
              <BaseButton variant="outline" icon="eye" :to="readLaw(l.id)">ดู</BaseButton>
            </div>
          </td>
        </tr>
      </tbody>
    </table>
  </div>
  <StateBlock v-else title="ไม่พบกฎหมายที่ตรงกับตัวกรอง" message="ลองเปลี่ยนคำค้นหรือประเภท" />
  <p class="cap t2">เนื้อหาฉบับเต็ม เวอร์ชัน หัวข้อ และการเชื่อมโยงพืช จัดการได้จากเมนูของแต่ละส่วน</p>
</template>
