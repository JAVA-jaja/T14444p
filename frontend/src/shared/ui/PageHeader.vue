<script setup>
/* Page title + one-line description + primary actions.
   `crumbs` feeds the global breadcrumb bar: [{ label, to? }], the last item is this page. */
import { watchEffect } from 'vue'
import { breadcrumbs } from '@/shared/composables/useLayout'

const props = defineProps({
  title: { type: String, required: true },
  sub: { type: String, default: '' },
  crumbs: { type: Array, default: () => [] }
})
watchEffect(() => { breadcrumbs.value = props.crumbs })
</script>

<template>
  <div class="ph">
    <div>
      <h1>{{ title }}</h1>
      <p v-if="sub" class="sub">{{ sub }}</p>
    </div>
    <div v-if="$slots.actions" class="actions"><slot name="actions" /></div>
  </div>
</template>
