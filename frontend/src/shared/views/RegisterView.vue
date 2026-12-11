<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Eye, EyeOff, Leaf, LoaderCircle } from 'lucide-vue-next'
import { PLATFORM_NAME, PLATFORM_SUB } from '@/shared/config/platform'
import { registerLocalAccount, ROLE_OPTIONS } from '@/subsystems/users/service'
import { signIn } from '@/shared/auth/session'
import { USE_MOCK } from '@/shared/services/http'

const router = useRouter()
const name = ref('')
const email = ref('')
const role = ref('Public')
const password = ref('')
const confirmPassword = ref('')
const showPassword = ref(false)
const showConfirmPassword = ref(false)
const loading = ref(false)
const error = ref('')
const success = ref('')

const selfServiceRoles = ['Public', 'Farmer'].map(roleValue => ROLE_OPTIONS.find(option => option.value === roleValue))

onMounted(() => { document.title = `สมัครบัญชีผู้ใช้ | ${PLATFORM_NAME}` })
onBeforeUnmount(() => { document.title = PLATFORM_NAME })

async function submit () {
  error.value = ''
  success.value = ''
  const normalizedEmail = email.value.trim().toLowerCase()
  if (!name.value.trim() || !/^\S+@\S+\.\S+$/.test(normalizedEmail)) {
    error.value = 'กรุณากรอกชื่อและอีเมลให้ถูกต้อง'
    return
  }
  if (password.value.length < 8) {
    error.value = 'รหัสผ่านต้องมีอย่างน้อย 8 ตัวอักษร'
    return
  }
  if (password.value !== confirmPassword.value) {
    error.value = 'รหัสผ่านและการยืนยันรหัสผ่านไม่ตรงกัน'
    return
  }
  if (!USE_MOCK) {
    error.value = 'ระบบสมัครบัญชียังไม่เชื่อมต่อบริการ backend กรุณาติดต่อผู้ดูแลระบบ'
    return
  }

  loading.value = true
  try {
    const account = registerLocalAccount({ name: name.value, email: normalizedEmail, password: password.value, role: role.value })
    await signIn({ username: account.email, password: account.password, remember: true })
    success.value = 'สมัครบัญชีสำเร็จ กำลังเข้าสู่ระบบ'
    await new Promise(resolve => setTimeout(resolve, 700))
    router.replace({ name: 'users.profile' })
  } catch (e) {
    error.value = e.message || 'ไม่สามารถสร้างบัญชีได้ กรุณาลองใหม่อีกครั้ง'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="page-shell">
    <header class="topbar">
      <RouterLink class="brand" :to="{ name: 'login' }" aria-label="กลับไปหน้าเข้าสู่ระบบ">
        <span class="brand-mark"><Leaf :size="25" :stroke-width="2" /></span>
        <span class="brand-copy"><strong>{{ PLATFORM_NAME }}</strong><small>{{ PLATFORM_SUB }}</small></span>
      </RouterLink>
      <nav><a href="#help">คู่มือการใช้งาน</a><a href="mailto:support@example.com">ติดต่อเจ้าหน้าที่</a></nav>
    </header>

    <main class="main-content">
      <section class="register-wrap" aria-labelledby="register-title">
        <article class="register-card">
          <div class="card-heading">
            <p>เริ่มต้นใช้งาน</p><h1 id="register-title">สมัครบัญชีใหม่</h1>
            <span>{{ PLATFORM_NAME }}</span>
          </div>
          <form class="register-form" novalidate @submit.prevent="submit">
            <p class="signup-note" role="note">สมัครแล้วเข้าใช้งานได้ทันที ไม่ต้องยืนยันผ่านอีเมล</p>

            <label for="full-name">ชื่อและนามสกุล</label>
            <input id="full-name" v-model="name" autocomplete="name" maxlength="120" placeholder="กรอกชื่อและนามสกุล" />

            <label for="signup-email" class="field-label">อีเมลสำหรับเข้าสู่ระบบ</label>
            <input id="signup-email" v-model="email" type="email" autocomplete="email" maxlength="254" placeholder="name@example.com" />

            <label for="signup-role" class="field-label">บทบาทบัญชี</label>
            <select id="signup-role" v-model="role" class="role-select">
              <option v-for="item in selfServiceRoles" :key="item.value" :value="item.value">{{ item.label }}</option>
            </select>
            <p class="role-hint">บัญชีผู้ตรวจสอบข้อมูลและผู้ดูแลระบบกำหนดโดยผู้ดูแลระบบ</p>

            <label for="signup-password" class="field-label">รหัสผ่าน</label>
            <div class="password-field">
              <input id="signup-password" v-model="password" :type="showPassword ? 'text' : 'password'" autocomplete="new-password" minlength="8" placeholder="อย่างน้อย 8 ตัวอักษร" />
              <button class="icon-button" type="button" :aria-label="showPassword ? 'ซ่อนรหัสผ่าน' : 'แสดงรหัสผ่าน'" @click="showPassword = !showPassword">
                <EyeOff v-if="showPassword" :size="21" /><Eye v-else :size="21" />
              </button>
            </div>

            <label for="confirm-password" class="field-label">ยืนยันรหัสผ่าน</label>
            <div class="password-field">
              <input id="confirm-password" v-model="confirmPassword" :type="showConfirmPassword ? 'text' : 'password'" autocomplete="new-password" minlength="8" placeholder="กรอกรหัสผ่านอีกครั้ง" />
              <button class="icon-button" type="button" :aria-label="showConfirmPassword ? 'ซ่อนรหัสผ่าน' : 'แสดงรหัสผ่าน'" @click="showConfirmPassword = !showConfirmPassword">
                <EyeOff v-if="showConfirmPassword" :size="21" /><Eye v-else :size="21" />
              </button>
            </div>

            <p v-if="error" class="feedback" role="alert">{{ error }}</p>
            <p v-else-if="success" class="feedback success" role="status">{{ success }}</p>
            <button class="submit-button" type="submit" :disabled="loading || !!success">
              <LoaderCircle v-if="loading" class="spinner" :size="18" />{{ loading ? 'กำลังสร้างบัญชี…' : 'สมัครบัญชี' }}
            </button>
            <p class="sign-in-link">มีบัญชีผู้ใช้แล้ว? <RouterLink :to="{ name: 'login' }">เข้าสู่ระบบ</RouterLink></p>
          </form>
        </article>
        <p id="help" class="help-text">พบปัญหาในการสมัครบัญชี? <a href="mailto:support@example.com">ติดต่อเจ้าหน้าที่</a></p>
      </section>
    </main>
  </div>
</template>

<style scoped>
.page-shell{min-height:100vh;display:flex;flex-direction:column;font-family:'Sarabun','Leelawadee UI',Tahoma,sans-serif;color:#12364a;background:#f7f8f3;font-weight:400;min-width:320px;line-height:normal}
.page-shell *{box-sizing:border-box}
.topbar{height:71px;background:#fff;display:flex;align-items:center;justify-content:space-between;padding:0 24px 0 40px}
.brand{display:flex;align-items:center;gap:15px;color:inherit;text-decoration:none}
.brand-mark{height:48px;width:48px;display:grid;place-items:center;background:#b4bd5b;color:#263813;border-radius:13px}
.brand-copy{display:flex;flex-direction:column;line-height:1.45}.brand-copy strong{font-size:16px;font-weight:700;color:#303631}.brand-copy small{font-size:13px;color:#70766f}
.topbar nav{display:flex;gap:32px}.topbar nav a,.help-text{color:#506575;text-decoration:none}.topbar nav a:hover,.help-text a:hover{text-decoration:underline}
.main-content{flex:1;display:flex;align-items:flex-start;justify-content:center;padding:42px 20px 56px}
.register-wrap{width:min(620px,100%)}.register-card{overflow:hidden;background:#fff;border:1px solid #e5dcc0;border-radius:16px;box-shadow:0 1px 2px #172c1908}
.card-heading{min-height:165px;padding:29px 40px;background:#fff5d1}.card-heading p{margin:0 0 4px;color:#506575;font-size:16px}.card-heading h1{margin:0 0 3px;font-size:32px;line-height:1.45;font-weight:700;letter-spacing:-.5px;color:#12364a}.card-heading span{font-size:18px}
.register-form{padding:28px 40px 32px}.register-form>label{display:block;margin-bottom:7px;font-size:16px;font-weight:500}.field-label{margin-top:15px}
.register-form>input,.role-select,.password-field{width:100%;height:52px;border:1px solid #cfc5a7;border-radius:11px;background:#fff}
.register-form>input,.role-select,.password-field input{font:inherit;font-size:15px;color:#12364a;padding:0 15px;outline:none}
.register-form>input:focus,.role-select:focus,.password-field:focus-within{border-color:#8e9a3d;box-shadow:0 0 0 3px #b4bd5b30}
.register-form input::placeholder{color:#81909a}.role-select{appearance:auto}.role-hint{font-size:12px;color:#70766f;margin-top:4px}
.signup-note{margin-bottom:18px;padding:9px 12px;border-radius:9px;background:#f2f4e1;color:#4e5a17;font-size:14px}
.password-field{display:flex;align-items:center}.password-field input{flex:1;min-width:0;border:0;background:transparent;height:100%}
.icon-button{height:42px;width:46px;margin-right:4px;border:0;background:transparent;color:#12364a;display:grid;place-items:center;cursor:pointer}
.submit-button{height:55px;width:100%;margin-top:22px;border:0;border-radius:11px;background:#b4bd5b;color:#12364a;font:inherit;font-weight:600;font-size:16px;cursor:pointer}.submit-button:hover{background:#a7b04e}.submit-button:disabled{opacity:.7;cursor:wait}
.spinner{vertical-align:middle;margin-right:8px;animation:register-spin 1s linear infinite}@keyframes register-spin{to{transform:rotate(360deg)}}
.feedback{font-size:14px;color:#a43b32;margin:14px 0 -8px}.feedback.success{color:#3b713e}
.sign-in-link{text-align:center;margin:23px 0 0;font-size:15px;color:#536975}.sign-in-link a,.help-text a{color:#12364a;font-weight:600;text-decoration:none;margin-left:7px}
.help-text{text-align:center;font-size:15px;margin:22px 0 0}
@media(max-width:600px){.topbar{padding:0 16px;height:68px}.brand{gap:10px}.brand-mark{width:42px;height:42px}.brand-copy strong{font-size:13px}.brand-copy small{font-size:11px}.topbar nav{gap:12px}.topbar nav a{font-size:12px}.main-content{padding:24px 14px 38px}.card-heading{min-height:0;padding:24px 25px}.card-heading h1{font-size:29px}.card-heading span{font-size:16px}.register-form{padding:25px 24px}.help-text{font-size:13px}}
</style>
