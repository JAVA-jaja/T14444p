<script setup>
import { ref } from 'vue'
import { Eye, EyeOff, Leaf, LoaderCircle } from 'lucide-vue-next'

const username = ref('')
const password = ref('')
const remember = ref(false)
const showPassword = ref(false)
const loading = ref(false)
const error = ref('')

async function signIn() {
  error.value = ''
  if (!username.value.trim() || !password.value) {
    error.value = 'กรุณากรอกชื่อผู้ใช้และรหัสผ่าน'
    return
  }
  loading.value = true
  try {
    const response = await fetch(`${import.meta.env.VITE_API_URL || 'http://localhost:8080'}/api/auth/login`, {
      method: 'POST', headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ username: username.value.trim(), password: password.value, remember: remember.value }),
    })
    const result = await response.json()
    if (!response.ok) throw new Error(result.message || 'ชื่อผู้ใช้หรือรหัสผ่านไม่ถูกต้อง')
    sessionStorage.setItem('plant-rights-token', result.token)
    error.value = 'เข้าสู่ระบบสำเร็จ'
  } catch (e) {
    error.value = e.message === 'Failed to fetch' ? 'ไม่สามารถเชื่อมต่อระบบได้ กรุณาลองใหม่อีกครั้ง' : e.message
  } finally { loading.value = false }
}
</script>

<template>
  <div class="page-shell">
    <header class="topbar">
      <a class="brand" href="#" aria-label="หน้าแรก">
        <span class="brand-mark"><Leaf :size="25" :stroke-width="2" /></span>
        <span class="brand-copy"><strong>แพลตฟอร์มสารสนเทศสิทธิพันธุ์พืช</strong><small>ระบบงาน 10 ระบบในแพลตฟอร์มเดียว</small></span>
      </a>
      <nav><a href="#help">คู่มือการใช้งาน</a><a href="mailto:support@example.com">ติดต่อเจ้าหน้าที่</a></nav>
    </header>

    <main class="main-content">
      <section class="login-wrap" aria-labelledby="login-title">
        <article class="login-card">
          <div class="card-heading">
            <p>ยินดีต้อนรับ</p><h1 id="login-title">เข้าสู่ระบบ</h1>
            <span>แพลตฟอร์มสารสนเทศสิทธิพันธุ์พืช</span>
          </div>
          <form class="login-form" @submit.prevent="signIn">
            <label for="username">ชื่อผู้ใช้หรืออีเมล</label>
            <input id="username" v-model="username" autocomplete="username" placeholder="กรอกชื่อผู้ใช้หรืออีเมล" />

            <label for="password" class="password-label">รหัสผ่าน</label>
            <div class="password-field">
              <input id="password" v-model="password" :type="showPassword ? 'text' : 'password'" autocomplete="current-password" placeholder="กรอกรหัสผ่าน" />
              <button class="icon-button" type="button" :aria-label="showPassword ? 'ซ่อนรหัสผ่าน' : 'แสดงรหัสผ่าน'" @click="showPassword = !showPassword">
                <EyeOff v-if="showPassword" :size="21" /><Eye v-else :size="21" />
              </button>
            </div>
            <div class="form-options">
              <label class="remember"><input v-model="remember" type="checkbox" /><span>จดจำการเข้าสู่ระบบ</span></label>
              <a href="mailto:support@example.com?subject=ขอตั้งรหัสผ่านใหม่">ลืมรหัสผ่าน?</a>
            </div>
            <p v-if="error" class="feedback" :class="{ success: error === 'เข้าสู่ระบบสำเร็จ' }" role="status">{{ error }}</p>
            <button class="submit-button" type="submit" :disabled="loading">
              <LoaderCircle v-if="loading" class="spinner" :size="18" />{{ loading ? 'กำลังเข้าสู่ระบบ…' : 'เข้าสู่ระบบ' }}
            </button>
            <div class="divider"><span>หรือ</span></div>
            <button class="google-button" type="button" @click="error = 'การเข้าสู่ระบบด้วย Google ยังไม่ได้เปิดใช้งาน'">
              <span class="google-g">G</span><span>เข้าสู่ระบบด้วย Google</span>
            </button>
            <p class="register">ยังไม่มีบัญชีผู้ใช้? <a href="mailto:support@example.com?subject=สมัครบัญชีผู้ใช้">ลงทะเบียน</a></p>
          </form>
        </article>
        <p id="help" class="help-text">พบปัญหาในการเข้าสู่ระบบ? <a href="mailto:support@example.com">ติดต่อเจ้าหน้าที่</a></p>
      </section>
    </main>
  </div>
</template>
