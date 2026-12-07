<script setup>
import { computed, onMounted, ref } from 'vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import { toast, saveFailed } from '@/shared/composables/useFeedback'
import { loadSupportRequests, reviewSupportRequest } from '../service'

const items = ref([])
const loading = ref(true)
const busyId = ref('')
const pendingCount = computed(() => items.value.filter(item => item.status === 'pending').length)
const categories = {
  login: 'เข้าสู่ระบบหรือบัญชีผู้ใช้',
  access: 'บทบาทหรือสิทธิ์การใช้งาน',
  'plant-data': 'ข้อมูลพืชหรือข้อกำหนด',
  system: 'การใช้งานระบบหรือปัญหาทางเทคนิค',
  other: 'อื่น ๆ'
}

async function refresh () {
  loading.value = true
  try { items.value = await loadSupportRequests() } catch (error) { saveFailed(error) } finally { loading.value = false }
}
async function toggleReviewed (item) {
  busyId.value = item.id
  const status = item.status === 'pending' ? 'reviewed' : 'pending'
  try {
    const saved = await reviewSupportRequest(item.id, status, item.adminNote || '')
    Object.assign(item, saved)
    toast('ok', status === 'reviewed' ? 'บันทึกว่าตรวจสอบแล้ว' : 'ส่งกลับเข้าคิวตรวจสอบแล้ว')
  } catch (error) { saveFailed(error) } finally { busyId.value = '' }
}
onMounted(refresh)
</script>

<template>
  <PageHeader title="รายการแจ้งปัญหา" sub="ตรวจสอบและติดตามปัญหาที่ผู้ใช้ส่งถึงทีมผู้ดูแล" :crumbs="[{ label: 'แพลตฟอร์ม' }, { label: 'ระบบจัดการผู้ใช้งานและสิทธิ์เข้าถึง' }, { label: 'รายการแจ้งปัญหา' }]">
    <template #actions><BaseButton variant="outline" icon="refresh" :disabled="loading" @click="refresh">โหลดใหม่</BaseButton></template>
  </PageHeader>

  <section class="support-stats">
    <article class="card tight"><span class="t2">รายการทั้งหมด</span><strong>{{ items.length }}</strong></article>
    <article class="card tight"><span class="t2">รอตรวจสอบ</span><strong>{{ pendingCount }}</strong></article>
    <article class="card tight"><span class="t2">ตรวจสอบแล้ว</span><strong>{{ items.length - pendingCount }}</strong></article>
  </section>

  <StateBlock v-if="loading" kind="loading" title="กำลังโหลดรายการแจ้งปัญหา…" />
  <StateBlock v-else-if="!items.length" title="ยังไม่มีรายการแจ้งปัญหา" message="เมื่อมีผู้ใช้ส่งรายงาน รายการจะแสดงที่หน้านี้" />
  <div v-else class="table-wrap">
    <table class="tbl support-table">
      <thead><tr><th>วันที่แจ้ง</th><th>ผู้ติดต่อ</th><th>ปัญหาและรายละเอียด</th><th>สถานะ/การตรวจสอบ</th></tr></thead>
      <tbody>
        <tr v-for="item in items" :key="item.id">
          <td class="date-cell">{{ new Date(item.createdAt).toLocaleString('th-TH') }}</td>
          <td><strong>{{ item.name }}</strong><br /><a :href="`mailto:${item.email}`">{{ item.email }}</a></td>
          <td class="issue-cell"><strong>{{ categories[item.category] || item.category }}</strong><p>{{ item.details }}</p></td>
          <td class="review-cell">
            <span :class="['status-chip', item.status]">{{ item.status === 'pending' ? 'รอตรวจสอบ' : 'ตรวจสอบแล้ว' }}</span>
            <label class="note-field"><span>บันทึกของแอดมิน</span><textarea v-model="item.adminNote" rows="2" maxlength="1500" placeholder="ใส่ผลการตรวจสอบ (ถ้ามี)" /></label>
            <small v-if="item.reviewedBy">ตรวจโดย {{ item.reviewedBy }} · {{ new Date(item.reviewedAt).toLocaleString('th-TH') }}</small>
            <BaseButton size="sm" :variant="item.status === 'pending' ? 'primary' : 'outline'" :disabled="busyId === item.id" @click="toggleReviewed(item)">
              {{ busyId === item.id ? 'กำลังบันทึก…' : item.status === 'pending' ? 'บันทึกว่าตรวจสอบแล้ว' : 'ส่งกลับเข้าคิว' }}
            </BaseButton>
          </td>
        </tr>
      </tbody>
    </table>
  </div>
</template>

<style scoped>
.support-stats{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:12px;margin-bottom:18px}.support-stats strong{display:block;font-size:27px;line-height:1.2}.table-wrap{overflow:auto;border:1px solid var(--line,#e2e5dc);border-radius:12px;background:#fff}.support-table{min-width:940px}.date-cell{white-space:nowrap}.issue-cell{min-width:300px;max-width:460px}.issue-cell p{white-space:pre-wrap;margin:6px 0 0;color:var(--muted)}.review-cell{min-width:250px;display:grid;justify-items:start;gap:8px}.review-cell small{color:var(--muted)}.status-chip{display:inline-flex;padding:4px 9px;border-radius:999px;font-size:12px;font-weight:700;background:#fff2d7;color:#875500}.status-chip.reviewed{background:#e8f4e8;color:#376642}.note-field{display:grid;width:100%;gap:4px;font-size:12px;color:var(--muted)}.note-field textarea{width:100%;padding:8px;border:1px solid var(--line,#d9dfd7);border-radius:7px;font:inherit;color:var(--ink,#12364a);resize:vertical}@media(max-width:700px){.support-stats{grid-template-columns:1fr 1fr}}
</style>
