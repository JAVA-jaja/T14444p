<script setup>
import { ref, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import { toast } from '@/shared/composables/useFeedback'
import { FILTER_OPTIONS } from '../mocks/analyticsMock'
import { fetchCommonIssues, createContentImprovement } from '../services/analyticsApi'

const router = useRouter()
const filters = ref({ plant: 'all', certType: 'all' })
const loading = ref(false)
const loadError = ref('')
const data = ref({ sufficient: true, failedChecklistItems: [], rejectionReasons: [] })

async function load () {
  loading.value = true
  loadError.value = ''
  try {
    data.value = await fetchCommonIssues(filters.value)
  } catch (e) {
    loadError.value = e?.message || 'ไม่สามารถโหลดสถิติปัญหาที่พบบ่อยได้'
  } finally {
    loading.value = false
  }
}

async function sendIssueToImprovement (issue) {
  const res = await createContentImprovement({
    sourceType: 'U10-09',
    sourceKey: issue.id,
    title: `ปรับปรุงคำแนะนำ: ${issue.item}`,
    targetLink: '/platform/7',
    targetLabel: 'ระบบเช็กลิสต์และเอกสาร'
  })
  if (!res.ok && res.reason === 'DUPLICATE') {
    toast('info', 'มีรายการปรับปรุงสำหรับประเด็นนี้อยู่แล้ว กำลังพาไปดูรายการ')
  } else {
    toast('ok', 'ส่งประเด็นไปยังรายการปรับปรุงเนื้อหาแล้ว')
  }
  router.push({ name: 'analytics.improvements' })
}

onMounted(load)
watch(filters, load, { deep: true })
</script>

<template>
  <PageHeader
    title="วิเคราะห์ปัญหาที่พบบ่อย"
    sub="ข้อที่ตรวจไม่ผ่านบ่อยและเหตุผลปฏิเสธเพื่อนำไปปรับปรุงคู่มือและเนื้อหา"
    :crumbs="[{ label: 'ระบบรายงานและสถิติ', to: { name: 'analytics.home' } }, { label: 'วิเคราะห์ปัญหาที่พบบ่อย' }]"
  />

  <DemoDataNotice />

  <div class="card">
    <div class="grid2">
      <FormField label="เลือกพืช">
        <select v-model="filters.plant" class="input">
          <option value="all">ทุกชนิดพืช</option>
          <option value="rice">ข้าวหอมมะลิ 105</option>
          <option value="longan">ลำไยอีดอ</option>
        </select>
      </FormField>
      <FormField label="เลือกประเภทใบรับรอง">
        <select v-model="filters.certType" class="input">
          <option v-for="o in FILTER_OPTIONS.certTypes" :key="o.value" :value="o.value">{{ o.label }}</option>
        </select>
      </FormField>
    </div>
  </div>

  <StateBlock v-if="loading" kind="loading" title="กำลังวิเคราะห์ปัญหาที่พบบ่อย..." />

  <StateBlock v-else-if="loadError" kind="error" title="โหลดข้อมูลไม่สำเร็จ" :sub="loadError">
    <template #actions>
      <BaseButton size="sm" @click="load">ลองใหม่</BaseButton>
    </template>
  </StateBlock>

  <InfoBanner
    v-else-if="!data.sufficient"
    tone="warn"
    title="ข้อมูลไม่เพียงพอสำหรับแสดงสถิติ"
    text="จำนวนคำขอในเงื่อนไขที่เลือกต่ำกว่าเกณฑ์ขั้นต่ำ จึงไม่แสดงสถิติ"
  />

  <template v-else>
    <div class="grid2">
      <div class="card">
        <div class="card-h">
          <div>
            <h3>อันดับข้อที่ตรวจไม่ผ่านบ่อย</h3>
            <div class="small muted">แสดงสถิติเมื่อมีตัวอย่างอย่างน้อย 10 รายการ</div>
          </div>
        </div>
        <div class="tbl-wrap">
          <table class="tbl compact-tbl">
            <thead>
              <tr><th>รายการ</th><th>พืช</th><th class="col-count">จำนวนครั้ง</th><th>จัดการ</th></tr>
            </thead>
            <tbody>
              <tr v-for="i in data.failedChecklistItems" :key="i.id">
                <td class="wrap-cell">{{ i.item }}</td>
                <td class="small muted wrap-cell">{{ i.plant }}</td>
                <td class="col-count"><span class="badge err">{{ i.count }}</span></td>
                <td>
                  <BaseButton size="sm" variant="outline" icon="plus" @click="sendIssueToImprovement(i)">
                    ส่งปรับปรุง
                  </BaseButton>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <div class="card">
        <div class="card-h">
          <div>
            <h3>เหตุผลปฏิเสธที่พบบ่อย</h3>
            <div class="small muted">แสดงสถิติเมื่อมีตัวอย่างอย่างน้อย 10 รายการ</div>
          </div>
        </div>
        <div class="tbl-wrap">
          <table class="tbl compact-tbl">
            <thead>
              <tr><th>เหตุผล</th><th class="col-count">จำนวนครั้ง</th></tr>
            </thead>
            <tbody>
              <tr v-for="r in data.rejectionReasons" :key="r.id">
                <td class="wrap-cell">{{ r.reason }}</td>
                <td class="col-count"><span class="badge warn">{{ r.count }}</span></td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>
  </template>
</template>

<style scoped>
.compact-tbl { table-layout: fixed; width: 100%; }
.wrap-cell { white-space: normal; word-break: break-word; }
.col-count { width: 96px; text-align: right; white-space: nowrap; }
</style>
