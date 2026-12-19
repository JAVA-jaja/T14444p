<script setup>
import { nextTick, ref, watch } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import FormField from '@/shared/ui/FormField.vue'

const props = defineProps({
  open: Boolean,
  application: { type: Object, default: null },
  submitting: Boolean
})

const emit = defineEmits(['close', 'confirm'])

const reason = ref('')
const error = ref('')
const inputEl = ref(null)

watch(() => props.open, async isOpen => {
  if (isOpen) {
    reason.value = ''
    error.value = ''
    await nextTick()
    inputEl.value?.focus()
  }
})

function submit () {
  const trimmed = reason.value.trim()
  if (!trimmed) {
    error.value = 'กรุณาระบุเหตุผลการยกเลิกคำขอ'
    inputEl.value?.focus()
    return
  }
  error.value = ''
  emit('confirm', trimmed)
}

function onKey (e) {
  if (e.key === 'Escape' && !props.submitting) emit('close')
}
</script>

<template>
  <div v-if="open" class="modal-root" @click.self="!submitting && emit('close')" @keydown="onKey">
    <div class="modal" role="dialog" aria-modal="true" aria-labelledby="cancel-app-title">
      <div class="mh">
        <div class="mi danger"><AppIcon name="alert-circle" /></div>
        <h2 id="cancel-app-title">ยืนยันการยกเลิกคำขอ</h2>
        <button type="button" class="icon-btn" aria-label="ปิด" :disabled="submitting" @click="emit('close')">
          <AppIcon name="x" />
        </button>
      </div>

      <p class="t2">
        การยกเลิกคำขอ <strong>{{ application?.ApplicationNo }}</strong>
        ({{ application?.PlantVarietyDetail?.VarietyNameTH || 'ไม่ระบุชื่อพันธุ์' }})
        ไม่สามารถย้อนกลับได้ กรุณาระบุเหตุผลประกอบการยกเลิก
      </p>

      <FormField id="cancel-reason" label="เหตุผลการยกเลิกคำขอ" required :error="error">
        <textarea
          id="cancel-reason"
          ref="inputEl"
          v-model="reason"
          class="textarea"
          rows="3"
          placeholder="เช่น ยื่นคำขอซ้ำซ้อน หรือประสงค์ปรับปรุงข้อมูลใหม่ทั้งหมด"
          :disabled="submitting"
        />
      </FormField>

      <div class="mf">
        <BaseButton variant="outline" :disabled="submitting" @click="emit('close')">ปิด</BaseButton>
        <BaseButton variant="danger" icon="x-circle" :disabled="submitting" @click="submit">
          {{ submitting ? 'กำลังยกเลิก...' : 'ยืนยันยกเลิกคำขอ' }}
        </BaseButton>
      </div>
    </div>
  </div>
</template>
