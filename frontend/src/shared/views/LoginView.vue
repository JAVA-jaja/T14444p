<script setup>
/* หน้าเข้าสู่ระบบ — the team's original login page (frontend/src/App.vue of the team repo), moved to /login.
   Markup and styles are kept; the only changes: Sarabun font (agreed), styles scoped to this page,
   sign-in goes through the shared session (src/shared/auth/session.js) and then opens the page that was asked for. */
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Eye, EyeOff, Leaf, LoaderCircle } from 'lucide-vue-next'
import { PLATFORM_NAME, PLATFORM_SUB } from '@/shared/config/platform'
import { signIn, TEST_ACCOUNTS } from '@/shared/auth/session'
import { DEMO_LOGIN_ENABLED } from '@/shared/services/http'

const route = useRoute()
const router = useRouter()
const username = ref('')
const password = ref('')
const remember = ref(false)
const showPassword = ref(false)
const loading = ref(false)
const error = ref('')
const success = ref('')
const isDevelopment = import.meta.env.DEV
/* How long the original success message stays before the next page opens. */
const SUCCESS_DELAY_MS = 1000

/* Same browser-tab title as the original login page. */
onMounted(() => {
  document.title = `เข้าสู่ระบบ | ${PLATFORM_NAME}`
  if (route.query.oauthError) error.value = 'เข้าสู่ระบบด้วย Google ไม่สำเร็จ กรุณาลองใหม่อีกครั้ง'
})
onBeforeUnmount(() => { document.title = PLATFORM_NAME })

async function submit () {
  error.value = ''
  success.value = ''
  if (!username.value.trim() || !password.value) {
    error.value = 'กรุณากรอกชื่อผู้ใช้และรหัสผ่าน'
    return
  }
  loading.value = true
  try {
    await signIn({ username: username.value, password: password.value, remember: remember.value })
    /* Same as the original login page: show "เข้าสู่ระบบสำเร็จ" in green, then open the page that was asked for. */
    loading.value = false
    success.value = 'เข้าสู่ระบบสำเร็จ'
    await new Promise(resolve => setTimeout(resolve, SUCCESS_DELAY_MS))
    router.replace(route.query.redirect ? String(route.query.redirect) : '/')
  } catch (e) {
    error.value = e.status === 0 || e.message === 'Failed to fetch' ? 'ไม่สามารถเชื่อมต่อระบบได้ กรุณาลองใหม่อีกครั้ง' : (e.message || 'ชื่อผู้ใช้หรือรหัสผ่านไม่ถูกต้อง')
  } finally { loading.value = false }
}

function fillTestAccount (account) {
  username.value = account.email
  password.value = account.password
  error.value = ''
}

function startGoogleLogin () {
  if (route.query.redirect) sessionStorage.setItem('google-login-redirect', String(route.query.redirect))
  const url = import.meta.env.VITE_GOOGLE_OAUTH_LOGIN_URL || 'http://localhost:8080/oauth2/authorization/google'
  window.location.assign(url)
}
</script>

<template>
  <div class="page-shell">
    <header class="topbar">
      <a class="brand" href="#" aria-label="หน้าแรก">
        <span class="brand-mark"><Leaf :size="25" :stroke-width="2" /></span>
        <span class="brand-copy"><strong>{{ PLATFORM_NAME }}</strong><small>{{ PLATFORM_SUB }}</small></span>
      </a>
      <nav><a href="#help">คู่มือการใช้งาน</a><RouterLink :to="{ name: 'support.request' }">ติดต่อเจ้าหน้าที่</RouterLink></nav>
    </header>

    <main class="main-content">
      <section class="login-wrap" aria-labelledby="login-title">
        <article class="login-card">
          <div class="card-heading">
            <p>ยินดีต้อนรับ</p><h1 id="login-title">เข้าสู่ระบบ</h1>
            <span>{{ PLATFORM_NAME }}</span>
          </div>
          <form class="login-form" novalidate @submit.prevent="submit">
            <p v-if="DEMO_LOGIN_ENABLED" class="demo-hint" role="note">
              โหมดสาธิต: ใช้บัญชีทดสอบด้านล่าง หรือชื่อผู้ใช้ <b>admin</b>, <b>verifier</b>, <b>farmer</b>, <b>public</b> ได้
            </p>
            <div v-if="isDevelopment" class="test-accounts" role="group" aria-label="บัญชีทดสอบ 4 บทบาท">
              <p class="test-accounts-title">บัญชีทดสอบสำหรับ 4 บทบาท (ใช้ในเครื่องพัฒนาเท่านั้น)</p>
              <button v-for="account in TEST_ACCOUNTS" :key="account.email" class="test-account" type="button" @click="fillTestAccount(account)">
                <span><b>{{ account.roleLabel }}</b><small>{{ account.email }}</small></span><code>{{ account.password }}</code>
              </button>
            </div>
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
            <p v-if="error" class="feedback" role="alert">{{ error }}</p>
            <p v-else-if="success" class="feedback success" role="status">{{ success }}</p>
            <button class="submit-button" type="submit" :disabled="loading || !!success">
              <LoaderCircle v-if="loading" class="spinner" :size="18" />{{ loading ? 'กำลังเข้าสู่ระบบ…' : 'เข้าสู่ระบบ' }}
            </button>
            <div class="divider"><span>หรือ</span></div>
            <button class="google-button" type="button" @click="startGoogleLogin">
              <span class="google-g">G</span><span>เข้าสู่ระบบด้วย Google</span>
            </button>
            <p class="register">ยังไม่มีบัญชีผู้ใช้? <RouterLink :to="{ name: 'users.register' }">ลงทะเบียน</RouterLink></p>
          </form>
        </article>
        <p id="help" class="help-text">พบปัญหาในการเข้าสู่ระบบ? <RouterLink :to="{ name: 'support.request' }">ติดต่อเจ้าหน้าที่</RouterLink></p>
      </section>
    </main>
  </div>
</template>

<style scoped>
/* From the team's style.css. Its global rules (:root / body / *) now apply to this page only, via .page-shell;
   the Sarabun font itself is loaded once in index.html. */
.page-shell{min-height:100vh;display:flex;flex-direction:column;font-family:'Sarabun','Leelawadee UI',Tahoma,sans-serif;color:#12364a;background:#f7f8f3;font-weight:400;min-width:320px;line-height:normal}
.page-shell *{box-sizing:border-box}
.topbar{height:71px;background:#fff;display:flex;align-items:center;justify-content:space-between;padding:0 24px 0 40px}
.brand{display:flex;align-items:center;gap:15px;color:inherit;text-decoration:none}
.brand-mark{height:48px;width:48px;display:grid;place-items:center;background:#b4bd5b;color:#263813;border-radius:13px}
.brand-copy{display:flex;flex-direction:column;line-height:1.45}
.brand-copy strong{font-size:16px;font-weight:700;color:#303631}
.brand-copy small{font-size:13px;color:#70766f}
.topbar nav{display:flex;gap:32px}
.topbar nav a,.help-text,.form-options a{color:#506575;text-decoration:none}
.topbar nav a:hover,.help-text a:hover,.form-options a:hover{text-decoration:underline}
.main-content{flex:1;display:flex;align-items:flex-start;justify-content:center;padding:80px 20px 64px}
.login-wrap{width:min(620px,100%)}
.login-card{overflow:hidden;background:#fff;border:1px solid #e5dcc0;border-radius:16px;box-shadow:0 1px 2px #172c1908}
.card-heading{height:203px;padding:37px 40px;background:#fff5d1}
.card-heading p{margin:0 0 4px;color:#506575;font-size:16px}
.card-heading h1{margin:0 0 3px;font-size:34px;line-height:1.45;font-weight:700;letter-spacing:-.5px;color:#12364a}
.card-heading span{font-size:19px}
.login-form{padding:36px 40px 38px}
.login-form>label{display:block;margin-bottom:7px;font-size:16px;font-weight:500}
.login-form>input,.password-field{width:100%;height:55px;border:1px solid #cfc5a7;border-radius:11px;background:#fff}
.login-form>input,.password-field input{font:inherit;font-size:15px;color:#12364a;padding:0 15px;outline:none}
.login-form>input:focus,.password-field:focus-within{border-color:#8e9a3d;box-shadow:0 0 0 3px #b4bd5b30}
.login-form input::placeholder{color:#81909a}
.password-label{margin-top:18px}
.password-field{display:flex;align-items:center}
.password-field input{flex:1;min-width:0;border:0;background:transparent;height:100%}
.icon-button{height:42px;width:46px;margin-right:4px;border:0;background:transparent;color:#12364a;display:grid;place-items:center;cursor:pointer}
.form-options{display:flex;align-items:center;justify-content:space-between;margin:25px 0 30px;font-size:15px}
.remember{display:flex;align-items:center;gap:10px;cursor:pointer}
.remember input{width:25px;height:25px;margin:0;accent-color:#aab54e}
.form-options a{font-weight:500}
.submit-button,.google-button{height:57px;width:100%;border-radius:11px;font:inherit;font-weight:600;font-size:16px;cursor:pointer}
.submit-button{border:0;background:#b4bd5b;color:#12364a}
.submit-button:hover{background:#a7b04e}
.submit-button:disabled{opacity:.7;cursor:wait}
.spinner{vertical-align:middle;margin-right:8px;animation:login-spin 1s linear infinite}
@keyframes login-spin{to{transform:rotate(360deg)}}
.divider{display:flex;align-items:center;gap:20px;margin:28px 0;color:#536975}
.divider:before,.divider:after{content:'';height:1px;background:#e3dac2;flex:1}
.google-button{position:relative;border:1px solid #12364a;background:#fff;color:#12364a}
.google-button:hover{background:#f8faf9}
.google-g{position:absolute;left:20px;top:50%;transform:translateY(-50%);font:bold 20px Arial,sans-serif;background:conic-gradient(from -45deg,#4285f4 0 25%,#34a853 25% 50%,#fbbc05 50% 75%,#ea4335 75%);background-clip:text;-webkit-background-clip:text;color:transparent}
.register{text-align:center;margin:28px 0 0;font-size:15px;color:#536975}
.register a,.help-text a{color:#12364a;font-weight:600;text-decoration:none;margin-left:7px}
.help-text{text-align:center;font-size:15px;margin:26px 0 0}
.feedback{font-size:14px;color:#a43b32;margin:-18px 0 16px}
.feedback.success{color:#3b713e}
.demo-hint{margin:0 0 20px;padding:10px 12px;border-radius:10px;background:#fff3d6;color:#8a5a00;font-size:14px;line-height:1.5}
.test-accounts{display:flex;flex-direction:column;gap:6px;margin:0 0 20px;padding:10px 12px;border:1px solid #e5dcc0;border-radius:10px;background:#fff}
.test-accounts-title{font-size:13px;font-weight:700;color:#506575}
.test-account{display:flex;align-items:center;justify-content:space-between;gap:8px;padding:7px 8px;border:1px solid #eee9dc;border-radius:7px;background:#fff;text-align:left;cursor:pointer;color:#12364a}
.test-account:hover{background:#f7f8f3;border-color:#b4bd5b}
.test-account span{display:flex;flex-direction:column;min-width:0}
.test-account b{font-size:13px}.test-account small{font-size:12px;color:#70766f}.test-account code{font-family:ui-monospace,Consolas,monospace;font-size:11px;white-space:nowrap;color:#4e5a17}
@media(max-width:600px){
  .topbar{padding:0 16px;height:68px}
  .brand{gap:10px}
  .brand-mark{width:42px;height:42px}
  .brand-copy strong{font-size:13px}
  .brand-copy small{font-size:11px}
  .topbar nav{gap:12px}
  .topbar nav a{font-size:12px}
  .main-content{padding:38px 14px}
  .card-heading{height:auto;padding:27px 25px}
  .card-heading h1{font-size:30px}
  .card-heading span{font-size:16px}
  .login-form{padding:28px 24px 30px}
  .form-options{font-size:13px}
  .remember{gap:8px}
  .help-text{font-size:13px}
}
</style>
