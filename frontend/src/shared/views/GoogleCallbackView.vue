<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { completeGoogleSignIn } from '@/shared/auth/session'
import { http } from '@/shared/services/http'

const router = useRouter()
const error = ref('')

onMounted(async () => {
  try {
    const account = await http.get('/auth/google/session')
    completeGoogleSignIn(account)
    sessionStorage.removeItem('google-login-redirect')
    await router.replace({ name: 'plant.home' })
  } catch (cause) {
    error.value = cause.message || 'ไม่สามารถตรวจสอบเซสชัน Google ได้'
    sessionStorage.removeItem('google-login-redirect')
    await router.replace({ name: 'login', query: { oauthError: 'true' } })
  }
})
</script>

<template>
  <main class="callback" role="status">
    <p>{{ error || 'กำลังยืนยันการเข้าสู่ระบบด้วย Google…' }}</p>
  </main>
</template>

<style scoped>
.callback{min-height:100vh;display:grid;place-items:center;padding:24px;color:#12364a;font:16px Sarabun,'Leelawadee UI',Tahoma,sans-serif}
</style>
