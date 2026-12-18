<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import PageHeader from '@/shared/ui/PageHeader.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import { toast } from '@/shared/composables/useFeedback'
import { checklistApi, statusLabel } from '../service'

const router = useRouter()
const lists = ref([])
const templates = ref([])
const loading = ref(true)
const error = ref('')
const creating = ref(false)
const saving = ref(false)
const form = reactive({ templateId: '', applicationId: '', certificateId: '' })

async function load () {
  loading.value = true
  error.value = ''
  try { [lists.value, templates.value] = await Promise.all([checklistApi.mine(), checklistApi.templates()]) }
  catch (e) { error.value = e.message }
  finally { loading.value = false }
}
async function create () {
  saving.value = true
  try {
    const list = await checklistApi.create({ ...form })
    await router.push({ name: 'checklist.detail', params: { id: list.id } })
  } catch (e) { toast('err', 'สร้างเช็กลิสต์ไม่สำเร็จ', e.message) }
  finally { saving.value = false }
}
onMounted(load)
</script>

<template>
  <PageHeader title="ระบบเช็กลิสต์และเอกสาร" sub="เตรียมเอกสาร ติดตามความพร้อม และจัดการไฟล์ของคำขอ"
    :crumbs="[{ label: 'ระบบเช็กลิสต์และเอกสาร' }, { label: 'เช็กลิสต์ของฉัน' }]">
    <template #actions><BaseButton icon="plus" :disabled="loading || !templates.length" @click="creating = true">สร้างเช็กลิสต์</BaseButton></template>
  </PageHeader>
  <StateBlock v-if="loading" kind="loading" title="กำลังโหลดเช็กลิสต์…" />
  <StateBlock v-else-if="error" kind="error" title="โหลดข้อมูลไม่สำเร็จ" :message="error"><BaseButton variant="outline" @click="load">ลองอีกครั้ง</BaseButton></StateBlock>
  <template v-else>
    <StateBlock v-if="!lists.length" title="ยังไม่มีเช็กลิสต์" :message="templates.length ? 'เลือกแม่แบบเพื่อเริ่มเตรียมเอกสาร' : 'ยังไม่มีแม่แบบที่เปิดใช้งาน'">
      <BaseButton v-if="templates.length" icon="plus" @click="creating = true">สร้างเช็กลิสต์</BaseButton>
    </StateBlock>
    <div v-else class="list-grid">
      <article v-for="list in lists" :key="list.id" class="card list-card">
        <div class="row"><h2>{{ list.templateName }}</h2><span class="spacer" /><span class="chip" :class="list.status">{{ statusLabel(list.status) }}</span></div>
        <p class="t2">{{ list.certificateType }} · แม่แบบฉบับที่ {{ list.templateVersion }}</p>
        <p v-if="list.applicationId || list.certificateId" class="t2">{{ list.applicationId ? 'คำขอ ' + list.applicationId : '' }} {{ list.certificateId ? 'ใบรับรอง ' + list.certificateId : '' }}</p>
        <div class="progress"><span :style="{ width: list.progressPercent + '%' }" /></div>
        <p class="cap">เตรียมแล้ว {{ list.progressPercent }}%</p>
        <BaseButton variant="outline" icon="clipboard-check" :to="{ name: 'checklist.detail', params: { id: list.id } }">เปิดรายการเอกสาร</BaseButton>
      </article>
    </div>
  </template>
  <div v-if="creating" class="modal-root" @click.self="creating = false">
    <form class="modal create-modal" @submit.prevent="create">
      <div class="mh"><h2>สร้างเช็กลิสต์</h2><span class="spacer" /><BaseButton variant="ghost" icon="x" aria-label="ปิด" @click="creating = false" /></div>
      <label class="field"><span class="lbl">แม่แบบ *</span><select v-model="form.templateId" class="select" required><option value="" disabled>เลือกแม่แบบ</option><option v-for="t in templates" :key="t.id" :value="t.id">{{ t.name }} · ฉบับที่ {{ t.version }}</option></select></label>
      <label class="field"><span class="lbl">เลขที่คำขอ</span><input v-model.trim="form.applicationId" class="input" maxlength="100" placeholder="ถ้ามี" /></label>
      <label class="field"><span class="lbl">เลขที่ใบรับรอง</span><input v-model.trim="form.certificateId" class="input" maxlength="100" placeholder="ถ้ามี" /></label>
      <div class="mf"><BaseButton variant="outline" @click="creating = false">ยกเลิก</BaseButton><BaseButton type="submit" icon="plus" :disabled="saving">{{ saving ? 'กำลังสร้าง…' : 'สร้างรายการ' }}</BaseButton></div>
    </form>
  </div>
</template>

<style scoped>
.list-grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(290px,1fr));gap:16px}.list-card h2{font-size:20px;margin:0}.list-card .row{align-items:flex-start}.list-card p{margin:8px 0}.progress{height:9px;background:var(--border,#e4e6dc);border-radius:20px;overflow:hidden;margin-top:18px}.progress span{display:block;height:100%;background:#9cae4b}.chip{padding:4px 9px;border-radius:20px;background:#fff1d3;color:#805500;font-size:12px}.chip.ready{background:#e1f1e1;color:#32613b}.create-modal{width:min(520px,100%);display:grid;gap:14px}
</style>
