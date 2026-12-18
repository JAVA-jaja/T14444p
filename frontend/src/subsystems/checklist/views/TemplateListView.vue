<script setup>
import { onMounted, ref } from 'vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import { toast, saveFailed } from '@/shared/composables/useFeedback'
import { checklistApi } from '../service'

const templates = ref([])
const loading = ref(true)
const error = ref('')
const busy = ref('')
async function load () {
  loading.value = true
  error.value = ''
  try { templates.value = await checklistApi.templates() } catch (e) { error.value = e.message }
  finally { loading.value = false }
}
function replace (updated) {
  const i = templates.value.findIndex(t => t.id === updated.id)
  if (i >= 0) templates.value.splice(i, 1, updated)
}
async function toggle (template) {
  busy.value = template.id
  try {
    await checklistApi.setActive(template.id, !template.active)
    await load()
    toast('ok', 'ปรับสถานะแม่แบบแล้ว')
  } catch (e) { saveFailed(e) } finally { busy.value = '' }
}
async function sample (template, item, event) {
  const file = event.target.files?.[0]
  if (!file) return
  busy.value = item.id
  try { replace(await checklistApi.sample(template.id, item.id, file)); toast('ok', 'บันทึกไฟล์ตัวอย่างแล้ว') }
  catch (e) { saveFailed(e) } finally { busy.value = ''; event.target.value = '' }
}
async function download (template, item) {
  try { await checklistApi.sampleDownload(template.id, item.id, item.sampleFileName) } catch (e) { saveFailed(e) }
}
onMounted(load)
</script>

<template>
  <PageHeader title="แม่แบบเช็กลิสต์และเอกสาร" sub="กำหนดรายการเอกสารและเงื่อนไขไฟล์สำหรับเกษตรกร"
    :crumbs="[{ label: 'ระบบเช็กลิสต์และเอกสาร' }, { label: 'แม่แบบเช็กลิสต์' }]">
    <template #actions><BaseButton icon="plus" :to="{ name: 'checklist.template' }">สร้างแม่แบบ</BaseButton></template>
  </PageHeader>
  <StateBlock v-if="loading" kind="loading" title="กำลังโหลดแม่แบบ…" />
  <StateBlock v-else-if="error" kind="error" title="โหลดแม่แบบไม่สำเร็จ" :message="error"><BaseButton @click="load">ลองอีกครั้ง</BaseButton></StateBlock>
  <StateBlock v-else-if="!templates.length" title="ยังไม่มีแม่แบบ" message="สร้างแม่แบบเพื่อให้เกษตรกรเริ่มเตรียมเอกสารได้" />
  <div v-else class="templates">
    <article v-for="template in templates" :key="template.id" class="card">
      <div class="row"><div><h2>{{ template.name }}</h2><p class="t2">{{ template.certificateType }} · ฉบับที่ {{ template.version }}</p></div>
        <span class="spacer" /><span class="chip" :class="{ active: template.active }">{{ template.active ? 'เปิดใช้งาน' : 'ปิดใช้งาน' }}</span>
      </div>
      <details>
        <summary>รายการเอกสาร {{ template.items.length }} รายการ</summary>
        <ol class="items">
          <li v-for="item in template.items" :key="item.id">
            <strong>{{ item.name }}</strong> <span class="cap">{{ item.required ? 'บังคับ' : 'ไม่บังคับ' }} · {{ item.fileRequired ? 'ต้องแนบไฟล์' : 'แนบไฟล์ได้' }}</span>
            <p v-if="item.description" class="t2">{{ item.description }}</p>
            <p class="cap">{{ item.acceptedTypes.join(', ') || 'ไม่รับไฟล์' }} · ไม่เกิน {{ item.maxFileSizeMb }} MB</p>
            <div class="row">
              <button v-if="item.sampleFileName" class="text-button" type="button" @click="download(template, item)">ดาวน์โหลดตัวอย่าง {{ item.sampleFileName }}</button>
              <label v-if="item.acceptedTypes.length" class="file-button">แนบไฟล์ตัวอย่าง
                <input type="file" :accept="item.acceptedTypes.map(x => '.' + x).join(',')" :disabled="!!busy" @change="sample(template, item, $event)" />
              </label>
            </div>
          </li>
        </ol>
      </details>
      <div class="actions">
        <BaseButton variant="outline" size="sm" icon="pencil" :to="{ name: 'checklist.template', params: { id: template.id } }">สร้างฉบับใหม่</BaseButton>
        <BaseButton variant="ghost" size="sm" :disabled="!!busy" @click="toggle(template)">{{ template.active ? 'ปิดใช้งาน' : 'เปิดใช้งาน' }}</BaseButton>
      </div>
    </article>
  </div>
</template>

<style scoped>
.templates{display:grid;gap:14px}.card h2{font-size:21px;margin:0}.card p{margin:5px 0}.chip{border-radius:20px;padding:4px 10px;background:#eee;color:#555;font-size:12px}.chip.active{background:#e1f1e1;color:#32613b}details{margin:14px 0;border-top:1px solid var(--border);padding-top:10px}summary{cursor:pointer;font-weight:600}.items{padding-left:24px}.items li{padding:8px 0;border-bottom:1px solid var(--border)}.file-button,.text-button{font:inherit;font-size:13px;color:#365d69;cursor:pointer;text-decoration:underline}.file-button input{max-width:185px;font:inherit}.text-button{background:none;border:0;padding:0}
</style>
