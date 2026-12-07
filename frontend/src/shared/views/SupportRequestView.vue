<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowLeft, CircleCheck, Leaf, LoaderCircle } from 'lucide-vue-next'
import { PLATFORM_NAME, PLATFORM_SUB } from '@/shared/config/platform'
import { http } from '@/shared/services/http'

const router = useRouter()
const form = reactive({ name: '', email: '', category: '', details: '' })
const loading = ref(false)
const error = ref('')
const submitted = ref(null)
const categories = [
  ['login', 'เข้าสู่ระบบหรือบัญชีผู้ใช้'],
  ['access', 'บทบาทหรือสิทธิ์การใช้งาน'],
  ['plant-data', 'ข้อมูลพืชหรือข้อกำหนด'],
  ['system', 'การใช้งานระบบหรือปัญหาทางเทคนิค'],
  ['other', 'อื่น ๆ']
]

async function submit () {
  error.value = ''
  loading.value = true
  try {
    submitted.value = await http.post('/support-requests', { ...form }, { skipAuth: true })
  } catch (cause) {
    error.value = cause.message || 'ส่งรายงานไม่สำเร็จ กรุณาลองอีกครั้ง'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="support-shell">
    <header class="support-topbar">
      <RouterLink class="brand" :to="{ name: 'login' }">
        <span class="brand-mark"><Leaf :size="24" /></span>
        <span><strong>{{ PLATFORM_NAME }}</strong><small>{{ PLATFORM_SUB }}</small></span>
      </RouterLink>
      <RouterLink class="back-link" :to="{ name: 'login' }"><ArrowLeft :size="17" /> กลับหน้าเข้าสู่ระบบ</RouterLink>
    </header>

    <main class="support-main">
      <section v-if="submitted" class="support-card success-card" role="status">
        <CircleCheck class="success-icon" :size="48" />
        <h1>ส่งรายงานให้เจ้าหน้าที่แล้ว</h1>
        <p>แอดมินจะตรวจสอบรายการและดำเนินการต่อ</p>
        <p class="ticket">เลขที่รายการ: <strong>{{ submitted.id }}</strong></p>
        <button class="primary-button" type="button" @click="router.replace({ name: 'login' })">กลับหน้าเข้าสู่ระบบ</button>
      </section>

      <section v-else class="support-card">
        <p class="eyebrow">ศูนย์ช่วยเหลือ</p>
        <h1>แจ้งปัญหาการใช้งาน</h1>
        <p class="intro">เลือกปัญหาที่พบและอธิบายรายละเอียด รายงานจะถูกส่งไปยังระบบจัดการผู้ใช้งานเพื่อให้แอดมินตรวจสอบ</p>
        <form class="support-form" @submit.prevent="submit">
          <label class="field"><span>ชื่อผู้ติดต่อ *</span><input v-model.trim="form.name" required maxlength="120" autocomplete="name" placeholder="ชื่อและนามสกุล" /></label>
          <label class="field"><span>อีเมลสำหรับติดต่อกลับ *</span><input v-model.trim="form.email" required type="email" maxlength="254" autocomplete="email" placeholder="name@example.com" /></label>
          <label class="field"><span>ปัญหาที่พบ *</span><select v-model="form.category" required><option disabled value="">เลือกประเภทปัญหา</option><option v-for="([value, label]) in categories" :key="value" :value="value">{{ label }}</option></select></label>
          <label class="field"><span>รายละเอียด *</span><textarea v-model.trim="form.details" required minlength="10" maxlength="3000" rows="6" placeholder="บอกขั้นตอนที่ทำและสิ่งที่เกิดขึ้น เพื่อให้เจ้าหน้าที่ตรวจสอบได้เร็วขึ้น" /></label>
          <p v-if="error" class="error-message" role="alert">{{ error }}</p>
          <button class="primary-button" type="submit" :disabled="loading">
            <LoaderCircle v-if="loading" class="spinner" :size="18" />{{ loading ? 'กำลังส่ง…' : 'ส่งรายงานให้แอดมินตรวจสอบ' }}
          </button>
        </form>
      </section>
    </main>
  </div>
</template>

<style scoped>
.support-shell{min-height:100vh;background:#f7f8f3;color:#12364a;font-family:Sarabun,'Leelawadee UI',Tahoma,sans-serif}.support-topbar{height:72px;background:#fff;display:flex;align-items:center;justify-content:space-between;padding:0 max(24px,calc((100vw - 1120px)/2));border-bottom:1px solid #e9e4d6}.brand{display:flex;align-items:center;gap:12px;color:inherit;text-decoration:none}.brand-mark{width:44px;height:44px;display:grid;place-items:center;background:#b4bd5b;border-radius:12px;color:#263813}.brand strong,.brand small{display:block}.brand small{font-size:12px;color:#68777c}.back-link{display:flex;align-items:center;gap:7px;color:#35566a;text-decoration:none}.support-main{width:min(680px,calc(100% - 32px));margin:54px auto;padding-bottom:54px}.support-card{background:#fff;border:1px solid #e5dcc0;border-radius:16px;padding:36px;box-shadow:0 2px 8px #172c1908}.eyebrow{margin:0 0 4px;color:#71803b;font-size:14px;font-weight:700}.support-card h1{margin:0;font-size:30px}.intro{color:#596d78;line-height:1.7;margin:8px 0 24px}.support-form{display:grid;gap:18px}.field{display:grid;gap:7px;font-weight:600}.field input,.field select,.field textarea{width:100%;border:1px solid #cfc5a7;border-radius:9px;padding:11px 13px;background:#fff;color:#12364a;font:inherit;font-weight:400}.field textarea{resize:vertical}.field :focus{outline:3px solid #b4bd5b44;border-color:#8e9a3d}.primary-button{min-height:48px;border:0;border-radius:9px;padding:10px 18px;background:#b4bd5b;color:#12364a;font:inherit;font-weight:700;cursor:pointer}.primary-button:disabled{opacity:.65;cursor:wait}.error-message{margin:0;color:#a43b32}.spinner{vertical-align:middle;margin-right:8px;animation:spin 1s linear infinite}.success-card{text-align:center;padding:50px 36px}.success-icon{color:#568451}.success-card h1{margin-top:14px}.success-card p{color:#596d78}.ticket{padding:12px;background:#f7f8f3;border-radius:8px}.success-card .primary-button{margin-top:10px}@keyframes spin{to{transform:rotate(360deg)}}@media(max-width:600px){.support-topbar{padding:0 16px}.brand strong{font-size:13px}.brand small{font-size:10px}.back-link{font-size:13px}.support-main{margin:28px auto}.support-card{padding:25px 20px}.support-card h1{font-size:25px}}
</style>
