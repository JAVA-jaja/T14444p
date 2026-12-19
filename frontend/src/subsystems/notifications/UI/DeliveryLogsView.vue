<template>
  <div class="stack">
    <PageHeader
      title="สถานะการส่งอีเมล"
      subtitle="ตรวจสอบประวัติการส่งแจ้งเตือนทางเว็บและอีเมล พร้อมส่งซ้ำกรณีล้มเหลว"
    />

    <DemoDataNotice v-if="isDemo" />

    <div class="card">
      <div class="grid2">
        <FormField label="สถานะ">
          <select v-model="filters.status">
            <option value="">ทั้งหมด</option>
            <option value="SENT">สำเร็จ (SENT)</option>
            <option value="FAILED">ล้มเหลว (FAILED)</option>
            <option value="RETRYING">กำลังลองใหม่ (RETRYING)</option>
            <option value="SKIPPED">ข้ามการส่ง (SKIPPED)</option>
          </select>
        </FormField>
        <FormField label="ประเภท">
          <select v-model="filters.type">
            <option value="">ทั้งหมด</option>
            <option value="CERT_EXPIRY">ใบรับรองใกล้หมดอายุ</option>
            <option value="LAW_CHANGE">กฎหมายเปลี่ยนแปลง</option>
            <option value="STATUS_REJECTED">คำขอไม่ผ่าน</option>
            <option value="STATUS_APPROVED">คำขออนุมัติ</option>
          </select>
        </FormField>
        <FormField label="ตั้งแต่วันที่">
          <input v-model="filters.from" type="date" />
        </FormField>
        <FormField label="ถึงวันที่">
          <input v-model="filters.to" type="date" />
        </FormField>
      </div>
      <div style="margin-top: 12px; display: flex; justify-content: flex-end;">
        <BaseButton @click="load">ค้นหา</BaseButton>
      </div>
    </div>

    <div class="card">
      <StateBlock v-if="loading" state="loading" message="กำลังโหลดประวัติการส่ง..." />
      <StateBlock v-else-if="error" state="error" :message="error" @retry="load" />
      <StateBlock v-else-if="!filteredLogs.length" state="empty" message="ไม่พบประวัติการส่งตามเงื่อนไขที่เลือก" />

      <table v-else class="tbl">
        <thead>
          <tr>
            <th>เวลา</th>
            <th>ผู้รับ</th>
            <th>หัวเรื่อง / ประเภท</th>
            <th>ช่องทาง</th>
            <th>สถานะ</th>
            <th>ครั้งที่ลอง</th>
            <th>ข้อผิดพลาดล่าสุด</th>
            <th style="width: 110px;">จัดการ</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="log in filteredLogs" :key="log.id">
            <td>{{ formatDate(log.createdAt) }}</td>
            <td>
              <div>{{ log.recipientId }}</div>
              <small v-if="log.recipientEmail" style="color: #64748B;">{{ log.recipientEmail }}</small>
            </td>
            <td>{{ log.subject || '-' }}</td>
            <td>{{ log.channel }}</td>
            <td>
              <span class="badge" :style="statusStyle(log.status)">
                {{ log.status }}
              </span>
            </td>
            <td>{{ log.attempts }}</td>
            <td>{{ log.lastError || log.reason || '-' }}</td>
            <td>
              <BaseButton
                v-if="log.status === 'FAILED'"
                variant="secondary"
                :loading="resendingId === log.id"
                @click="onResend(log)"
              >
                ส่งซ้ำ
              </BaseButton>
              <span v-else style="color: #94A3B8;">-</span>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import { confirmDialog, toast } from '@/shared/composables/useFeedback'
import { getDeliveryLogs, resendDeliveryLog } from '../services/notificationApi'

const loading = ref(false)
const error = ref('')
const isDemo = ref(false)
const logs = ref([])
const resendingId = ref('')

const filters = reactive({
  status: '',
  type: '',
  from: '',
  to: ''
})

const filteredLogs = computed(() => {
  if (!filters.type) return logs.value
  return logs.value.filter(l => (l.subject || '').includes(filters.type) || (l.type === filters.type))
})

function statusStyle (status) {
  switch (status) {
    case 'SENT': return 'background: #DCFCE7; color: #166534;'
    case 'FAILED': return 'background: #FEE2E2; color: #991B1B;'
    case 'RETRYING': return 'background: #FEF3C7; color: #92400E;'
    default: return 'background: #F1F5F9; color: #475569;'
  }
}

function formatDate (iso) {
  if (!iso) return '-'
  return new Date(iso).toLocaleString('th-TH')
}

async function load () {
  loading.value = true
  error.value = ''
  try {
    const params = {
      status: filters.status || undefined,
      from: filters.from ? `${filters.from}T00:00:00Z` : undefined,
      to: filters.to ? `${filters.to}T23:59:59Z` : undefined
    }
    const res = await getDeliveryLogs(params)
    logs.value = res.data || []
    isDemo.value = res.isDemo
  } catch (e) {
    error.value = e?.message || 'ไม่สามารถโหลดข้อมูลได้'
  } finally {
    loading.value = false
  }
}

async function onResend (log) {
  const ok = await confirmDialog({
    title: 'ยืนยันการส่งอีเมลซ้ำ',
    okLabel: 'ส่งซ้ำ',
    intro: `ต้องการส่งอีเมลซ้ำไปยัง ${log.recipientEmail || log.recipientId} หรือไม่?`
  })
  if (!ok) return

  resendingId.value = log.id
  try {
    const res = await resendDeliveryLog(log.id)
    if (res?.ok) {
      toast('ok', 'ส่งคำสั่งส่งซ้ำแล้ว', 'ระบบกำลังดำเนินการส่งอีเมลใหม่อีกครั้ง')
      await load()
    } else {
      toast('err', 'ส่งซ้ำไม่สำเร็จ', res?.message || 'ไม่สามารถส่งซ้ำได้')
    }
  } catch (e) {
    toast('err', 'ส่งซ้ำไม่สำเร็จ', e?.message || 'เกิดข้อผิดพลาดในการเชื่อมต่อ')
  } finally {
    resendingId.value = ''
  }
}

onMounted(load)
</script>
