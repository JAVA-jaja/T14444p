<script setup>
/* Wraps content that can be printed with the browser (window.print → printer or "Save as PDF").
   The header/footer show only on paper; the platform shell and .no-print elements are hidden by print CSS. */
import { PLATFORM_NAME } from '@/shared/config/platform'
import { USE_MOCK } from '@/shared/services/http'
import { fmtDT, nowISO } from '@/shared/utils/format'

defineProps({
  system: { type: String, required: true },
  title: { type: String, required: true },
  note: { type: String, default: '' },
  demo: { type: Boolean, default: USE_MOCK } // a subsystem with its own switch passes it here
})
</script>

<template>
  <div class="print-area">
    <header class="print-only print-head">
      <div><b>{{ PLATFORM_NAME }}</b> · {{ system }}</div>
      <h1>{{ title }}</h1>
      <div class="cap">พิมพ์เมื่อ {{ fmtDT(nowISO()) }}<template v-if="demo"> · ข้อมูลสาธิต ไม่ใช่ข้อมูลจริง</template></div>
    </header>
    <slot />
    <footer v-if="note" class="print-only print-foot cap">{{ note }}</footer>
  </div>
</template>
