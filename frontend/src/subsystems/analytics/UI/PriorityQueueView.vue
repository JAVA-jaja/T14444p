<script setup>
import { ref, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import PageHeader from '@/shared/ui/PageHeader.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import FormField from '@/shared/ui/FormField.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import { toast } from '@/shared/composables/useFeedback'
import { FILTER_OPTIONS } from '../mocks/analyticsMock'
import { fetchPriorityQueue } from '../services/analyticsApi'

const router = useRouter()
const area = ref('all')
const loading = ref(false)
const items = ref([])

async function load () {
  loading.value = true
  try {
    items.value = await fetchPriorityQueue({ area: area.value })
  } finally {
    loading.value = false
  }
}

onMounted(load)
watch(area, load)

function openReview (item) {
  toast('info', `กำลังเปิดหน้าตรวจคำขอ ${item.id}`)
  router.push('/platform/6')
}
</script>

<template>
  <PageHeader
    title="คำขอที่ควรตรวจก่อน"
    sub="จัดลำดับความสำคัญของคำขอค้างตรวจตามเกณฑ์ SLA และความเร่งด่วน"
    :crumbs="[{ label: 'ระบบรายงานและสถิติ', to: { name: 'analytics.home' } }, { label: 'คำขอที่ควรตรวจก่อน' }]"
  />

  <div class="card">
    <div class="toolbar">
      <FormField label="กรองตามพื้นที่">
        <select v-model="area" class="input">
          <option v-for="o in FILTER_OPTIONS.areas" :key="o.value" :value="o.value">{{ o.label }}</option>
        </select>
      </FormField>
    </div>
  </div>

  <StateBlock v-if="loading" kind="loading" title="กำลังจัดลำดับคำขอ..." />

  <div v-else class="card">
    <StateBlock
      v-if="items.length === 0"
      kind="empty"
      title="ไม่มีคำขอค้างตรวจในพื้นที่ที่เลือก"
      sub="คำขอทั้งหมดได้รับการตรวจสอบเรียบร้อยแล้ว"
    />

    <div v-else class="tbl-wrap">
      <table class="tbl">
        <thead>
          <tr>
            <th>รหัสคำขอ</th>
            <th>ผู้ยื่นคำขอ / พืช</th>
            <th>คะแนนจัดลำดับ</th>
            <th>เหตุผลที่ควรตรวจก่อน</th>
            <th>การดำเนินการ</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in items" :key="item.id">
            <td>
              <strong>{{ item.id }}</strong>
              <div class="small muted">{{ item.certType }}</div>
            </td>
            <td>
              <div>{{ item.applicant }}</div>
              <div class="small muted">{{ item.plant }} · {{ item.area }}</div>
            </td>
            <td>
              <span class="badge" :class="item.score >= 85 ? 'err' : 'warn'">
                {{ item.score }} คะแนน
              </span>
            </td>
            <td>
              <ul class="reason-list">
                <li v-for="(r, idx) in item.reasons" :key="idx">{{ r }}</li>
              </ul>
            </td>
            <td>
              <BaseButton size="sm" icon="external-link" @click="openReview(item)">
                เปิดหน้าตรวจคำขอ
              </BaseButton>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<style scoped>
.reason-list { margin: 0; padding-left: 18px; font-size: 13px; }
.reason-list li + li { margin-top: 2px; }
</style>
