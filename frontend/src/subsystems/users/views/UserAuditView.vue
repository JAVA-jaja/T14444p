<script setup>
import { computed, onMounted, ref } from 'vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import { demoStore, loadAudit, USERS_USE_MOCK } from '../service'
import { saveFailed } from '@/shared/composables/useFeedback'

const query = ref('')
const action = ref('')
const loading = ref(true)
onMounted(async () => { try { await loadAudit() } catch (error) { saveFailed(error) } finally { loading.value = false } })
const filtered = computed(() => demoStore.audit.filter(x => (!query.value || `${x.actor} ${x.target} ${x.detail}`.toLowerCase().includes(query.value.toLowerCase())) && (!action.value || x.action === action.value)))
const actions = computed(() => [...new Set(demoStore.audit.map(x => x.action))])
function downloadCsv () {
  const rows = [['วันเวลา', 'ผู้ดำเนินการ', 'การกระทำ', 'บัญชีเป้าหมาย', 'รายละเอียด'], ...filtered.value.map(x => [x.at, x.actor, x.action, x.target, x.detail])]
  const csv = '\ufeff' + rows.map(r => r.map(v => `"${String(v).replaceAll('"', '""')}"`).join(',')).join('\n')
  const link = document.createElement('a'); link.href = URL.createObjectURL(new Blob([csv], { type: 'text/csv;charset=utf-8' })); link.download = 'user-audit.csv'; link.click(); URL.revokeObjectURL(link.href)
}
</script>

<template>
  <PageHeader title="ประวัติการใช้งาน" sub="ตรวจสอบว่าใครทำอะไรกับบัญชีผู้ใช้และสิทธิ์ เมื่อใด" :crumbs="[{ label: 'แพลตฟอร์ม' }, { label: 'ระบบจัดการผู้ใช้งานและสิทธิ์เข้าถึง' }, { label: 'ประวัติการใช้งาน' }]">
    <template #actions><BaseButton variant="outline" icon="download" @click="downloadCsv">ส่งออก CSV</BaseButton></template>
  </PageHeader>
  <DemoDataNotice v-if="USERS_USE_MOCK" message="บันทึกเหล่านี้เป็นข้อมูลตัวอย่างในเบราว์เซอร์ ยังไม่ใช่ audit log จากเซิร์ฟเวอร์" />
  <section class="toolbar"><label class="field grow"><span class="lbl">ค้นหาผู้ดำเนินการหรือบัญชี</span><input v-model="query" class="input" placeholder="ชื่อผู้ใช้ รายละเอียด หรือบัญชีเป้าหมาย" /></label><label class="field"><span class="lbl">ประเภทการกระทำ</span><select v-model="action" class="select"><option value="">ทุกประเภท</option><option v-for="item in actions" :key="item">{{ item }}</option></select></label><BaseButton variant="ghost" icon="refresh" @click="query = ''; action = ''">ล้างตัวกรอง</BaseButton></section>
  <div class="tbl-wrap"><table class="tbl"><thead><tr><th>วันและเวลา</th><th>ผู้ดำเนินการ</th><th>การกระทำ</th><th>บัญชีเป้าหมาย</th><th>รายละเอียด</th></tr></thead><tbody><tr v-if="loading"><td colspan="5" class="empty-cell">กำลังโหลดประวัติ…</td></tr><tr v-for="(item, i) in filtered" :key="`${item.at}-${i}`"><td>{{ item.at }}</td><td class="name">{{ item.actor }}</td><td><span class="vs none">{{ item.action }}</span></td><td>{{ item.target }}</td><td>{{ item.detail }}</td></tr><tr v-if="!loading && !filtered.length"><td colspan="5" class="empty-cell">ไม่พบประวัติที่ตรงกับเงื่อนไข</td></tr></tbody></table></div>
  <p class="cap t2">แสดง {{ filtered.length }} รายการ · บันทึกใหม่จะแสดงด้านบน</p>
</template>

<style scoped>.grow{flex:1;min-width:250px}.empty-cell{text-align:center;color:var(--muted);padding:36px!important}</style>
