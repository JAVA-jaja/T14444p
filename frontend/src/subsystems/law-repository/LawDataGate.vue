<script setup>
/* Parent of every page of ระบบคลังกฎหมายและมาตรฐาน: loads the shared law data once per sign-in
   (moved here from App.vue so the platform shell does not depend on this subsystem). */
import { useRoute } from 'vue-router'
import StateBlock from '@/shared/ui/StateBlock.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import LawDetailDialog from '@/subsystems/law-repository/components/LawDetailDialog.vue'
import { useLawData } from '@/subsystems/law-repository/composables/useLawData'
import { repo, loadAll } from '@/subsystems/law-repository/store/repository'

const route = useRoute()
useLawData()
</script>

<template>
  <StateBlock v-if="!repo.loaded && repo.error" kind="error" title="โหลดข้อมูลไม่สำเร็จ" message="ไม่สามารถเชื่อมต่อระบบได้ในขณะนี้ กรุณาลองใหม่อีกครั้ง">
    <BaseButton icon="refresh" @click="loadAll">ลองใหม่อีกครั้ง</BaseButton>
  </StateBlock>
  <StateBlock v-else-if="!repo.loaded" kind="loading" title="กำลังโหลดข้อมูล…" message="กรุณารอสักครู่" />
  <RouterView v-else :key="route.name" />
  <LawDetailDialog />
</template>
