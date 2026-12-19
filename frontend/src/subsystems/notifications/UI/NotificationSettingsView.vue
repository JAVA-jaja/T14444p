<template>
  <div class="stack">
    <PageHeader
      title="ตั้งค่าช่องทางแจ้งเตือน"
      subtitle="เลือกช่องทางการรับแจ้งเตือนทางเว็บและอีเมลสำหรับเหตุการณ์ต่างๆ"
    />

    <DemoDataNotice v-if="isDemo" />

    <InfoBanner
      v-if="!userEmailVerified"
      tone="warn"
      title="อีเมลของท่านยังไม่ได้รับการยืนยัน"
      message="ระบบจะยังไม่ส่งแจ้งเตือนไปยังอีเมล ท่านจะได้รับแจ้งเตือนผ่านทางหน้าเว็บเท่านั้น"
    />

    <div class="card">
      <div class="grid2">
        <div>
          <div style="font-weight: 600; margin-bottom: 4px;">อีเมลสำหรับรับการแจ้งเตือน</div>
          <div>
            <span>{{ userEmail || 'ไม่ระบุอีเมล' }}</span>
            <span
              class="badge"
              :style="userEmailVerified ? 'margin-left: 8px; background: #DCFCE7; color: #166534;' : 'margin-left: 8px; background: #FEF3C7; color: #92400E;'"
            >
              {{ userEmailVerified ? 'ยืนยันแล้ว' : 'ยังไม่ยืนยัน' }}
            </span>
          </div>
        </div>
        <div style="display: flex; align-items: center; justify-content: flex-end; gap: 8px;">
          <BaseButton
            variant="secondary"
            :loading="sendingTest"
            :disabled="!userEmail"
            @click="onSendTestEmail"
          >
            ส่งอีเมลทดสอบถึงฉัน
          </BaseButton>
        </div>
      </div>
    </div>

    <div class="card">
      <StateBlock v-if="loading" state="loading" message="กำลังโหลดการตั้งค่า..." />
      <StateBlock v-else-if="error" state="error" :message="error" @retry="load" />
      <StateBlock v-else-if="!items.length" state="empty" message="ไม่พบรายการประเภทแจ้งเตือน" />

      <template v-else>
        <table class="tbl">
          <thead>
            <tr>
              <th>ประเภทการแจ้งเตือน</th>
              <th style="width: 120px; text-align: center;">ทางเว็บ</th>
              <th style="width: 120px; text-align: center;">ทางอีเมล</th>
              <th>หมายเหตุ</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in items" :key="row.type">
              <td>{{ typeLabel(row.type) }}</td>
              <td style="text-align: center;">
                <input
                  v-model="row.webEnabled"
                  type="checkbox"
                  :disabled="row.critical"
                />
              </td>
              <td style="text-align: center;">
                <input
                  v-model="row.emailEnabled"
                  type="checkbox"
                  :disabled="row.critical"
                />
              </td>
              <td>
                <span v-if="row.critical" class="badge" style="background: #FEE2E2; color: #991B1B;">
                  ประเภทสำคัญปิดไม่ได้
                </span>
                <span v-else style="color: #64748B;">ปรับแต่งได้</span>
              </td>
            </tr>
          </tbody>
        </table>

        <div style="margin-top: 16px; display: flex; justify-content: flex-end;">
          <BaseButton :loading="saving" @click="onSave">
            บันทึก
          </BaseButton>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import { toast } from '@/shared/composables/useFeedback'
import { getPreferences, updatePreference, sendTestEmail } from '../services/notificationApi'

const TYPE_LABELS = {
  CERT_EXPIRY: 'ใบรับรองใกล้หมดอายุ',
  LAW_CHANGE: 'กฎหมายเปลี่ยนแปลง',
  STATUS_REJECTED: 'คำขอไม่ผ่านการพิจารณา',
  STATUS_APPROVED: 'คำขอได้รับการอนุมัติ',
  APPOINTMENT_REMINDER: 'แจ้งเตือนนัดหมาย',
  SYSTEM_ANNOUNCEMENT: 'ประกาศจากระบบ'
}

const loading = ref(false)
const saving = ref(false)
const sendingTest = ref(false)
const error = ref('')
const isDemo = ref(false)
const items = ref([])

const userEmail = ref('farmer1@example.com')
const userEmailVerified = ref(true)

const typeLabel = type => TYPE_LABELS[type] || type

async function load () {
  loading.value = true
  error.value = ''
  try {
    const res = await getPreferences()
    items.value = res.data || []
    isDemo.value = res.isDemo
  } catch (e) {
    error.value = e?.message || 'ไม่สามารถโหลดข้อมูลได้'
  } finally {
    loading.value = false
  }
}

async function onSave () {
  saving.value = true
  try {
    const editable = items.value.filter(i => !i.critical)
    for (const row of editable) {
      await updatePreference({
        type: row.type,
        webEnabled: row.webEnabled,
        emailEnabled: row.emailEnabled
      })
    }
    toast('ok', 'บันทึกการตั้งค่าเรียบร้อยแล้ว', 'ระบบได้อัปเดตช่องทางการแจ้งเตือนของคุณแล้ว')
  } catch (e) {
    toast('err', 'บันทึกไม่สำเร็จ', e?.message || 'กรุณาลองใหม่อีกครั้ง')
  } finally {
    saving.value = false
  }
}

async function onSendTestEmail () {
  sendingTest.value = true
  try {
    const res = await sendTestEmail(userEmail.value)
    if (res?.success) {
      toast('ok', 'ส่งอีเมลทดสอบสำเร็จ', `ส่งไปยัง ${userEmail.value} เรียบร้อยแล้ว`)
    } else {
      toast('err', 'ส่งอีเมลทดสอบไม่สำเร็จ', res?.error || 'ไม่สามารถส่งอีเมลได้')
    }
  } catch (e) {
    toast('err', 'ส่งอีเมลทดสอบไม่สำเร็จ', e?.message || 'เกิดข้อผิดพลาดในการเชื่อมต่อ')
  } finally {
    sendingTest.value = false
  }
}

onMounted(load)
</script>
