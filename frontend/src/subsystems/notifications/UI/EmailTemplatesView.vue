<template>
  <div class="stack">
    <PageHeader
      title="เทมเพลตอีเมล"
      subtitle="แก้ไขหัวเรื่องและเนื้อหาอีเมลแจ้งเตือน พร้อมดูตัวอย่างก่อนบันทึก"
    />

    <DemoDataNotice v-if="isDemo" />

    <div class="card">
      <StateBlock v-if="loading" state="loading" message="กำลังโหลดเทมเพลต..." />
      <StateBlock v-else-if="error" state="error" :message="error" @retry="load" />

      <template v-else>
        <div class="grid2">
          <FormField label="เลือกประเภทเทมเพลต">
            <select v-model="selectedType" @change="selectTemplate">
              <option v-for="t in templates" :key="t.type" :value="t.type">
                {{ typeLabel(t.type) }} (v{{ t.version }})
              </option>
            </select>
          </FormField>
          <div>
            <div style="font-weight: 600; margin-bottom: 6px;">ตัวแปรที่ใช้ได้</div>
            <div style="display: flex; flex-wrap: wrap; gap: 6px;">
              <code v-for="v in ALLOWED_VARS" :key="v" class="badge">{{ formatVar(v) }}</code>
            </div>
          </div>
        </div>

        <FormField label="หัวเรื่องอีเมล (Subject)" style="margin-top: 12px;">
          <input v-model="form.subject" type="text" />
        </FormField>

        <FormField label="เนื้อหาอีเมล (HTML)" style="margin-top: 12px;">
          <textarea v-model="form.bodyHtml" rows="8" style="width: 100%; font-family: monospace;" />
        </FormField>

        <div style="margin-top: 16px; display: flex; justify-content: flex-end; gap: 8px;">
          <BaseButton variant="secondary" :loading="previewing" @click="onPreview">
            ดูตัวอย่าง
          </BaseButton>
          <BaseButton :loading="saving" @click="onSave">
            บันทึก
          </BaseButton>
        </div>
      </template>
    </div>

    <div v-if="previewHtml" class="card">
      <h3 style="margin-top: 0;">ตัวอย่างอีเมล: {{ previewSubject }}</h3>
      <div style="border: 1px solid #E2E8F0; border-radius: 6px; padding: 12px; background: #FFFFFF;" v-html="previewHtml" />
    </div>

    <div class="card">
      <h3 style="margin-top: 0;">ประวัติเวอร์ชัน</h3>
      <StateBlock v-if="!versions.length" state="empty" message="ยังไม่มีประวัติการแก้ไขเวอร์ชันก่อนหน้า" />
      <table v-else class="tbl">
        <thead>
          <tr>
            <th>เวอร์ชัน</th>
            <th>หัวเรื่อง</th>
            <th>ผู้แก้ไข</th>
            <th>แก้ไขเมื่อ</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="v in versions" :key="v.id">
            <td>v{{ v.version }}</td>
            <td>{{ v.subject }}</td>
            <td>{{ v.updatedBy }}</td>
            <td>{{ formatDate(v.updatedAt) }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import { toast } from '@/shared/composables/useFeedback'
import { getTemplates, getTemplateVersions, updateTemplate, previewTemplate } from '../services/notificationApi'

const ALLOWED_VARS = ['certNo', 'expiryDate', 'daysLeft', 'farmerName', 'actionUrl']
const TYPE_LABELS = {
  CERT_EXPIRY: 'ใบรับรองใกล้หมดอายุ',
  STATUS_CHANGE: 'สถานะคำขอเปลี่ยน',
  LAW_CHANGE: 'กฎหมายเปลี่ยนแปลง'
}

const loading = ref(false)
const saving = ref(false)
const previewing = ref(false)
const error = ref('')
const isDemo = ref(false)
const templates = ref([])
const versions = ref([])
const selectedType = ref('CERT_EXPIRY')
const previewSubject = ref('')
const previewHtml = ref('')

const form = reactive({
  subject: '',
  bodyHtml: ''
})

const typeLabel = type => TYPE_LABELS[type] || type
const formatVar = v => `{{${v}}}`
const formatDate = iso => (iso ? new Date(iso).toLocaleString('th-TH') : '-')

async function load () {
  loading.value = true
  error.value = ''
  try {
    const res = await getTemplates()
    templates.value = res.data || []
    isDemo.value = res.isDemo
    if (templates.value.length && !templates.value.some(t => t.type === selectedType.value)) {
      selectedType.value = templates.value[0].type
    }
    await selectTemplate()
  } catch (e) {
    error.value = e?.message || 'ไม่สามารถโหลดเทมเพลตได้'
  } finally {
    loading.value = false
  }
}

async function selectTemplate () {
  const found = templates.value.find(t => t.type === selectedType.value)
  if (found) {
    form.subject = found.subject || ''
    form.bodyHtml = found.bodyHtml || ''
  }
  previewHtml.value = ''
  versions.value = await getTemplateVersions(selectedType.value)
}

async function onPreview () {
  previewing.value = true
  try {
    const res = await previewTemplate(selectedType.value, {
      subject: form.subject,
      bodyHtml: form.bodyHtml
    })
    if (res?.ok) {
      previewSubject.value = res.subject
      previewHtml.value = res.html
    } else {
      toast('err', 'ไม่สามารถดูตัวอย่างได้', res?.message || 'กรุณาตรวจสอบตัวแปรในเทมเพลต')
    }
  } catch (e) {
    toast('err', 'ไม่สามารถดูตัวอย่างได้', e?.message || 'เกิดข้อผิดพลาด')
  } finally {
    previewing.value = false
  }
}

async function onSave () {
  saving.value = true
  try {
    const res = await updateTemplate(selectedType.value, {
      type: selectedType.value,
      subject: form.subject,
      bodyHtml: form.bodyHtml
    })
    if (res?.ok) {
      toast('ok', 'บันทึกเทมเพลตสำเร็จ', 'ระบบได้บันทึกเวอร์ชันใหม่เรียบร้อยแล้ว')
      await load()
    } else {
      toast('err', 'บันทึกเทมเพลตไม่สำเร็จ', res?.message || 'กรุณาตรวจสอบข้อมูล')
    }
  } catch (e) {
    toast('err', 'บันทึกเทมเพลตไม่สำเร็จ', e?.message || 'เกิดข้อผิดพลาดในการบันทึก')
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>
