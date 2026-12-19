<script setup>
/* In-page message bar. tone: info | ok | warn | err | neu */
import AppIcon from '@/shared/ui/AppIcon.vue'

defineProps({
  tone: { type: String, default: 'info' },
  icon: { type: String, default: 'info' },
  title: { type: String, required: true },
  message: { type: String, default: '' }
})
</script>

<template>
  <div :class="['banner', tone]" :role="tone === 'err' ? 'alert' : 'status'">
    <AppIcon :name="icon" />
    <div class="stack s8" style="gap:2px">
      <span class="bt">{{ title }}</span>
      <p v-if="message">{{ message }}</p>
      <slot />
    </div>
  </div>
</template>
