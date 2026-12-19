<script setup>
import AppIcon from '@/shared/ui/AppIcon.vue'
import { feedbackState, dismissToast } from '@/shared/composables/useFeedback'

const { toasts } = feedbackState
const iconOf = k => (k === 'ok' ? 'check-circle' : k === 'err' ? 'alert-circle' : 'info')
</script>

<template>
  <div class="toasts" aria-live="polite">
    <div v-for="t in toasts" :key="t.id" :class="['toast', t.kind]">
      <AppIcon :name="iconOf(t.kind)" />
      <div class="stack" style="gap:2px;flex:1">
        <span class="tt">{{ t.title }}</span>
        <p v-if="t.message">{{ t.message }}</p>
      </div>
      <button type="button" class="icon-btn" aria-label="ปิดการแจ้งเตือน" @click="dismissToast(t.id)"><AppIcon name="x" :size="16" /></button>
    </div>
  </div>
</template>
