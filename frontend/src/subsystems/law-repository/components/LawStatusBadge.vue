<script setup>
defineProps({ status: { type: String, required: true } })
</script>

<template>
  <span :class="['badge', status === 'ใช้บังคับ' ? 'b-ok' : status === 'ยกเลิกแล้ว' ? 'b-neu' : 'b-warn']">{{ status }}</span>
</template>
