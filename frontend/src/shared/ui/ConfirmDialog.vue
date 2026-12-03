<script setup>
/* Confirm-before-saving dialog. Opened with confirmDialog() from useFeedback. */
import { nextTick, ref, watch } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import { feedbackState, closeDialog } from '@/shared/composables/useFeedback'

const d = feedbackState.dialog
const okBtn = ref(null)
let lastFocus = null
watch(() => d.open, async open => {
  if (open) { lastFocus = document.activeElement; await nextTick(); okBtn.value?.focus() } else lastFocus?.focus?.()
})
const onKey = e => { if (e.key === 'Escape') closeDialog(false) }
</script>

<template>
  <div v-if="d.open" class="modal-root" @click.self="closeDialog(false)" @keydown="onKey">
    <div class="modal" role="dialog" aria-modal="true" aria-labelledby="m-title">
      <div class="mh">
        <div :class="['mi', { danger: d.danger }]"><AppIcon :name="d.icon" /></div>
        <h2 id="m-title">{{ d.title }}</h2>
        <button type="button" class="icon-btn" aria-label="ปิด" @click="closeDialog(false)"><AppIcon name="x" /></button>
      </div>
      <p v-if="d.intro" class="t2">{{ d.intro }}</p>
      <dl v-if="d.rows.length" class="sum">
        <template v-for="[k, v] in d.rows" :key="k"><dt>{{ k }}</dt><dd>{{ v }}</dd></template>
      </dl>
      <div class="mf">
        <button type="button" class="btn btn-outline" @click="closeDialog(false)">ยกเลิก</button>
        <button ref="okBtn" type="button" :class="['btn', d.danger ? 'btn-danger' : 'btn-primary']" @click="closeDialog(true)">
          <AppIcon :name="d.danger ? 'trash' : 'check'" :size="16" />{{ d.okLabel }}
        </button>
      </div>
    </div>
  </div>
</template>
