<script setup>
import { ref, onMounted } from 'vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import { toast } from '@/shared/composables/useFeedback'
import { fetchTemplateSettings, saveTemplateSettings, resetTemplateSettings } from '../services/analyticsApi'

const form = ref({
  agencyName: '',
  logoName: '',
  logoPreviewUrl: '',
  footerText: '',
  templateType: 'executive',
  includeExecutiveNote: true,
  executiveNote: 'สรุปผลการดำเนินงานตามตัวชี้วัดหลักของกรมวิชาการเกษตร'
})
const templateTypes = [
  { value: 'executive', label: 'รายงานสรุปผู้บริหารรายเดือน (PDF / Excel)', locked: ['หัวเรื่องและตราหน่วยงาน', 'ตารางสรุป KPI หลัก 5 ตัว', 'ลายเซ็นผู้รับรองรายงาน'] },
  { value: 'sla', label: 'รายงานประสิทธิภาพ SLA รายไตรมาส (PDF)', locked: ['เป้าหมายตั้งต้น (ล็อก)', 'เวลามัธยฐานแต่ละขั้นตอน', 'อัตราเกิน SLA'] },
  { value: 'farmer', label: 'เอกสารสรุปสำหรับเกษตรกร (PDF)', locked: ['ข้อมูลผู้ยื่นคำขอ', 'สถานะคำขอและวันนัดหมาย', 'ช่องทางติดต่อเจ้าหน้าที่'] }
]
const logoError = ref('')
const saving = ref(false)

onMounted(async () => {
  form.value = await fetchTemplateSettings()
})

function onFileChange (e) {
  logoError.value = ''
  const file = e.target.files?.[0]
  if (!file) return

  const validTypes = ['image/png', 'image/jpeg', 'image/svg+xml']
  if (!validTypes.includes(file.type)) {
    logoError.value = 'รองรับเฉพาะไฟล์โลโก้ PNG, JPG หรือ SVG เท่านั้น'
    return
  }
  if (file.size > 2 * 1024 * 1024) {
    logoError.value = 'ขนาดไฟล์โลโก้ต้องไม่เกิน 2 MB'
    return
  }

  form.value.logoName = file.name
  form.value.logoPreviewUrl = URL.createObjectURL(file)
}

async function onSave () {
  if (!form.value.agencyName.trim()) {
    toast('err', 'กรุณาระบุชื่อหน่วยงาน')
    return
  }
  if (logoError.value) {
    toast('err', 'กรุณาแก้ไขไฟล์โลโก้ให้ถูกต้องก่อนบันทึก')
    return
  }
  saving.value = true
  try {
    await saveTemplateSettings(form.value)
    toast('ok', 'บันทึกแล้ว มีผลกับรายงานที่สร้างหลังจากนี้')
  } finally {
    saving.value = false
  }
}

async function onReset () {
  logoError.value = ''
  form.value = await resetTemplateSettings()
  toast('info', 'คืนค่าแม่แบบเริ่มต้นเรียบร้อยแล้ว')
}
</script>

<template>
  <PageHeader
    title="ตั้งค่าแม่แบบรายงาน"
    sub="กำหนดชื่อหน่วยงาน โลโก้ และข้อความท้ายรายงานสำหรับเอกสารส่งออก"
    :crumbs="[{ label: 'ระบบรายงานและสถิติ', to: { name: 'analytics.home' } }, { label: 'ตั้งค่าแม่แบบรายงาน' }]"
  />

  <DemoDataNotice />

  <div class="grid2">
    <div class="card stack">
      <div class="card-h"><h3>ข้อมูลแม่แบบ</h3></div>

      <FormField label="เลือกแม่แบบตามประเภทเอกสาร">
        <select v-model="form.templateType" class="input">
          <option v-for="t in templateTypes" :key="t.value" :value="t.value">{{ t.label }}</option>
        </select>
      </FormField>

      <div class="preview-box stack">
        <strong class="small">ส่วนเนื้อหาบังคับ (ล็อก — แก้ไขไม่ได้ตามมาตรฐานองค์กร)</strong>
        <ul class="small muted" style="margin: 0; padding-left: 18px;">
          <li v-for="sec in templateTypes.find(t => t.value === form.templateType)?.locked" :key="sec">
            🔒 {{ sec }}
          </li>
        </ul>
      </div>

      <FormField label="ส่วนเนื้อหาเสริม (แก้ไขได้)">
        <label class="check" style="margin-bottom: 6px;">
          <input v-model="form.includeExecutiveNote" type="checkbox">
          <span>แสดงหมายเหตุประกอบรายงาน</span>
        </label>
        <input v-if="form.includeExecutiveNote" v-model="form.executiveNote" type="text" class="input" placeholder="ระบุหมายเหตุ...">
      </FormField>

      <FormField label="ชื่อหน่วยงาน (ใช้เมื่อรายงานออกในนามหน่วยงาน)" required>
        <input v-model="form.agencyName" type="text" class="input" placeholder="ระบุชื่อหน่วยงาน">
      </FormField>

      <FormField label="อัปโหลดโลโก้ (PNG, JPG, SVG ไม่เกิน 2 MB)" :error="logoError">
        <div class="toolbar">
          <label class="btn btn-outline btn-sm" style="cursor: pointer;">
            เลือกไฟล์
            <input type="file" accept=".png,.jpg,.jpeg,.svg" style="display: none;" @change="onFileChange">
          </label>
          <span class="small muted">{{ form.logoName || 'ยังไม่ได้เลือกไฟล์' }}</span>
        </div>
      </FormField>

      <FormField label="ข้อความท้ายรายงาน">
        <textarea v-model="form.footerText" class="textarea" rows="3" placeholder="ระบุข้อความท้ายรายงาน" />
      </FormField>

      <div class="form-foot toolbar">
        <BaseButton icon="save" :disabled="saving" @click="onSave">
          {{ saving ? 'กำลังบันทึก...' : 'บันทึก' }}
        </BaseButton>
        <BaseButton variant="outline" :disabled="saving" @click="onReset">
          คืนค่าเริ่มต้น
        </BaseButton>
      </div>
    </div>

    <div class="card stack">
      <div class="card-h"><h3>ตัวอย่างแม่แบบรายงาน</h3></div>
      <div class="preview-box">
        <div class="preview-head">
          <img v-if="form.logoPreviewUrl" :src="form.logoPreviewUrl" alt="Logo" class="preview-logo">
          <svg v-else-if="form.logoName" class="preview-logo" viewBox="0 0 48 48" fill="none" xmlns="http://www.w3.org/2000/svg" aria-label="โลโก้หน่วยงาน">
            <rect width="48" height="48" rx="8" fill="#0D3243" />
            <path d="M24 12C18 16 16 22 18 29C22 28 27 25 30 19C31 16 28 13 24 12Z" fill="#8EBD9D" />
            <path d="M24 22V36" stroke="#FFF5D1" stroke-width="2.5" stroke-linecap="round" />
          </svg>
          <div v-else class="preview-logo-placeholder">LOGO</div>
          <div>
            <strong>{{ form.agencyName || 'ชื่อหน่วยงาน' }}</strong>
            <div class="small muted">รายงานสรุปข้อมูลระบบสารสนเทศสิทธิพันธุ์พืช</div>
          </div>
        </div>
        <div class="preview-body muted small">
          เนื้อหารายงานจะแสดงที่นี่
        </div>
        <div class="preview-foot small muted">
          {{ form.footerText || 'ข้อความท้ายรายงาน' }}
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.preview-box {
  border: 1px solid #d9dfd3;
  border-radius: 8px;
  padding: 16px;
  background: #fff;
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.preview-head { display: flex; align-items: center; gap: 12px; border-bottom: 1px solid #ecefe6; padding-bottom: 12px; }
.preview-logo { width: 48px; height: 48px; object-fit: contain; }
.preview-logo-placeholder {
  width: 48px; height: 48px; border-radius: 6px;
  background: #0D3243; color: #fff; font-size: 11px; font-weight: 700;
  display: flex; align-items: center; justify-content: center;
}
.preview-body { min-height: 120px; display: flex; align-items: center; justify-content: center; border: 1px dashed #d9dfd3; border-radius: 6px; }
.preview-foot { border-top: 1px solid #ecefe6; padding-top: 8px; }
</style>
