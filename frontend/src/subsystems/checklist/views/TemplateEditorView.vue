<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import PageHeader from '@/shared/ui/PageHeader.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import { toast, saveFailed } from '@/shared/composables/useFeedback'
import { checklistApi, fileTypes } from '../service'

const route = useRoute()
const router = useRouter()
const sourceId = route.params.id || ''
const form = reactive({ name: '', certificateType: '', items: [] })
const loading = ref(!!sourceId)
const error = ref('')
const saving = ref(false)
const version = ref(0)
function add () {
  form.items.push({ name: '', description: '', required: true, fileRequired: true, acceptedTypes: ['pdf', 'jpg', 'jpeg', 'png'], maxFileSizeMb: 5 })
}
function move (index, offset) {
  const [item] = form.items.splice(index, 1)
  form.items.splice(index + offset, 0, item)
}
onMounted(async () => {
  if (!sourceId) { add(); return }
  try {
    const source = (await checklistApi.templates()).find(t => t.id === sourceId)
    if (!source) { error.value = 'ไม่พบแม่แบบ'; return }
    form.name = source.name
    form.certificateType = source.certificateType
    form.items = source.items.map(i => ({ id: i.id, name: i.name, description: i.description, required: i.required,
      fileRequired: i.fileRequired, acceptedTypes: [...i.acceptedTypes], maxFileSizeMb: i.maxFileSizeMb }))
    version.value = source.version
  } catch (e) { error.value = e.message }
  finally { loading.value = false }
})
async function save () {
  if (!form.items.length || form.items.some(i => !i.name.trim() || (i.fileRequired && !i.acceptedTypes.length))) {
    toast('err', 'กรุณาระบุรายการและชนิดไฟล์ให้ครบ')
    return
  }
  saving.value = true
  try {
    await checklistApi.createTemplate({ sourceId: sourceId || null, name: form.name, certificateType: form.certificateType, items: form.items })
    toast('ok', 'บันทึกแม่แบบแล้ว')
    await router.push({ name: 'checklist.home' })
  } catch (e) { saveFailed(e) } finally { saving.value = false }
}
</script>

<template>
  <PageHeader :title="sourceId ? 'สร้างแม่แบบฉบับใหม่' : 'สร้างแม่แบบเช็กลิสต์'" :sub="sourceId ? 'เริ่มจากฉบับที่ ' + version + ' รายการเช็กลิสต์เดิมจะคงแม่แบบเดิมไว้' : 'กำหนดรายการเอกสารและเงื่อนไขสำหรับเกษตรกร'"
    :crumbs="[{ label: 'ระบบเช็กลิสต์และเอกสาร' }, { label: 'แม่แบบเช็กลิสต์', to: { name: 'checklist.home' } }, { label: 'แก้ไขแม่แบบ' }]"/>
  <StateBlock v-if="loading" kind="loading" title="กำลังโหลดแม่แบบ…" />
  <StateBlock v-else-if="error" kind="error" title="โหลดแม่แบบไม่สำเร็จ" :message="error" />
  <form v-else class="editor" @submit.prevent="save">
    <section class="card grid2">
      <label class="field"><span class="lbl">ชื่อแม่แบบ *</span><input v-model.trim="form.name" class="input" required maxlength="160" /></label>
      <label class="field"><span class="lbl">ประเภทใบรับรอง *</span><input v-model.trim="form.certificateType" class="input" required maxlength="100" /></label>
    </section>
    <section v-for="(item, index) in form.items" :key="item.id || index" class="card item-editor">
      <div class="row"><h2>รายการที่ {{ index + 1 }}</h2><span class="spacer" />
        <BaseButton variant="ghost" size="sm" :disabled="index === 0" @click="move(index, -1)">ขึ้น</BaseButton>
        <BaseButton variant="ghost" size="sm" :disabled="index === form.items.length - 1" @click="move(index, 1)">ลง</BaseButton>
        <BaseButton variant="ghost" size="sm" icon="trash" @click="form.items.splice(index, 1)">ลบ</BaseButton>
      </div>
      <div class="grid2">
        <label class="field"><span class="lbl">ชื่อรายการ *</span><input v-model.trim="item.name" class="input" required maxlength="160" /></label>
        <label class="field"><span class="lbl">คำอธิบาย</span><input v-model.trim="item.description" class="input" maxlength="1000" /></label>
        <label class="check"><input v-model="item.required" type="checkbox" /> รายการบังคับ</label>
        <label class="check"><input v-model="item.fileRequired" type="checkbox" /> ต้องแนบไฟล์ก่อนติ๊ก</label>
        <fieldset class="types"><legend>ชนิดไฟล์ที่รับ</legend><label v-for="type in fileTypes" :key="type"><input v-model="item.acceptedTypes" type="checkbox" :value="type" /> {{ type }}</label></fieldset>
        <label class="field"><span class="lbl">ขนาดไฟล์สูงสุด (MB)</span><input v-model.number="item.maxFileSizeMb" class="input" type="number" min="1" max="20" required /></label>
      </div>
    </section>
    <div class="actions"><BaseButton variant="outline" icon="plus" @click="add">เพิ่มรายการ</BaseButton><span class="spacer" />
      <BaseButton variant="outline" :to="{ name: 'checklist.home' }">ยกเลิก</BaseButton>
      <BaseButton type="submit" icon="save" :disabled="saving || !form.items.length">{{ saving ? 'กำลังบันทึก…' : 'บันทึกแม่แบบ' }}</BaseButton>
    </div>
  </form>
</template>

<style scoped>
.editor{display:grid;gap:14px;max-width:1000px}.item-editor{display:grid;gap:14px}.item-editor h2{font-size:19px;margin:0}.types{border:1px solid var(--border);border-radius:8px;padding:8px 12px;display:flex;flex-wrap:wrap;gap:10px}.types legend{font-size:13px}.types label{white-space:nowrap}
</style>
