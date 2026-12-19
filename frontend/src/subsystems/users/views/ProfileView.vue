<script setup>
import { onMounted, ref } from 'vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import { useSession } from '@/shared/auth/session'
import { toast } from '@/shared/composables/useFeedback'
import { ROLE_OPTIONS, saveProfile, loadProfile, changePassword, USERS_USE_MOCK } from '../service'
import { saveFailed } from '@/shared/composables/useFeedback'
import { persistSession, sessionState, signIn } from '@/shared/auth/session'

const { state, user } = useSession()
const form = ref({ name: '', email: '', phone: '', address: '' })
const loading = ref(true)
const saving = ref(false)
const currentPassword = ref(''); const newPassword = ref(''); const confirmPassword = ref('')
onMounted(async () => {
  try {
    const profile = await loadProfile(state.role, state.auth.username)
    if (profile) form.value = { name: profile.name || '', email: profile.email || '', phone: profile.phone || '', address: profile.address || '' }
  } catch (error) { saveFailed(error) } finally { loading.value = false }
})
async function save () {
  if (!form.value.name.trim() || !/^\S+@\S+\.\S+$/.test(form.value.email)) return toast('err', 'ตรวจสอบข้อมูล', 'กรุณากรอกชื่อและอีเมลที่ถูกต้อง')
  saving.value = true
  try {
    const saved = await saveProfile(form.value, state.role, state.auth.username)
    if (!USERS_USE_MOCK && saved?.name) { sessionState.auth.name = saved.name; sessionState.auth.username = saved.email; persistSession() }
    toast('ok', 'บันทึกโปรไฟล์แล้ว', USERS_USE_MOCK ? 'บันทึกข้อมูลตัวอย่างเรียบร้อย' : 'บันทึกข้อมูลลง backend แล้ว')
  } catch (error) { saveFailed(error) } finally { saving.value = false }
}
async function updatePassword () {
  if (newPassword.value.length < 8) return toast('err', 'รหัสผ่านสั้นเกินไป', 'รหัสผ่านใหม่ต้องมีอย่างน้อย 8 ตัวอักษร')
  if (newPassword.value !== confirmPassword.value) return toast('err', 'รหัสผ่านไม่ตรงกัน', 'กรุณาตรวจสอบรหัสผ่านใหม่อีกครั้ง')
  if (!USERS_USE_MOCK) {
    saving.value = true
    try {
      const { email } = await loadProfile() // the account's own e-mail: the session may hold the short name "admin"
      await changePassword(currentPassword.value, newPassword.value)
      // the change signs out every device; sign this one in again
      await signIn({ username: email, password: newPassword.value, remember: state.auth.remember })
      currentPassword.value = ''; newPassword.value = ''; confirmPassword.value = ''
      toast('ok', 'เปลี่ยนรหัสผ่านแล้ว', 'อุปกรณ์อื่นที่เข้าสู่ระบบไว้ต้องเข้าใหม่')
    } catch (error) { saveFailed(error) } finally { saving.value = false }
    return
  }
  currentPassword.value = ''; newPassword.value = ''; confirmPassword.value = ''; toast('info', 'ตัวอย่างการเปลี่ยนรหัสผ่าน', 'ยังไม่ได้เชื่อมต่อบริการยืนยันตัวตนของ backend')
}
</script>

<template>
  <PageHeader title="ข้อมูลบัญชีของฉัน" :sub="`${user.roleLabel} · แก้ไขข้อมูลส่วนตัวและตั้งรหัสผ่านใหม่`" :crumbs="[{ label: 'แพลตฟอร์ม' }, { label: 'ระบบจัดการผู้ใช้งานและสิทธิ์เข้าถึง' }, { label: 'ข้อมูลบัญชีของฉัน' }]" />
  <DemoDataNotice v-if="USERS_USE_MOCK" message="การแก้ไขโปรไฟล์จัดเก็บในเครื่องนี้เพื่อสาธิต ส่วนการเปลี่ยน/กู้คืนรหัสผ่านยังไม่เชื่อม backend" />
  <section class="card"><div class="card-h"><div class="profile-avatar">{{ form.name.slice(0, 1) }}</div><div class="stack s8"><h2>{{ form.name || (loading ? 'กำลังโหลด…' : user.name) }}</h2><span class="badge b-info">{{ ROLE_OPTIONS.find(r => r.value === state.role)?.label || user.roleLabel }}</span></div></div>
    <h3>ข้อมูลส่วนตัว</h3><div class="grid2"><label class="field"><span class="lbl">ชื่อและนามสกุล *</span><input v-model="form.name" class="input" required :disabled="loading || saving" /></label><label class="field"><span class="lbl">อีเมล *</span><input v-model="form.email" class="input" type="email" required :disabled="loading || saving" /></label><label class="field"><span class="lbl">เบอร์โทรศัพท์</span><input v-model="form.phone" class="input" type="tel" :disabled="loading || saving" /></label><label class="field"><span class="lbl">จังหวัด/ที่อยู่</span><input v-model="form.address" class="input" :disabled="loading || saving" /></label></div>
    <div class="form-foot"><span class="t2 cap">บทบาทบัญชีเปลี่ยนได้โดยผู้ดูแลระบบ</span><BaseButton icon="save" :disabled="loading || saving" @click="save">{{ saving ? 'กำลังบันทึก…' : 'บันทึกข้อมูล' }}</BaseButton></div>
  </section>
  <section class="card"><div class="card-h"><div><h2>เปลี่ยนรหัสผ่าน</h2><p class="t2 cap">ตั้งรหัสผ่านใหม่อย่างน้อย 8 ตัวอักษร ที่คาดเดาได้ยากและไม่ซ้ำกับบัญชีอื่น</p></div></div><div class="grid2"><label class="field"><span class="lbl">รหัสผ่านปัจจุบัน</span><input v-model="currentPassword" class="input" type="password" autocomplete="current-password" :disabled="saving" /></label><span /><label class="field"><span class="lbl">รหัสผ่านใหม่</span><input v-model="newPassword" class="input" type="password" autocomplete="new-password" minlength="8" :disabled="saving" /></label><label class="field"><span class="lbl">ยืนยันรหัสผ่านใหม่</span><input v-model="confirmPassword" class="input" type="password" autocomplete="new-password" minlength="8" :disabled="saving" /></label></div><div class="form-foot"><BaseButton v-if="USERS_USE_MOCK" variant="outline" icon="key-round" @click="toast('info', 'กู้คืนรหัสผ่าน', 'การส่งลิงก์ทางอีเมลจะเปิดใช้เมื่อเชื่อม API')">ลืมรหัสผ่าน?</BaseButton><BaseButton icon="key-round" :disabled="saving" @click="updatePassword">เปลี่ยนรหัสผ่าน</BaseButton></div></section>
</template>

<style scoped>.profile-avatar{width:52px;height:52px;border-radius:50%;display:grid;place-items:center;background:var(--sage-bg);color:var(--ok);font-weight:700;font-size:24px}.form-foot{display:flex;align-items:center;justify-content:space-between;gap:12px;border-top:1px solid var(--border);padding-top:16px}@media(max-width:600px){.form-foot{flex-wrap:wrap}.form-foot .btn{flex:1}}</style>
