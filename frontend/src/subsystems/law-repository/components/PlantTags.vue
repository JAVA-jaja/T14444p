<script setup>
/* Plants linked by plantId (names come from the external plant registry). */
defineProps({ plants: { type: Array, required: true } })
</script>

<template>
  <div class="tags">
    <template v-if="plants.length"><span v-for="p in plants" :key="p.plantId" class="tag plant">{{ p.plantName || '(ไม่พบในทะเบียนพืช)' }} · {{ p.plantId }}</span></template>
    <span v-else class="muted cap">ไม่มีข้อมูลพืชที่เชื่อมโยง</span>
  </div>
</template>
