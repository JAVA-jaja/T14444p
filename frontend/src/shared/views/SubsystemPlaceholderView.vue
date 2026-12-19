<script setup>
/* Another subsystem was picked in the sidebar. Its pages belong to that team, so nothing is invented here. */
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import { SUBSYSTEMS } from '@/shared/config/platform'

const route = useRoute()
const index = computed(() => Number(route.params.index))
const s = computed(() => SUBSYSTEMS[index.value] || SUBSYSTEMS[0])
</script>

<template>
  <div class="ph"><div><h1>{{ s.name }}</h1><p class="sub">ระบบที่ {{ index + 1 }} จาก {{ SUBSYSTEMS.length }} ในแพลตฟอร์ม</p></div></div>
  <div class="state">
    <div class="circ"><AppIcon :name="s.icon" :size="28" /></div>
    <h3>พื้นที่ทำงานของ{{ s.name }}</h3>
    <p>ทีมของระบบนี้จะแสดงหน้าและเมนูภายในของตนเองที่นี่ โดยใช้ header, sidebar และคอมโพเนนต์ชุดเดียวกันของแพลตฟอร์ม ทีมอื่นไม่ได้สร้างหน้าหรือขั้นตอนการทำงานแทนระบบนี้</p>
    <div class="actions">
      <BaseButton to="/" icon="home">กลับหน้าแรก</BaseButton>
      <BaseButton :to="{ name: 'design-system' }" variant="outline" icon="grid">ดู Design System ที่ใช้ร่วมกัน</BaseButton>
    </div>
  </div>
</template>
