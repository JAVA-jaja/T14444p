<script setup>
import { computed, onMounted, ref } from 'vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import { toast, confirmDialog, saveFailed } from '@/shared/composables/useFeedback'
import { demoStore, ROLE_OPTIONS, saveUser, changeStatus, loadUsers, USERS_USE_MOCK } from '../service'

const q = ref('')
const role = ref('')
const status = ref('')
const dialog = ref(false)
const editingId = ref('')
const form = ref(emptyForm())
const loading = ref(true)
const saving = ref(false)
const filtered = computed(() => demoStore.users.filter(u =>
  (!q.value || `${u.name} ${u.email} ${u.id}`.toLowerCase().includes(q.value.toLowerCase())) &&
  (!role.value || u.role === role.value) && (!status.value || u.status === status.value)
))
function emptyForm () { return { name: '', email: '', phone: '', address: '', role: 'Farmer', password: '' } }
function roleLabel (key) { return ROLE_OPTIONS.find(r => r.value === key)?.label || key }
function openNew () { editingId.value = ''; form.value = emptyForm(); dialog.value = true }
function openEdit (user) { editingId.value = user.id; form.value = { ...user, password: '' }; dialog.value = true }
onMounted(async () => {
  try { await loadUsers() } catch (error) { saveFailed(error) } finally { loading.value = false }
})
async function submit () {
  if (!form.value.name.trim() || !/^\S+@\S+\.\S+$/.test(form.value.email)) { toast('err', 'ตรวจสอบข้อมูล', 'กรุณากรอกชื่อและอีเมลที่ถูกต้อง'); return }
  if (form.value.password && form.value.password.length < 8) { toast('err', 'รหัสผ่านสั้นเกินไป', 'รหัสผ่านต้องมีอย่างน้อย 8 ตัวอักษร'); return }
  saving.value = true
  try {
    await saveUser({ ...form.value, id: editingId.value || undefined })
    dialog.value = false
    toast('ok', editingId.value ? 'แก้ไขบัญชีแล้ว' : 'เพิ่มบัญชีแล้ว', USERS_USE_MOCK ? 'บันทึกข้อมูลตัวอย่างเรียบร้อย' : 'บันทึกข้อมูลลง backend แล้ว')
  } catch (error) { saveFailed(error) } finally { saving.value = false }
}
async function toggleStatus (user) {
  const closing = user.status === 'active'
  const ok = await confirmDialog({ title: closing ? 'ระงับบัญชีผู้ใช้นี้?' : 'ปลดระงับบัญชีผู้ใช้นี้?', icon: closing ? 'alert-circle' : 'check-circle', danger: closing, okLabel: closing ? 'ระงับบัญชี' : 'ปลดระงับ', intro: `บัญชี ${user.name}` })
  if (ok) {
    try { await changeStatus(user, closing ? 'suspended' : 'active', closing ? 'ระงับโดยผู้ดูแล' : 'ปลดระงับโดยผู้ดูแล'); toast('ok', closing ? 'ระงับบัญชีแล้ว' : 'เปิดใช้งานบัญชีแล้ว') } catch (error) { saveFailed(error) }
  }
}
async function disableAccount (user) {
  const ok = await confirmDialog({ title: 'ปิดใช้งานบัญชีถาวร?', icon: 'alert-circle', danger: true, okLabel: 'ปิดใช้งาน', intro: `บัญชี ${user.name} จะไม่สามารถเข้าสู่ระบบได้` })
  if (ok) {
    try { await changeStatus(user, 'disabled', 'ปิดใช้งานโดยผู้ดูแล'); toast('ok', 'ปิดใช้งานบัญชีแล้ว') } catch (error) { saveFailed(error) }
  }
}
</script>

<template>
  <PageHeader title="จัดการผู้ใช้งาน" sub="สร้างและแก้ไขบัญชี กำหนดบทบาท และดูสถานะบัญชีผู้ใช้" :crumbs="[{ label: 'แพลตฟอร์ม' }, { label: 'ระบบจัดการผู้ใช้งานและสิทธิ์เข้าถึง' }, { label: 'บัญชีผู้ใช้' }]">
    <template #actions><BaseButton icon="plus" @click="openNew">เพิ่มบัญชีผู้ใช้</BaseButton></template>
  </PageHeader>
  <DemoDataNotice v-if="USERS_USE_MOCK" message="รายการบัญชีในหน้านี้เป็นข้อมูลตัวอย่าง การสร้างบัญชีบันทึกข้อมูลผู้ใช้ แต่ยังไม่สร้างข้อมูลเข้าสู่ระบบหรือส่งอีเมลยืนยัน" />
  <section class="user-stats">
    <article class="card tight"><span class="t2">บัญชีทั้งหมด</span><strong>{{ demoStore.users.length }}</strong></article>
    <article class="card tight"><span class="t2">เปิดใช้งาน</span><strong>{{ demoStore.users.filter(u => u.status === 'active').length }}</strong></article>
    <article class="card tight"><span class="t2">ระงับชั่วคราว</span><strong>{{ demoStore.users.filter(u => u.status === 'suspended').length }}</strong></article>
    <article class="card tight"><span class="t2">บทบาทในระบบ</span><strong>4</strong></article>
  </section>
  <section class="toolbar" aria-label="ค้นหาและกรองบัญชี">
    <label class="field grow"><span class="lbl">ค้นหาผู้ใช้</span><input v-model="q" class="input" placeholder="ชื่อ อีเมล หรือรหัสบัญชี" /></label>
    <label class="field"><span class="lbl">บทบาท</span><select v-model="role" class="select"><option value="">ทุกบทบาท</option><option v-for="r in ROLE_OPTIONS" :key="r.value" :value="r.value">{{ r.label }}</option></select></label>
    <label class="field"><span class="lbl">สถานะบัญชี</span><select v-model="status" class="select"><option value="">ทุกสถานะ</option><option value="active">เปิดใช้งาน</option><option value="suspended">ระงับชั่วคราว</option><option value="disabled">ปิดใช้งาน</option></select></label>
  </section>
  <div class="tbl-wrap">
    <table class="tbl users-table"><thead><tr><th>ผู้ใช้งาน</th><th>บทบาท</th><th>สถานะ</th><th>หมายเหตุการระงับ</th><th><span class="sr">การจัดการ</span></th></tr></thead>
      <tbody><tr v-if="loading"><td colspan="5" class="empty-cell">กำลังโหลดบัญชี…</td></tr><tr v-for="u in filtered" :key="u.id">
        <td class="name"><span class="user-cell"><span class="avatar">{{ u.name.slice(0, 1) }}</span><span class="stack"><b>{{ u.name }}</b><span class="t2">{{ u.email }} · {{ u.id }}</span></span></span></td>
        <td>{{ roleLabel(u.role) }}</td><td><span :class="['badge', u.status === 'active' ? 'b-ok' : 'b-warn']">{{ u.status === 'active' ? 'เปิดใช้งาน' : u.status === 'suspended' ? 'ระงับชั่วคราว' : 'ปิดใช้งาน' }}</span></td>
        <td>{{ u.reason || '—' }}</td><td><div class="actions"><BaseButton variant="ghost" size="sm" icon="pencil" :aria-label="`แก้ไข ${u.name}`" @click="openEdit(u)">แก้ไข</BaseButton><BaseButton variant="ghost" size="sm" :icon="u.status === 'active' ? 'minus-circle' : 'check-circle'" @click="toggleStatus(u)">{{ u.status === 'active' ? 'ระงับ' : 'เปิดใช้' }}</BaseButton><BaseButton v-if="u.status !== 'disabled'" variant="ghost" size="sm" icon="x-circle" @click="disableAccount(u)">ปิดบัญชี</BaseButton></div></td>
      </tr><tr v-if="!filtered.length"><td colspan="5" class="empty-cell">ไม่พบบัญชีที่ตรงกับเงื่อนไข</td></tr></tbody>
    </table>
  </div>
  <div v-if="dialog" class="modal-root" role="presentation" @click.self="dialog = false"><form class="modal user-modal" @submit.prevent="submit" aria-labelledby="user-form-title">
    <div class="mh"><span class="mi"><span class="avatar">{{ form.name.slice(0, 1) || 'ผ' }}</span></span><h2 id="user-form-title">{{ editingId ? 'แก้ไขบัญชีผู้ใช้' : 'สร้างบัญชีผู้ใช้' }}</h2><BaseButton variant="ghost" icon="x" aria-label="ปิด" @click="dialog = false" /></div>
    <div class="grid2"><label class="field"><span class="lbl">ชื่อและนามสกุล *</span><input v-model="form.name" class="input" required /></label><label class="field"><span class="lbl">อีเมล *</span><input v-model="form.email" class="input" type="email" required /></label><label class="field"><span class="lbl">เบอร์โทรศัพท์</span><input v-model="form.phone" class="input" type="tel" /></label><label class="field"><span class="lbl">จังหวัด/ที่อยู่</span><input v-model="form.address" class="input" /></label><label class="field"><span class="lbl">บทบาทบัญชี *</span><select v-model="form.role" class="select"><option v-for="r in ROLE_OPTIONS" :key="r.value" :value="r.value">{{ r.label }}</option></select></label><label v-if="!USERS_USE_MOCK" class="field"><span class="lbl">{{ editingId ? 'ตั้งรหัสผ่านใหม่' : 'รหัสผ่านเริ่มต้น' }}</span><input v-model="form.password" class="input" type="password" autocomplete="new-password" :placeholder="editingId ? 'เว้นว่างถ้าไม่เปลี่ยน' : 'อย่างน้อย 8 ตัวอักษร'" /></label></div>
    <p class="help">{{ USERS_USE_MOCK ? 'บันทึกลงข้อมูลตัวอย่างในเบราว์เซอร์ · บัญชีที่เพิ่มยังไม่มีรหัสผ่านสำหรับเข้าสู่ระบบ' : 'ถ้าไม่ตั้งรหัสผ่าน ผู้ใช้จะเข้าสู่ระบบได้ด้วย Google เท่านั้น · เปลี่ยนบทบาทหรือรหัสผ่านแล้ว ผู้ใช้ต้องเข้าสู่ระบบใหม่' }}</p>
    <footer class="mf"><BaseButton variant="outline" :disabled="saving" @click="dialog = false">ยกเลิก</BaseButton><BaseButton type="submit" icon="check" :disabled="saving">{{ saving ? 'กำลังบันทึก…' : 'บันทึกบัญชี' }}</BaseButton></footer>
  </form></div>
</template>

<style scoped>
.user-stats{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:12px}.user-stats strong{font-size:28px;line-height:1.2}.grow{flex:1;min-width:240px}.users-table .user-cell{display:flex;align-items:center;gap:10px}.user-cell .stack{gap:1px}.actions{display:flex;gap:4px}.empty-cell{text-align:center;color:var(--muted);padding:36px!important}.user-modal{width:min(720px,100%)}.user-modal .mi{width:auto;height:auto;background:none}.user-modal .avatar{width:40px;height:40px}.help{font-size:13px;color:var(--muted)}@media(max-width:760px){.user-stats{grid-template-columns:repeat(2,minmax(0,1fr))}.users-table{min-width:800px}.actions{flex-wrap:wrap}}
</style>
