<script setup>
/* 403 Forbidden — shown by the route guard when the signed-in role lacks the page's permission
   (menu click, link, or a URL typed directly). Replaces the former DeniedView. */
import { computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import StateBlock from '@/shared/ui/StateBlock.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import { useSession } from '@/shared/auth/session'
import { breadcrumbs } from '@/shared/composables/useLayout'
import { useShell } from '@/shared/layout/useShell'
import { SUBSYSTEMS } from '@/shared/config/platform'

const { user } = useSession()
const route = useRoute()
const { registry, activeSubsystem, groupsOf, homeLinkOf } = useShell()
onMounted(() => { breadcrumbs.value = [{ label: 'ไม่มีสิทธิ์เข้าถึง (403)' }] })

/* Home of the refused subsystem if the role may use it, otherwise the default subsystem. */
const backTo = computed(() => {
  const i = groupsOf(activeSubsystem.value).length ? activeSubsystem.value : registry.defaultIndex
  return { to: homeLinkOf(i), label: SUBSYSTEMS[i]?.name ? SUBSYSTEMS[i].name : 'แพลตฟอร์ม' }
})
const refusedSystem = computed(() => SUBSYSTEMS[activeSubsystem.value]?.name || 'แพลตฟอร์ม')
</script>

<template>
  <StateBlock kind="lock" title="คุณไม่มีสิทธิ์เข้าถึงหน้านี้"
              :message="`403 Forbidden · บทบาท “${user.roleLabel}” ไม่มีสิทธิ์ใช้งานส่วนนี้ของ${refusedSystem} สิทธิ์การใช้งานกำหนดโดยแพลตฟอร์มหลัก`">
    <BaseButton :to="backTo.to" icon="home">กลับหน้าหลัก{{ backTo.label }}</BaseButton>
  </StateBlock>
  <p v-if="route.query.from" class="cap t2" style="text-align:center">หน้าที่ขอเปิด: <code>{{ route.query.from }}</code></p>
</template>
