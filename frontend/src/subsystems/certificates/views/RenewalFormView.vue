<script setup>
import { ref, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import FormField from '@/shared/ui/FormField.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import { useSession } from '@/shared/auth/session'
import { toast, saveFailed } from '@/shared/composables/useFeedback'
import { fmtD } from '@/shared/utils/format'
import CertStatusBadge from '../components/CertStatusBadge.vue'
import { certificateService, validateAttachmentFile } from '../services/certificateService'

const route = useRoute()
const router = useRouter()
const { state } = useSession()

const prefill = ref(null)
const loading = ref(true)
const loadError = ref('')
const conflictMessage = ref('')

const plantingArea = ref('')
const notes = ref('')
const attachments = ref([])
const dragging = ref(false)
const fileInput = ref(null)

const areaError = ref('')
const fileError = ref('')
const submitError = ref('')
const submitting = ref(false)

async function loadPrefill () {
  loading.value = true
  loadError.value = ''
  conflictMessage.value = ''
  try {
    const data = await certificateService.getRenewalPrefill(String(route.params.id))
    prefill.value = data
    plantingArea.value = data.plantingArea || ''
  } catch (e) {
    prefill.value = null
    if (e?.status === 409) {
      conflictMessage.value = e.message || 'สถานะปัจจุบันไม่สามารถดำเนินการนี้ได้'
    } else {
      loadError.value = e?.message || 'ไม่สามารถโหลดข้อมูลใบรับรองได้'
    }
  } finally {
    loading.value = false
  }
}

function addFiles (fileList) {
  fileError.value = ''
  const files = Array.from(fileList || [])
  for (const f of files) {
    const err = validateAttachmentFile(f)
    if (err) {
      fileError.value = err
      continue
    }
    attachments.value.push(f)
  }
}

function onFileChange (e) {
  addFiles(e.target.files)
  if (fileInput.value) fileInput.value.value = ''
}

function onDrop (e) {
  dragging.value = false
  addFiles(e.dataTransfer?.files)
}

function removeFile (idx) {
  attachments.value.splice(idx, 1)
}

async function handleSubmit () {
  areaError.value = ''
  fileError.value = ''
  submitError.value = ''

  if (!plantingArea.value.trim()) {
    areaError.value = 'กรุณาระบุพื้นที่เพาะปลูก'
    submitError.value = 'กรุณากรอกข้อมูลสำคัญให้ครบถ้วน'
    return
  }

  for (const f of attachments.value) {
    const err = validateAttachmentFile(f)
    if (err) {
      fileError.value = err
      submitError.value = err
      return
    }
  }

  submitting.value = true
  try {
    await certificateService.submitRenewal(String(route.params.id), {
      plantingArea: plantingArea.value.trim(),
      notes: notes.value.trim(),
      attachments: attachments.value
    })
    toast('ok', 'ส่งคำร้องขอต่ออายุเรียบร้อยแล้ว', 'เจ้าหน้าที่จะตรวจสอบคำร้องของคุณในขั้นตอนถัดไป')
    router.push({ name: 'cert.my' })
  } catch (e) {
    submitError.value = e?.message || 'ส่งคำร้องขอต่ออายุไม่สำเร็จ'
    saveFailed(e)
  } finally {
    submitting.value = false
  }
}

watch(() => route.params.id, loadPrefill)
watch(() => state.simulate.searchError, loadPrefill)
onMounted(loadPrefill)
</script>

<template>
  <PageHeader
    title="แบบฟอร์มขอต่ออายุใบรับรอง"
    sub="ตรวจสอบข้อมูลเดิมที่ระบบดึงให้อัตโนมัติ ปรับปรุงพื้นที่เพาะปลูก และแนบเอกสารประกอบ"
    :crumbs="[
      { label: 'คลังใบรับรองของฉัน', to: { name: 'cert.my' } },
      { label: 'ขอต่ออายุใบรับรอง' }
    ]"
  >
    <template #actions>
      <BaseButton variant="outline" icon="arrow-left" :to="{ name: 'cert.my' }">
        กลับไปคลังใบรับรอง
      </BaseButton>
    </template>
  </PageHeader>

  <DemoDataNotice />

  <StateBlock v-if="loading" kind="loading" title="กำลังดึงข้อมูลใบรับรองเดิม…" />

  <StateBlock
    v-else-if="conflictMessage"
    kind="lock"
    title="ไม่สามารถยื่นขอต่ออายุได้"
    :message="conflictMessage"
  >
    <BaseButton variant="outline" icon="arrow-left" :to="{ name: 'cert.my' }">
      กลับไปคลังใบรับรองของฉัน
    </BaseButton>
  </StateBlock>

  <StateBlock
    v-else-if="loadError"
    kind="error"
    title="โหลดข้อมูลไม่สำเร็จ"
    :message="loadError"
  >
    <BaseButton icon="refresh" @click="loadPrefill">ลองใหม่</BaseButton>
    <BaseButton variant="outline" :to="{ name: 'cert.my' }">กลับไปคลังใบรับรอง</BaseButton>
  </StateBlock>

  <template v-else-if="prefill">
    <InfoBanner
      tone="info"
      icon="info"
      title="ระบบดึงข้อมูลจากใบรับรองเดิมให้อัตโนมัติ กรุณาตรวจสอบและอัปเดตข้อมูล"
    />

    <InfoBanner
      v-if="submitError"
      tone="err"
      icon="alert-circle"
      :title="submitError"
    />

    <form class="card stack" novalidate @submit.prevent="handleSubmit">
      <fieldset class="fsec">
        <legend>ข้อมูลอ้างอิงจากใบรับรองเดิม (อ่านอย่างเดียว)</legend>
        <div class="grid2">
          <FormField id="rf-num" label="เลขที่ใบรับรองเดิม">
            <input id="rf-num" class="input" :value="prefill.certificateNumber" readonly />
          </FormField>

          <FormField id="rf-farmer" label="ชื่อเกษตรกรผู้ได้รับรอง">
            <input id="rf-farmer" class="input" :value="prefill.farmerName" readonly />
          </FormField>
        </div>

        <div class="grid2">
          <FormField id="rf-variety" label="พันธุ์พืช">
            <input id="rf-variety" class="input" :value="prefill.varietyName" readonly />
          </FormField>

          <FormField id="rf-exp" label="วันหมดอายุเดิม">
            <div class="row" style="gap:10px;min-height:44px">
              <span class="num strong">{{ fmtD(prefill.expiryDate) }}</span>
              <CertStatusBadge :status="prefill.status" />
            </div>
          </FormField>
        </div>
      </fieldset>

      <fieldset class="fsec">
        <legend>ข้อมูลที่ขอปรับปรุงและเอกสารประกอบ</legend>

        <FormField id="rf-area" label="พื้นที่เพาะปลูก" required :error="areaError">
          <input
            id="rf-area"
            v-model="plantingArea"
            class="input"
            placeholder="เช่น 15 ไร่ อ.เมือง จ.นครราชสีมา"
          />
        </FormField>

        <FormField id="rf-notes" label="หมายเหตุเพิ่มเติมถึงเจ้าหน้าที่ (ไม่บังคับ)">
          <textarea
            id="rf-notes"
            v-model="notes"
            class="textarea"
            placeholder="ระบุข้อมูลเพิ่มเติมเกี่ยวกับแปลงเพาะปลูกหรือการต่ออายุ..."
          />
        </FormField>

        <FormField
          id="rf-files"
          label="แนบเอกสารประกอบคำร้อง"
          help="รองรับไฟล์ PDF หรือ JPG/PNG ขนาดไม่เกิน 10MB ต่อไฟล์"
          :error="fileError"
        >
          <div
            :class="['dropzone', { dragging }]"
            @dragover.prevent="dragging = true"
            @dragleave.prevent="dragging = false"
            @drop.prevent="onDrop"
          >
            <AppIcon name="file-plus" :size="24" />
            <p class="strong">ลากและวางไฟล์ที่นี่ หรือกดเลือกไฟล์จากเครื่อง</p>
            <p class="small muted">PDF, JPG, PNG (สูงสุด 10MB ต่อไฟล์)</p>
            <input
              id="rf-files"
              ref="fileInput"
              type="file"
              multiple
              accept=".pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png"
              class="sr"
              @change="onFileChange"
            />
            <BaseButton type="button" variant="outline" size="sm" @click="fileInput?.click()">
              เลือกไฟล์แนบ
            </BaseButton>
          </div>

          <div v-if="attachments.length" class="stack s8" style="margin-top:8px">
            <div v-for="(file, idx) in attachments" :key="`${file.name}-${idx}`" class="file-row">
              <div class="row" style="gap:8px;min-width:0">
                <AppIcon name="file-text" :size="16" />
                <span class="cap strong" style="overflow-wrap:anywhere">{{ file.name }}</span>
                <span class="small muted num">({{ (file.size / 1024).toFixed(1) }} KB)</span>
              </div>
              <button type="button" class="icon-btn" aria-label="นำไฟล์ออก" @click="removeFile(idx)">
                <AppIcon name="trash" :size="16" />
              </button>
            </div>
          </div>
        </FormField>
      </fieldset>

      <div class="form-foot">
        <BaseButton variant="outline" :disabled="submitting" :to="{ name: 'cert.my' }">
          ยกเลิก
        </BaseButton>
        <BaseButton
          type="submit"
          :icon="submitting ? 'loader' : 'check'"
          :icon-spin="submitting"
          :disabled="submitting"
        >
          {{ submitting ? 'กำลังส่งคำร้อง…' : 'ยืนยันส่งคำร้องต่ออายุ' }}
        </BaseButton>
      </div>
    </form>
  </template>
</template>

<style scoped>
.dropzone {
  border: 2px dashed var(--border-s);
  border-radius: var(--r-md);
  background: var(--bg-2);
  padding: 24px 16px;
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  gap: 8px;
  transition: border-color 0.15s ease, background 0.15s ease;
}

.dropzone.dragging {
  border-color: var(--olive);
  background: var(--olive-bg);
}

.file-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 8px 12px;
  border: 1px solid var(--border);
  border-radius: var(--r-sm);
  background: var(--bg);
}
</style>
