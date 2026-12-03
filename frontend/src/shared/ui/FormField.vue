<script setup>
/* Label above the control · * = required · error under the control with an icon. */
import AppIcon from '@/shared/ui/AppIcon.vue'

defineProps({
  id: { type: String, required: true },
  label: { type: String, required: true },
  required: Boolean,
  error: { type: String, default: '' },
  help: { type: String, default: '' }
})
</script>

<template>
  <div :class="['field', { 'has-err': error }]">
    <label :for="id">{{ label }}<template v-if="required"><span class="req" aria-hidden="true">*</span><span class="sr">(จำเป็น)</span></template></label>
    <slot />
    <span v-if="error" :id="`${id}-err`" class="errmsg"><AppIcon name="alert-circle" :size="14" />{{ error }}</span>
    <span v-else-if="help" class="help">{{ help }}</span>
  </div>
</template>
