<script setup>
/* 3.4 Search by keyword (name / full text / summary), law name, plant, topic, type, status — one or many conditions. */
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import { search, conditionList, removeCondition, resetCriteria, runSearch, hasConditions, NEED_CONDITION_MSG } from '@/subsystems/law-repository/composables/useSearch'
import { toast } from '@/shared/composables/useFeedback'
import { repo } from '@/subsystems/law-repository/store/repository'
import { LAW_TYPES, LAW_STATUSES } from '@/subsystems/law-repository/config/lookups'
import { fmtDT } from '@/shared/utils/format'

const router = useRouter()
const conds = computed(() => conditionList(search.criteria))
const scopes = [['name', 'ชื่อกฎหมาย'], ['content', 'เนื้อหากฎหมายฉบับเต็ม'], ['summary', 'สรุปกฎหมาย']]

function submit () {
  const c = search.criteria
  if (c.keyword && !Object.values(c.scope).some(Boolean)) {
    toast('err', 'เลือกอย่างน้อยหนึ่งแหล่งที่จะค้นหาคำสำคัญ', 'เช่น ชื่อกฎหมาย หรือ เนื้อหากฎหมายฉบับเต็ม')
    return
  }
  if (!hasConditions()) { toast('err', 'ยังไม่ได้ระบุเงื่อนไขการค้นหา', NEED_CONDITION_MSG); return }
  runSearch()
  router.push({ name: 'results' })
}
</script>

<template>
  <PageHeader title="ค้นหากฎหมายและมาตรฐาน" sub="กรอกเงื่อนไขช่องเดียวหรือหลายช่องก็ได้ ไม่จำเป็นต้องกรอกทุกช่อง"
              :crumbs="[{ label: 'หน้าหลัก', to: { name: 'home' } }, { label: 'ค้นหากฎหมายและมาตรฐาน' }]" />

  <form class="card" aria-label="เงื่อนไขการค้นหา" novalidate @submit.prevent="submit">
    <FormField id="q-kw" label="ค้นหาจากคำสำคัญ">
      <div class="inwrap"><AppIcon name="search" /><input id="q-kw" v-model.trim="search.criteria.keyword" class="input" placeholder="เช่น ขึ้นทะเบียนพันธุ์, เมล็ดพันธุ์"></div>
    </FormField>
    <fieldset class="stack s8" style="border:0;padding:0;margin:0">
      <legend class="strong cap" style="margin-bottom:4px">ค้นหาคำสำคัญใน</legend>
      <div class="opts">
        <label v-for="[k, l] in scopes" :key="k" class="check"><input v-model="search.criteria.scope[k]" type="checkbox">{{ l }}</label>
      </div>
    </fieldset>
    <hr class="sep">
    <div class="grid3">
      <FormField id="q-lawName" label="ชื่อกฎหมาย"><input id="q-lawName" v-model.trim="search.criteria.lawName" class="input" placeholder="เช่น พระราชบัญญัติคุ้มครองพันธุ์พืช"></FormField>
      <FormField id="q-plant" label="ชื่อพืช" help="ค้นจากพืชที่เชื่อมโยงด้วย plantId"><input id="q-plant" v-model.trim="search.criteria.plant" class="input" placeholder="เช่น ข้าว, ข้าวโพด"></FormField>
      <FormField id="q-topic" label="หัวข้อกฎหมาย">
        <select id="q-topic" v-model="search.criteria.topicId" class="select"><option value="">ทุกหัวข้อ</option><option v-for="t in repo.topics" :key="t.id" :value="t.id">{{ t.name }}</option></select>
      </FormField>
    </div>
    <div class="grid3">
      <FormField id="q-type" label="ประเภทกฎหมาย">
        <select id="q-type" v-model="search.criteria.type" class="select"><option value="">ทุกประเภท</option><option v-for="t in LAW_TYPES" :key="t">{{ t }}</option></select>
      </FormField>
      <FormField id="q-status" label="สถานะ">
        <select id="q-status" v-model="search.criteria.status" class="select"><option value="">ทุกสถานะ</option><option v-for="s in LAW_STATUSES" :key="s">{{ s }}</option></select>
      </FormField>
    </div>
    <div class="stack s8" style="background:var(--subtle);border-radius:var(--r-md);padding:16px" aria-live="polite">
      <div class="row" style="gap:8px"><AppIcon name="filter" :size="16" /><span class="strong">เงื่อนไขที่เลือก ({{ conds.length }})</span></div>
      <div class="tags">
        <span v-for="[k, l] in conds" :key="k" class="chip">{{ l }}<button type="button" :aria-label="`ลบเงื่อนไข ${l}`" @click="removeCondition(k)"><AppIcon name="x" :size="14" /></button></span>
        <span v-if="!conds.length" class="cap t2">ยังไม่ได้เลือกเงื่อนไข — กรอกอย่างน้อย 1 ช่องก่อนกดค้นหา</span>
      </div>
    </div>
    <div class="actions" style="justify-content:flex-end">
      <BaseButton variant="outline" icon="x" @click="resetCriteria()">ล้างเงื่อนไข</BaseButton>
      <BaseButton type="submit" icon="search">ค้นหา</BaseButton>
    </div>
  </form>

  <InfoBanner title="คำแนะนำ" message="หากไม่แน่ใจชื่อกฎหมาย ให้ค้นจากชื่อพืชที่ปลูก เช่น “ข้าว” หรือ “ทุเรียน” ระบบจะแสดงกฎหมายที่เชื่อมโยงกับพืชนั้น" />

  <section class="card tight" aria-labelledby="h-log">
    <h3 id="h-log">ประวัติการค้นหาของฉัน</h3>
    <p class="cap t2">ระบบบันทึกเงื่อนไขและจำนวนผลลัพธ์ของแต่ละการค้นหา</p>
    <div class="tbl-wrap cards">
      <table class="tbl cards">
        <thead><tr><th>วันเวลา</th><th>เงื่อนไข</th><th>จำนวนผลลัพธ์</th></tr></thead>
        <tbody>
          <tr v-for="(s, i) in repo.searchLog.slice(0, 5)" :key="i">
            <td data-label="วันเวลา" class="num">{{ fmtDT(s.at) }}</td>
            <td data-label="เงื่อนไข"><template v-if="s.conditions.length">{{ s.conditions.join(' · ') }}</template><span v-else class="t2">ไม่มีเงื่อนไข (ทั้งหมด)</span></td>
            <td data-label="จำนวนผลลัพธ์" class="num">{{ s.resultCount }} รายการ</td>
          </tr>
        </tbody>
      </table>
    </div>
  </section>
</template>
