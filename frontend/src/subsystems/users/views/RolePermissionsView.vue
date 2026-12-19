<script setup>
import { onMounted, reactive, ref } from 'vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import { toast, saveFailed } from '@/shared/composables/useFeedback'
import { demoStore, SYSTEM_OPTIONS, saveAccessMatrix, loadUsers, loadRoleAccess, USERS_USE_MOCK } from '../service'

const matrixRoles = [
  { value: 'Public', label: 'ผู้ใช้ทั่วไป', english: 'General Public' },
  { value: 'Farmer', label: 'เกษตรกร', english: 'Farmer' },
  { value: 'Verifier', label: 'ผู้ตรวจสอบข้อมูล', english: 'Verifier' },
  { value: 'Admin', label: 'ผู้ดูแลระบบ', english: 'Administrator' }
]
const draft = reactive(Object.fromEntries(matrixRoles.map(role => [role.value, [...(demoStore.access[role.value] || [])]])))
const loading = ref(true)
const saving = ref(false)

onMounted(async () => {
  try {
    const [, access] = await Promise.all([loadUsers(), loadRoleAccess()])
    for (const role of matrixRoles) draft[role.value] = [...(access[role.value] || [])]
  } catch (error) { saveFailed(error) } finally { loading.value = false }
})

function allowed (role, system) { return draft[role].includes(system) }
function toggle (role, system) {
  if (role === 'Admin' || system === 'home') return
  draft[role] = allowed(role, system) ? draft[role].filter(key => key !== system) : [...draft[role], system]
}
async function save () {
  saving.value = true
  try {
    const changed = await saveAccessMatrix(draft)
    toast(changed ? 'ok' : 'info', changed ? 'บันทึกสิทธิ์แล้ว' : 'ไม่มีรายการเปลี่ยนแปลง', changed ? 'บันทึกตารางสิทธิ์แล้ว' : '')
  } catch (error) { saveFailed(error) } finally { saving.value = false }
}
</script>

<template>
  <PageHeader title="บทบาทและสิทธิ์การเข้าถึง" sub="เปรียบเทียบและกำหนดสิทธิ์ระบบย่อยสำหรับแต่ละบทบาท" :crumbs="[{ label: 'แพลตฟอร์ม' }, { label: 'ระบบจัดการผู้ใช้งานและสิทธิ์เข้าถึง' }, { label: 'บทบาทและสิทธิ์' }]">
    <template #actions><BaseButton icon="save" :disabled="loading || saving" @click="save">{{ saving ? 'กำลังบันทึก…' : 'บันทึกสิทธิ์' }}</BaseButton></template>
  </PageHeader>
  <DemoDataNotice v-if="USERS_USE_MOCK" message="ตารางนี้เป็นข้อเสนอการแบ่งสิทธิ์ระดับระบบย่อยเพื่อสาธิต" />
  <p v-else class="cap t2 matrix-source">ตารางนี้บันทึกลง backend แล้ว แต่ยังไม่เปลี่ยนการอนุญาต route หรือสิทธิ์ของ endpoint ระบบอื่น</p>
  <section class="card matrix-card">
    <div class="card-h matrix-heading">
      <div><h2>ตารางสิทธิ์ระบบย่อย</h2><p class="t2 cap">เลือกช่องเพื่อกำหนดว่าบทบาทใดเข้าถึงระบบใดได้บ้าง</p></div>
      <span class="badge b-info">{{ SYSTEM_OPTIONS.length }} ระบบ · {{ matrixRoles.length }} บทบาท</span>
    </div>
    <div class="matrix-wrap" role="region" aria-label="ตารางสิทธิ์ระบบย่อย เลื่อนแนวนอนได้" tabindex="0">
      <table class="matrix">
        <thead>
          <tr><th scope="col" class="system-head">ระบบในแพลตฟอร์ม</th><th v-for="role in matrixRoles" :key="role.value" scope="col" class="role-head"><span class="role-name">{{ role.label }}</span><small>{{ role.english }}</small><span class="cap t2">{{ demoStore.users.filter(user => user.role === role.value).length }} บัญชี</span></th></tr>
        </thead>
        <tbody>
          <tr v-for="system in SYSTEM_OPTIONS" :key="system.key">
            <th scope="row" class="system-name"><span class="system-icon"><AppIcon :name="system.key === 'users' || system.key === 'roles' ? 'users' : system.key === 'audit' ? 'history' : 'grid'" :size="18" /></span><span>{{ system.label }}</span></th>
            <td v-for="role in matrixRoles" :key="role.value" :class="['permission-cell', { fixed: role.value === 'Admin' || system.key === 'home' }]">
              <label class="permission-toggle" :aria-label="`${allowed(role.value, system.key) ? 'อนุญาต' : 'ไม่อนุญาต'} ${role.label} เข้าถึง ${system.label}`">
                <input type="checkbox" :checked="allowed(role.value, system.key)" :disabled="loading || saving || role.value === 'Admin' || system.key === 'home'" @change="toggle(role.value, system.key)" />
                <span>{{ allowed(role.value, system.key) ? 'อนุญาต' : 'ไม่อนุญาต' }}</span>
              </label>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <div class="matrix-foot"><span class="legend"><i class="dot allowed" /> อนุญาตให้เข้าถึง</span><span class="legend"><i class="dot denied" /> ยังไม่อนุญาต</span><span class="matrix-note">หน้าแรกเปิดให้ทุกบทบาท · ผู้ดูแลระบบมีสิทธิ์ครบทุกระบบและแก้ไขจากตารางนี้ไม่ได้</span></div>
  </section>
  <p v-if="USERS_USE_MOCK" class="cap t2 matrix-source">สิทธิ์ปัจจุบันจัดเก็บเป็นข้อมูลสาธิตในเบราว์เซอร์ และไม่เปลี่ยนสิทธิ์ของระบบย่อยอื่นจนกว่าจะเชื่อมต่อ backend</p>
</template>

<style scoped>
.matrix-card{gap:16px}.matrix-heading{align-items:flex-start}.matrix-heading>div{display:flex;flex-direction:column;gap:4px}.matrix-wrap{overflow:auto;border:1px solid var(--border);border-radius:var(--r-lg);max-height:calc(100vh - 390px);min-height:460px}.matrix{width:100%;min-width:920px;border-collapse:separate;border-spacing:0;background:var(--bg);font-size:13px}.matrix th,.matrix td{border-bottom:1px solid var(--border);border-right:1px solid var(--border)}.matrix tr:last-child th,.matrix tr:last-child td{border-bottom:0}.matrix th:last-child,.matrix td:last-child{border-right:0}.matrix thead th{position:sticky;top:0;z-index:2;background:var(--bg-2)}.matrix .system-head{position:sticky;left:0;z-index:3;width:290px;min-width:260px;text-align:left;padding:14px 16px;color:var(--text-2)}.role-head{width:150px;padding:12px 8px;text-align:center}.role-head .role-name,.role-head small,.role-head .cap{display:block}.role-head .role-name{font-size:14px;color:var(--text);font-weight:700}.role-head small{font-size:11px;color:var(--muted);font-weight:400}.role-head .cap{margin-top:2px}.system-name{position:sticky;left:0;z-index:1;display:flex;align-items:center;gap:10px;text-align:left;background:var(--bg);padding:9px 14px;font-weight:600;min-height:48px}.system-icon{width:30px;height:30px;border-radius:8px;background:var(--olive-bg);color:var(--olive-ink);display:grid;place-items:center;flex:none}.permission-cell{text-align:center;vertical-align:middle;background:var(--bg)}.permission-cell.fixed{background:#FBFCF8}.permission-toggle{display:flex;align-items:center;justify-content:center;gap:6px;min-height:48px;cursor:pointer;color:var(--text-2);font-size:11px;white-space:nowrap}.permission-toggle input{width:16px;height:16px;margin:0;accent-color:var(--olive-ink);cursor:pointer}.permission-toggle input:checked+span{color:var(--ok);font-weight:600}.permission-toggle input:disabled{cursor:not-allowed;opacity:.55}.matrix-foot{display:flex;align-items:center;gap:16px;flex-wrap:wrap;padding-top:2px}.legend{display:inline-flex;align-items:center;gap:6px;color:var(--text-2);font-size:12px;white-space:nowrap}.dot{width:9px;height:9px;border-radius:50%;background:var(--border-s)}.dot.allowed{background:var(--ok)}.matrix-note,.matrix-source{color:var(--muted);font-size:12px}.matrix-note{margin-left:auto}.matrix-source{margin-top:-8px}@media(max-width:760px){.matrix-wrap{max-height:calc(100vh - 330px);min-height:360px}.matrix-heading{align-items:flex-start}.matrix-heading>.badge{white-space:nowrap}.matrix-note{margin-left:0;flex-basis:100%}}
</style>
