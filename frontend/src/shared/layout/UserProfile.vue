<script setup>
/* Sidebar / User Profile (Sidebar Kit): initial, name, role. In rail mode only the initial shows. */
import { useSession } from '@/shared/auth/session'

defineProps({ rail: Boolean })
const { user } = useSession()
</script>

<template>
  <div class="sb-profile" :title="rail ? `${user.name} · ${user.roleLabel}` : null">
    <span class="avatar" aria-hidden="true">{{ user.name.charAt(0) }}</span>
    <span class="who"><b>{{ user.name }}</b><small>{{ user.roleLabel }}</small></span>
  </div>
</template>
