<script setup>
/* Prototype-only tools: switch the role and simulate failures. Hidden with the backend, where they do nothing.
   The role switch works in demo sign-in only: with a real login the backend decides the role. */
import { useRoute } from 'vue-router'
import AppIcon from '@/shared/ui/AppIcon.vue'
import { DEMO_USERS, useSession } from '@/shared/auth/session'
import { canOpen, FORBIDDEN } from '@/shared/auth/guard'
import { USE_MOCK } from '@/shared/services/http'
import { layout } from '@/shared/composables/useLayout'
import { toast } from '@/shared/composables/useFeedback'

const { state, setRole, canSwitchRole } = useSession()
const route = useRoute()
const changeRole = e => {
  setRole(e.target.value)
  const ok = route.name !== FORBIDDEN && canOpen(route)
  toast('info', 'สลับบทบาทแล้ว', `กำลังดูในฐานะ${DEMO_USERS[state.role].roleLabel}${ok ? '' : ' — หน้าที่เปิดอยู่ไม่อยู่ในสิทธิ์ของบทบาทนี้'}`)
}
</script>

<template>
  <details v-if="USE_MOCK || canSwitchRole" class="simbox" :open="layout.toolsOpen" @toggle="layout.toolsOpen = $event.target.open">
    <summary>เครื่องมือของต้นแบบ <AppIcon name="chevron-down" :size="16" class="chev" /></summary>
    <div class="sim-body">
      <label v-if="canSwitchRole" for="role" style="display:block">มุมมองตามบทบาท
        <select id="role" class="select" style="min-height:36px;padding:6px 8px;font-size:13px;margin-top:4px" :value="state.role" @change="changeRole">
          <option v-for="(u, k) in DEMO_USERS" :key="k" :value="k">{{ u.roleLabel }}</option>
        </select>
      </label>
      <label><input v-model="state.simulate.searchError" type="checkbox">จำลองการค้นหาล้มเหลว</label>
      <label><input v-model="state.simulate.saveError" type="checkbox">จำลองการบันทึกล้มเหลว</label>
      <span>ในระบบจริง ตัวตนและสิทธิ์มาจากระบบจัดการผู้ใช้งานและสิทธิ์เข้าถึง</span>
    </div>
  </details>
</template>
