<script setup>
import { ref, computed, watch } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import FormField from '@/shared/ui/FormField.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import { fmtD } from '@/shared/utils/format'

const props = defineProps({
  open: Boolean,
  renewal: { type: Object, default: null },
  originalCert: { type: Object, default: null },
  saving: Boolean,
  serverError: { type: String, default: '' }
})

const emit = defineEmits(['close', 'submit'])

const decision = ref('APPROVE')
const expiryDate = ref('')
const reason = ref('')
const dateError = ref('')
const reasonError = ref('')
const summaryError = ref('')

const calculatedValidFrom = computed(() => {
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  const expStr = props.originalCert?.expiryDate
  if (expStr) {
    const [y, m, d] = expStr.split('-').map(Number)
    const exp = new Date(y, m - 1, d)
    if (exp >= today) {
      exp.setDate(exp.getDate() + 1)
      return `${exp.getFullYear()}-${String(exp.getMonth() + 1).padStart(2, '0')}-${String(exp.getDate()).padStart(2, '0')}`
    }
  }
  return `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}-${String(today.getDate()).padStart(2, '0')}`
})

watch(
  () => [props.open, props.renewal],
  ([isOpen]) => {
    if (!isOpen) return
    decision.value = 'APPROVE'
    reason.value = ''
    dateError.value = ''
    reasonError.value = ''
    summaryError.value = ''

    const vf = calculatedValidFrom.value
    const [y, m, d] = vf.split('-').map(Number)
    const defExp = new Date(y + 1, m - 1, d)
    expiryDate.value = `${defExp.getFullYear()}-${String(defExp.getMonth() + 1).padStart(2, '0')}-${String(defExp.getDate()).padStart(2, '0')}`
  },
  { immediate: true }
)

function handleSubmit () {
  dateError.value = ''
  reasonError.value = ''
  summaryError.value = ''

  if (decision.value === 'APPROVE') {
    if (!expiryDate.value || expiryDate.value < calculatedValidFrom.value) {
      dateError.value = 'วันหมดอายุใหม่ต้องไม่น้อยกว่าวันเริ่มรับรองต่อเนื่อง'
      summaryError.value = 'กรุณาตรวจสอบวันหมดอายุใหม่'
      return
    }
  } else {
    if (!reason.value.trim()) {
      reasonError.value = 'กรุณาระบุเหตุผลการไม่อนุมัติคำร้อง'
      summaryError.value = 'กรุณาระบุเหตุผล'
      return
    }
  }

  emit('submit', {
    renewalId: props.renewal.id,
    decision: decision.value,
    expiryDate: decision.value === 'APPROVE' ? expiryDate.value : null,
    reason: reason.value.trim()
  })
}

function onKey (e) {
  if (e.key === 'Escape' && !props.saving) emit('close')
}
</script>

<template>
  <div v-if="open" class="modal-root" @click.self="!saving && emit('close')" @keydown="onKey">
    <div class="modal" role="dialog" aria-modal="true" aria-labelledby="rd-title">
      <div class="mh">
        <div class="mi"><AppIcon name="clipboard-check" /></div>
        <h2 id="rd-title">พิจารณาคำร้องขอต่ออายุใบรับรอง</h2>
        <button type="button" class="icon-btn" aria-label="ปิดหน้าต่าง" :disabled="saving" @click="emit('close')">
          <AppIcon name="x" />
        </button>
      </div>

      <dl v-if="renewal" class="sum">
        <dt>ใบรับรองเดิม</dt><dd class="num">{{ renewal.previousCertificateNumber }}</dd>
        <dt>เกษตรกร</dt><dd>{{ renewal.farmerName }}</dd>
        <dt>พันธุ์พืช</dt><dd>{{ renewal.varietyName }}</dd>
        <dt>พื้นที่เพาะปลูก</dt><dd>{{ renewal.plantingArea }}</dd>
        <dt v-if="renewal.notes">หมายเหตุ</dt><dd v-if="renewal.notes">{{ renewal.notes }}</dd>
      </dl>

      <InfoBanner
        v-if="serverError || summaryError"
        tone="err"
        icon="alert-circle"
        :title="serverError || summaryError"
      />

      <form class="stack" novalidate @submit.prevent="handleSubmit">
        <div class="grid2">
          <label class="choice">
            <input v-model="decision" type="radio" value="APPROVE" />
            <span class="stack" style="gap:2px">
              <b>อนุมัติต่ออายุ</b>
              <span class="cap t2">ออกใบรับรองใหม่ต่อเนื่องอัตโนมัติ</span>
            </span>
          </label>
          <label class="choice">
            <input v-model="decision" type="radio" value="REJECT" />
            <span class="stack" style="gap:2px">
              <b>ไม่อนุมัติ</b>
              <span class="cap t2">ส่งคืนคำร้องพร้อมระบุเหตุผล</span>
            </span>
          </label>
        </div>

        <template v-if="decision === 'APPROVE'">
          <InfoBanner
            tone="info"
            icon="info"
            :title="`วันเริ่มรับรองต่อเนื่อง: ${fmtD(calculatedValidFrom)}`"
            message="ระบบคำนวณต่อจากวันหมดอายุเดิม (หรือวันปัจจุบันหากหมดอายุไปแล้ว)"
          />

          <FormField id="rd-expiry" label="กำหนดวันหมดอายุของใบรับรองใหม่" required :error="dateError">
            <input id="rd-expiry" v-model="expiryDate" type="date" class="input" :min="calculatedValidFrom" />
          </FormField>

          <FormField id="rd-note" label="หมายเหตุเพิ่มเติม (ถ้ามี)">
            <input id="rd-note" v-model="reason" class="input" placeholder="เช่น ผ่านการตรวจประเมินแปลง" />
          </FormField>
        </template>

        <FormField
          v-else
          id="rd-reject-reason"
          label="เหตุผลการไม่อนุมัติ"
          required
          :error="reasonError"
        >
          <textarea
            id="rd-reject-reason"
            v-model="reason"
            class="textarea"
            placeholder="ระบุเหตุผลที่ไม่อนุมัติคำร้องเพื่อแจ้งเกษตรกร..."
          />
        </FormField>

        <div class="mf">
          <BaseButton variant="outline" :disabled="saving" @click="emit('close')">ยกเลิก</BaseButton>
          <BaseButton
            type="submit"
            :variant="decision === 'REJECT' ? 'danger' : 'primary'"
            :icon="saving ? 'loader' : 'check'"
            :icon-spin="saving"
            :disabled="saving"
          >
            {{ saving ? 'กำลังบันทึก…' : (decision === 'APPROVE' ? 'ยืนยันอนุมัติและออกใบใหม่' : 'ยืนยันไม่อนุมัติ') }}
          </BaseButton>
        </div>
      </form>
    </div>
  </div>
</template>
