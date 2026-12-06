<script setup>
import { computed, ref } from 'vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import { useSession } from '@/shared/auth/session'
import { toast } from '@/shared/composables/useFeedback'
import { demoStore, ROLE_OPTIONS, saveProfile } from '../service'

const { state, user } = useSession()
const selected = computed(() => demoStore.users.find(u => u.email.toLowerCase() === state.auth.username.toLowerCase()) || demoStore.users.find(u => u.role === state.role) || demoStore.users[0])
const form = ref({ name: selected.value.name, email: selected.value.email, phone: selected.value.phone, address: selected.value.address })
const currentPassword = ref(''); const newPassword = ref(''); const confirmPassword = ref('')
function save () { if (!form.value.name.trim() || !/^\S+@\S+\.\S+$/.test(form.value.email)) return toast('err', 'ตรวจสอบข้อมูล', 'กรุณากรอกชื่อและอีเมลที่ถูกต้อง'); saveProfile(form.value, state.role, state.auth.username); toast('ok', 'บันทึกโปรไฟล์แล้ว') }
function updatePassword () {
  if (newPassword.value.length < 8) return toast('err', 'รหัสผ่านสั้นเกินไป', 'รหัสผ่านใหม่ต้องมีอย่างน้อย 8 ตัวอักษร')
  if (newPassword.value !== confirmPassword.value) return toast('err', 'รหัสผ่านไม่ตรงกัน', 'กรุณาตรวจสอบรหัสผ่านใหม่อีกครั้ง')
  currentPassword.value = ''; newPassword.value = ''; confirmPassword.value = ''; toast('info', 'ตัวอย่างการเปลี่ยนรหัสผ่าน', 'ยังไม่ได้เชื่อมต่อบริการยืนยันตัวตนของ backend')
}
</script>

<template>
  <PageHeader title="ข้อมูลบัญชีของฉัน" :sub="`${user.roleLabel} · แก้ไขข้อมูลส่วนตัวและตั้งรหัสผ่านใหม่`" :crumbs="[{ label: 'แพลตฟอร์ม' }, { label: 'ระบบจัดการผู้ใช้งานและสิทธิ์เข้าถึง' }, { label: 'ข้อมูลบัญชีของฉัน' }]" />
  <DemoDataNotice message="การแก้ไขโปรไฟล์จัดเก็บในเครื่องนี้เพื่อสาธิต การเปลี่ยน/กู้คืนรหัสผ่านต้องเชื่อมบริการ backend และอีเมลก่อนใช้งานจริง" />
  <section class="card"><div class="card-h"><div class="profile-avatar">{{ form.name.slice(0, 1) }}</div><div class="stack s8"><h2>{{ form.name }}</h2><span class="badge b-info">{{ ROLE_OPTIONS.find(r => r.value === state.role)?.label || user.roleLabel }}</span></div></div>
    <h3>ข้อมูลส่วนตัว</h3><div class="grid2"><label class="field"><span class="lbl">ชื่อและนามสกุล *</span><input v-model="form.name" class="input" required /></label><label class="field"><span class="lbl">อีเมล *</span><input v-model="form.email" class="input" type="email" required /></label><label class="field"><span class="lbl">เบอร์โทรศัพท์</span><input v-model="form.phone" class="input" type="tel" /></label><label class="field"><span class="lbl">จังหวัด/ที่อยู่</span><input v-model="form.address" class="input" /></label></div>
    <div class="form-foot"><span class="t2 cap">บทบาทบัญชีเปลี่ยนได้โดยผู้ดูแลระบบ</span><BaseButton icon="save" @click="save">บันทึกข้อมูล</BaseButton></div>
  </section>
  <section class="card"><div class="card-h"><div><h2>เปลี่ยนรหัสผ่าน</h2><p class="t2 cap">ตั้งรหัสผ่านใหม่ที่คาดเดาได้ยากและไม่ซ้ำกับบัญชีอื่น</p></div></div><div class="grid2"><label class="field"><span class="lbl">รหัสผ่านปัจจุบัน</span><input v-model="currentPassword" class="input" type="password" autocomplete="current-password" /></label><span /><label class="field"><span class="lbl">รหัสผ่านใหม่</span><input v-model="newPassword" class="input" type="password" autocomplete="new-password" minlength="8" /></label><label class="field"><span class="lbl">ยืนยันรหัสผ่านใหม่</span><input v-model="confirmPassword" class="input" type="password" autocomplete="new-password" minlength="8" /></label></div><div class="form-foot"><BaseButton variant="outline" icon="key-round" @click="toast('info', 'กู้คืนรหัสผ่าน', 'การส่งลิงก์ทางอีเมลจะเปิดใช้เมื่อเชื่อม API')">ลืมรหัสผ่าน?</BaseButton><BaseButton icon="key-round" @click="updatePassword">เปลี่ยนรหัสผ่าน</BaseButton></div></section>
</template>

<style scoped>.profile-avatar{width:52px;height:52px;border-radius:50%;display:grid;place-items:center;background:var(--sage-bg);color:var(--ok);font-weight:700;font-size:24px}.form-foot{display:flex;align-items:center;justify-content:space-between;gap:12px;border-top:1px solid var(--border);padding-top:16px}@media(max-width:600px){.form-foot{flex-wrap:wrap}.form-foot .btn{flex:1}}</style>
