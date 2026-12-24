<script setup>
import { ref, computed, watch, nextTick } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import FormField from '@/shared/ui/FormField.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import { confirmDialog } from '@/shared/composables/useFeedback'
import { validateAttachmentFile, INVALID_ATTACHMENT_MSG } from '../services/certificateService'

const props = defineProps({
  open: Boolean,
  certificate: { type: Object, default: null },
  initialAction: { type: String, default: 'SUSPEND' },
  saving: Boolean,
  serverError: { type: String, default: '' }
})

const emit = defineEmits(['close', 'submit'])

const action = ref('SUSPEND')
const reason = ref('')
const evidenceFile = ref(null)
const fileInput = ref(null)
const reasonInput = ref(null)

const reasonError = ref('')
const fileError = ref('')
const summaryError = ref('')

const ACTION_OPTIONS = computed(() => {
  const stored = props.certificate?.storedStatus || props.certificate?.status || 'ACTIVE'
  return [
    { value: 'SUSPEND', label: 'ระงับชั่วคราว', allowed: stored === 'ACTIVE' },
    { value: 'PROPOSE_REVOKE', label: 'เสนอเพิกถอน', allowed: stored === 'ACTIVE' || stored === 'SUSPENDED' },
    { value: 'REVOKE', label: 'เพิกถอนถาวร (ย้อนกลับไม่ได้)', allowed: ['ACTIVE', 'SUSPENDED', 'REVOCATION_PENDING'].includes(stored) }
  ].filter(o => o.allowed)
})

watch(
  () => [props.open, props.certificate, props.initialAction],
  async ([isOpen]) => {
    if (!isOpen) return
    reason.value = ''
    evidenceFile.value = null
    reasonError.value = ''
    fileError.value = ''
    summaryError.value = ''
    if (fileInput.value) fileInput.value.value = ''

    const allowedValues = ACTION_OPTIONS.value.map(o => o.value)
    action.value = allowedValues.includes(props.initialAction)
      ? props.initialAction
      : (allowedValues[0] || 'SUSPEND')

    await nextTick()
    reasonInput.value?.focus()
  },
  { immediate: true }
)

function onFileChange (e) {
  fileError.value = ''
  const file = e.target.files?.[0] || null
  if (!file) {
    evidenceFile.value = null
    return
  }
  const err = validateAttachmentFile(file)
  if (err) {
    fileError.value = err
    evidenceFile.value = null
    if (fileInput.value) fileInput.value.value = ''
    return
  }
  evidenceFile.value = file
}

async function handleSubmit () {
  reasonError.value = ''
  fileError.value = ''
  summaryError.value = ''

  if (!reason.value.trim()) {
    reasonError.value = 'กรุณาระบุเหตุผลการดำเนินการ'
  }
  if (!evidenceFile.value) {
    fileError.value = 'กรุณาแนบไฟล์หลักฐานประกอบ (PDF หรือ JPG/PNG ไม่เกิน 10MB)'
  } else {
    const fErr = validateAttachmentFile(evidenceFile.value)
    if (fErr) fileError.value = INVALID_ATTACHMENT_MSG
  }

  if (reasonError.value || fileError.value) {
    summaryError.value = 'กรุณาระบุเหตุผลและแนบหลักฐานประกอบให้ครบถ้วน'
    return
  }

  if (action.value === 'REVOKE') {
    const ok = await confirmDialog({
      title: 'ยืนยันการเพิกถอนใบรับรองถาวร',
      danger: true,
      okLabel: 'ยืนยันเพิกถอนถาวร',
      intro: 'การเพิกถอนใบรับรองไม่สามารถย้อนกลับได้ และหน้าตรวจสอบสาธารณะจะแสดงสถานะถูกเพิกถอนทันที',
      rows: [
        ['เลขที่ใบรับรอง', props.certificate?.certificateNumber || '-'],
        ['ผู้ได้รับรอง', props.certificate?.farmerName || '-'],
        ['เหตุผล', reason.value.trim()]
      ]
    })
    if (!ok) return
  }

  emit('submit', {
    certificateId: props.certificate.id,
    action: action.value,
    reason: reason.value.trim(),
    evidenceFile: evidenceFile.value
  })
}

function onKey (e) {
  if (e.key === 'Escape' && !props.saving) emit('close')
}
</script>

<template>
  <div v-if="open" class="modal-root" @click.self="!saving && emit('close')" @keydown="onKey">
    <div class="modal" role="dialog" aria-modal="true" aria-labelledby="cert-act-title">
      <div class="mh">
        <div class="mi danger"><AppIcon name="alert-circle" /></div>
        <h2 id="cert-act-title">ดำเนินการจัดการสถานะใบรับรอง</h2>
        <button type="button" class="icon-btn" aria-label="ปิดหน้าต่าง" :disabled="saving" @click="emit('close')">
          <AppIcon name="x" />
        </button>
      </div>

      <dl v-if="certificate" class="sum">
        <dt>เลขที่ใบรับรอง</dt><dd class="num">{{ certificate.certificateNumber }}</dd>
        <dt>ผู้ได้รับรอง</dt><dd>{{ certificate.farmerName }}</dd>
        <dt>พันธุ์พืช</dt><dd>{{ certificate.varietyName }}</dd>
      </dl>

      <InfoBanner
        v-if="serverError || summaryError"
        tone="err"
        icon="alert-circle"
        :title="serverError || summaryError"
      />

      <form class="stack" novalidate @submit.prevent="handleSubmit">
        <FormField id="ca-action" label="ประเภทการดำเนินการ" required>
          <select id="ca-action" v-model="action" class="select">
            <option v-for="opt in ACTION_OPTIONS" :key="opt.value" :value="opt.value">
              {{ opt.label }}
            </option>
          </select>
        </FormField>

        <InfoBanner
          v-if="action === 'REVOKE'"
          tone="warn"
          icon="alert-circle"
          title="คำเตือน: การเพิกถอนถาวรไม่สามารถย้อนกลับได้"
          message="หลังยืนยัน ระบบจะขอให้คุณกดยืนยันซ้ำอีกครั้งเพื่อความปลอดภัย"
        />

        <FormField id="ca-reason" label="ระบุเหตุผลการดำเนินการ" required :error="reasonError">
          <textarea
            id="ca-reason"
            ref="reasonInput"
            v-model="reason"
            class="textarea"
            placeholder="ระบุข้อเท็จจริงและเหตุผลประกอบการระงับหรือเพิกถอนใบรับรอง..."
          />
        </FormField>

        <FormField
          id="ca-evidence"
          label="แนบหลักฐานประกอบ"
          required
          help="รองรับไฟล์ PDF หรือ JPG/PNG ขนาดไม่เกิน 10MB"
          :error="fileError"
        >
          <input
            id="ca-evidence"
            ref="fileInput"
            type="file"
            accept=".pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png"
            class="input"
            style="padding:8px 12px"
            @change="onFileChange"
          />
          <p v-if="evidenceFile" class="cap t2" style="margin-top:4px">
            ไฟล์ที่เลือก: <b>{{ evidenceFile.name }}</b>
          </p>
        </FormField>

        <div class="mf">
          <BaseButton variant="outline" :disabled="saving" @click="emit('close')">ยกเลิก</BaseButton>
          <BaseButton
            type="submit"
            variant="danger"
            :icon="saving ? 'loader' : 'check'"
            :icon-spin="saving"
            :disabled="saving || !ACTION_OPTIONS.length"
          >
            {{ saving ? 'กำลังดำเนินการ…' : 'ยืนยันการดำเนินการ' }}
          </BaseButton>
        </div>
      </form>
    </div>
  </div>
</template>
