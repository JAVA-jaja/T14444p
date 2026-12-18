<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import PageHeader from '@/shared/ui/PageHeader.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import { toast, saveFailed, confirmDialog } from '@/shared/composables/useFeedback'
import { checklistApi, statusLabel } from '../service'

const route = useRoute()
const id = String(route.params.id)
const list = ref(null)
const loading = ref(true)
const error = ref('')
const busy = ref('')
async function load () {
  loading.value = true
  error.value = ''
  try { list.value = await checklistApi.get(id) } catch (e) { error.value = e.message }
  finally { loading.value = false }
}
async function change (item, checked, event) {
  busy.value = item.id
  try { list.value = await checklistApi.check(id, item.id, checked) }
  catch (e) { if (event) event.target.checked = item.checked; saveFailed(e) }
  finally { busy.value = '' }
}
async function upload (item, event) {
  const file = event.target.files?.[0]
  if (!file) return
  busy.value = item.id
  try { list.value = await checklistApi.upload(id, item.id, file); toast('ok', 'แนบไฟล์แล้ว') }
  catch (e) { saveFailed(e) }
  finally { busy.value = ''; event.target.value = '' }
}
async function remove (item) {
  if (!await confirmDialog({ title: 'ลบไฟล์แนบ?', danger: true, okLabel: 'ลบไฟล์', intro: item.originalFileName })) return
  busy.value = item.id
  try { list.value = await checklistApi.remove(id, item.id); toast('ok', 'ลบไฟล์แล้ว') }
  catch (e) { saveFailed(e) } finally { busy.value = '' }
}
async function download (item, sample = false) {
  try {
    if (sample) await checklistApi.itemSample(id, item.id, item.sampleFileName)
    else await checklistApi.download(id, item.id, item.originalFileName)
  } catch (e) { saveFailed(e) }
}
onMounted(load)
</script>

<template>
  <PageHeader title="รายการเอกสาร" sub="แนบ เปลี่ยน หรือลบไฟล์ และติ๊กรายการที่เตรียมเสร็จ"
    :crumbs="[{ label: 'ระบบเช็กลิสต์และเอกสาร', to: { name: 'checklist.home' } }, { label: 'รายการเอกสาร' }]">
    <template #actions><BaseButton variant="outline" icon="arrow-left" :to="{ name: 'checklist.home' }">กลับรายการ</BaseButton></template>
  </PageHeader>
  <StateBlock v-if="loading" kind="loading" title="กำลังโหลดรายการ…" />
  <StateBlock v-else-if="error" kind="error" title="โหลดรายการไม่สำเร็จ" :message="error"><BaseButton @click="load">ลองอีกครั้ง</BaseButton></StateBlock>
  <template v-else-if="list">
    <section class="card overview">
      <div class="row"><h2>{{ list.templateName }}</h2><span class="spacer" /><span class="chip" :class="list.status">{{ statusLabel(list.status) }}</span></div>
      <p class="t2">{{ list.certificateType }} · แม่แบบฉบับที่ {{ list.templateVersion }}</p>
      <p v-if="list.applicationId || list.certificateId" class="t2">{{ list.applicationId ? 'คำขอ ' + list.applicationId : '' }} {{ list.certificateId ? 'ใบรับรอง ' + list.certificateId : '' }}</p>
      <div class="progress"><span :style="{ width: list.progressPercent + '%' }" /></div>
      <p class="cap">เตรียมแล้ว {{ list.progressPercent }}%</p>
    </section>
    <section class="items">
      <article v-for="(item, index) in list.items" :key="item.id" class="card item">
        <div class="row"><span class="number">{{ index + 1 }}</span><h2>{{ item.name }}</h2><span class="spacer" />
          <span class="cap">{{ item.required ? 'รายการบังคับ' : 'ไม่บังคับ' }}</span>
        </div>
        <p v-if="item.description" class="t2">{{ item.description }}</p>
        <p class="cap">{{ item.fileRequired ? 'ต้องแนบไฟล์ก่อนติ๊ก' : 'ติ๊กได้เมื่อเตรียมพร้อม' }} · {{ item.acceptedTypes.join(', ') || 'ไม่รับไฟล์' }} · ไม่เกิน {{ item.maxFileSizeMb }} MB</p>
        <div v-if="item.originalFileName" class="file-info">ไฟล์แนบ <button class="text-button" @click="download(item)">{{ item.originalFileName }}</button>
          <BaseButton variant="ghost" size="sm" icon="trash" :disabled="busy === item.id" @click="remove(item)">ลบไฟล์</BaseButton>
        </div>
        <div class="row">
          <label v-if="item.acceptedTypes.length" class="upload-button">{{ item.fileId ? 'เปลี่ยนไฟล์' : 'แนบไฟล์' }}
            <input type="file" :accept="item.acceptedTypes.map(t => '.' + t).join(',')" :disabled="!!busy" @change="upload(item, $event)" />
          </label>
          <button v-if="item.sampleFileName" type="button" class="text-button" @click="download(item, true)">ดาวน์โหลดตัวอย่าง</button>
          <span class="spacer" />
          <label class="check"><input type="checkbox" :checked="item.checked" :disabled="!!busy" @change="change(item, $event.target.checked, $event)" /> เตรียมแล้ว</label>
        </div>
      </article>
    </section>
  </template>
</template>

<style scoped>
.overview{margin-bottom:16px}.overview h2,.item h2{font-size:20px;margin:0}.progress{height:9px;background:var(--border,#e4e6dc);border-radius:20px;overflow:hidden;margin-top:16px}.progress span{display:block;height:100%;background:#9cae4b}.chip{padding:4px 9px;border-radius:20px;background:#fff1d3;color:#805500;font-size:12px}.chip.ready{background:#e1f1e1;color:#32613b}.items{display:grid;gap:12px}.item p{margin:6px 0}.number{display:grid;place-items:center;width:28px;height:28px;border-radius:50%;background:#edf0d5}.file-info{display:flex;align-items:center;gap:8px;flex-wrap:wrap;margin:10px 0}.upload-button{padding:7px 12px;border:1px solid var(--border,#d9dfd7);border-radius:8px;cursor:pointer;font-size:14px}.upload-button input{max-width:190px;margin-left:8px}.text-button{border:0;background:none;color:#365d69;text-decoration:underline;font:inherit;cursor:pointer}
</style>
