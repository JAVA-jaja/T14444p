<script setup>
/* Button of the platform design system.
   - `to`   → in-app link (RouterLink)
   - `href` → external link (opens in a new tab)
   - otherwise a <button> */
import AppIcon from '@/shared/ui/AppIcon.vue'

defineProps({
  variant: { type: String, default: 'primary' }, // primary | secondary | outline | ghost | danger
  size: { type: String, default: '' }, // '' | lg | sm
  icon: { type: String, default: '' },
  iconSpin: Boolean,
  to: { type: [String, Object], default: null },
  href: { type: String, default: '' },
  type: { type: String, default: 'button' },
  disabled: Boolean
})
</script>

<template>
  <RouterLink v-if="to" :to="to" :class="['btn', `btn-${variant}`, size && `btn-${size}`]">
    <AppIcon v-if="icon" :name="icon" :size="16" :spin="iconSpin" /><slot />
  </RouterLink>
  <a v-else-if="href" :href="href" target="_blank" rel="noopener" :class="['btn', `btn-${variant}`, size && `btn-${size}`]">
    <AppIcon v-if="icon" :name="icon" :size="16" /><slot />
  </a>
  <button v-else :type="type" :disabled="disabled" :class="['btn', `btn-${variant}`, size && `btn-${size}`]">
    <AppIcon v-if="icon" :name="icon" :size="16" :spin="iconSpin" /><slot />
  </button>
</template>
