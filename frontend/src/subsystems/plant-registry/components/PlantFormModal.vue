<script setup>
import { reactive, ref, watch, nextTick, onUnmounted } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import FormField from '@/shared/ui/FormField.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import { PLANT_STATUS_OPTIONS } from '../mocks/plantVarieties'
import { validatePhotoFile } from '../services/plantService'

const props = defineProps({
  open: Boolean,
  plant: { type: Object, default: null },
  saving: Boolean,
  serverError: { type: String, default: '' }
})

const emit = defineEmits(['close', 'submit'])

const isEdit = ref(false)
const firstInput = ref(null)
const fileInput = ref(null)

const form = reactive({
  code: '',
  name: '',
  plantType: '',
  status: 'NATIVE',
  traits: '',
  origin: '',
  harvestPeriod: '',
  diseaseResistance: '',
  legalRestrictions: '',
  version: null
})

const errors = reactive({
  code: '',
  name: '',
  plantType: '',
  status: '',
  traits: '',
  photos: ''
})

const summaryError = ref('')
const existingPhotos = ref([])
const removedPhotoSet = ref(new Set())
const newPhotos = ref([]) // [{ file, previewUrl }]

function revokeNewPreviews () {
  for (const p of newPhotos.value) {
    if (p.previewUrl) URL.revokeObjectURL(p.previewUrl)
  }
  newPhotos.value = []
}

function clearErrors () {
  errors.code = ''
  errors.name = ''
  errors.plantType = ''
  errors.status = ''
  errors.traits = ''
  errors.photos = ''
  summaryError.value = ''
}

watch(
  () => [props.open, props.plant],
  async ([isOpen]) => {
    if (!isOpen) {
      revokeNewPreviews()
      return
    }
    clearErrors()
    revokeNewPreviews()
    if (fileInput.value) fileInput.value.value = ''

    const p = props.plant
    if (p && p.id) {
      isEdit.value = true
      form.code = p.code || ''
      form.name = p.name || ''
      form.plantType = p.plantType || ''
      form.status = p.status || 'NATIVE'
      form.traits = p.traits || ''
      form.origin = p.origin || ''
      form.harvestPeriod = p.harvestPeriod || ''
      form.diseaseResistance = p.diseaseResistance || ''
      form.legalRestrictions = p.legalRestrictions || ''
      form.version = p.version ?? null
      existingPhotos.value = [...(p.photoUrls || [])]
      removedPhotoSet.value = new Set()
    } else {
      isEdit.value = false
      form.code = ''
      form.name = ''
      form.plantType = ''
      form.status = 'NATIVE'
      form.traits = ''
      form.origin = ''
      form.harvestPeriod = ''
      form.diseaseResistance = ''
      form.legalRestrictions = ''
      form.version = null
      existingPhotos.value = []
      removedPhotoSet.value = new Set()
    }
    await nextTick()
    firstInput.value?.focus()
  },
  { immediate: true }
)

onUnmounted(revokeNewPreviews)

function toggleRemoveExisting (url) {
  const next = new Set(removedPhotoSet.value)
  if (next.has(url)) next.delete(url)
  else next.add(url)
  removedPhotoSet.value = next
}

function onFilesSelected (e) {
  errors.photos = ''
  const files = Array.from(e.target.files || [])
  for (const file of files) {
    const err = validatePhotoFile(file)
    if (err) {
      errors.photos = err
      continue
    }
    newPhotos.value.push({
      file,
      previewUrl: URL.createObjectURL(file)
    })
  }
  if (fileInput.value) fileInput.value.value = ''
}

function removeNewPhoto (idx) {
  const removed = newPhotos.value.splice(idx, 1)[0]
  if (removed?.previewUrl) URL.revokeObjectURL(removed.previewUrl)
}

function validate () {
  clearErrors()
  if (!form.name.trim()) errors.name = 'ต้องระบุชื่อพันธุ์พืช'
  if (!form.plantType.trim()) errors.plantType = 'ต้องระบุชนิดพืช'
  if (!form.status) errors.status = 'ต้องระบุสถานะพันธุ์พืช'
  if (!form.traits.trim()) errors.traits = 'ต้องระบุลักษณะประจำพันธุ์'

  const hasError = Object.values(errors).some(Boolean)
  if (hasError) {
    summaryError.value = 'กรุณากรอกข้อมูลสำคัญให้ครบถ้วน'
    return false
  }
  return true
}

function handleSubmit () {
  if (!validate()) return

  emit('submit', {
    isEdit: isEdit.value,
    id: props.plant?.id || null,
    payload: {
      ...(isEdit.value ? { code: form.code.trim() } : {}),
      name: form.name.trim(),
      plantType: form.plantType.trim(),
      status: form.status,
      traits: form.traits.trim(),
      origin: form.origin.trim(),
      harvestPeriod: form.harvestPeriod.trim(),
      diseaseResistance: form.diseaseResistance.trim(),
      legalRestrictions: form.legalRestrictions.trim(),
      version: form.version,
      removePhotoUrls: [...removedPhotoSet.value]
    },
    photoFiles: newPhotos.value.map(p => p.file)
  })
}

function onKey (e) {
  if (e.key === 'Escape' && !props.saving) emit('close')
}
</script>

<template>
  <div
    v-if="open"
    class="modal-root"
    @click.self="!saving && emit('close')"
    @keydown="onKey"
  >
    <div
      class="modal plant-modal"
      role="dialog"
      aria-modal="true"
      aria-labelledby="plant-modal-title"
    >
      <div class="mh">
        <div class="mi"><AppIcon :name="isEdit ? 'pencil' : 'plus'" /></div>
        <h2 id="plant-modal-title">{{ isEdit ? 'แก้ไขข้อมูลพันธุ์พืช' : 'เพิ่มพันธุ์พืชใหม่' }}</h2>
        <button
          type="button"
          class="icon-btn"
          aria-label="ปิดหน้าต่าง"
          :disabled="saving"
          @click="emit('close')"
        >
          <AppIcon name="x" />
        </button>
      </div>

      <InfoBanner
        v-if="serverError || summaryError"
        tone="err"
        icon="alert-circle"
        :title="serverError || summaryError"
        message="กรุณาตรวจสอบข้อมูลในช่องที่มีเครื่องหมายสีแดง"
      />

      <form class="stack" novalidate @submit.prevent="handleSubmit">
        <div class="grid2">
          <FormField
            id="pf-code"
            label="รหัสพันธุ์พืช"
            :help="isEdit ? 'รหัสพันธุ์ไม่สามารถแก้ไขได้' : 'ระบบสร้างรหัส PV-xxx ให้อัตโนมัติเมื่อบันทึก'"
          >
            <input
              id="pf-code"
              :value="isEdit ? form.code : 'สร้างอัตโนมัติเมื่อบันทึก'"
              class="input"
              readonly
            />
          </FormField>

          <FormField id="pf-name" label="ชื่อพันธุ์พืช" required :error="errors.name">
            <input
              id="pf-name"
              ref="firstInput"
              v-model="form.name"
              class="input"
              placeholder="เช่น ข้าวไรซ์เบอร์รี่"
            />
          </FormField>
        </div>

        <div class="grid2">
          <FormField id="pf-type" label="ชนิดพืช" required :error="errors.plantType">
            <input
              id="pf-type"
              v-model="form.plantType"
              class="input"
              placeholder="เช่น ข้าว, ข้าวโพด, ผลไม้"
            />
          </FormField>

          <FormField id="pf-status" label="สถานะพันธุ์พืช" required :error="errors.status">
            <select id="pf-status" v-model="form.status" class="select">
              <option v-for="opt in PLANT_STATUS_OPTIONS" :key="opt.value" :value="opt.value">
                {{ opt.label }}
              </option>
            </select>
          </FormField>
        </div>

        <FormField id="pf-traits" label="ลักษณะประจำพันธุ์" required :error="errors.traits">
          <textarea
            id="pf-traits"
            v-model="form.traits"
            class="textarea"
            placeholder="ระบุลักษณะเด่นของเมล็ด ลำต้น ใบ หรือผลผลิต..."
          />
        </FormField>

        <div class="grid2">
          <FormField id="pf-origin" label="แหล่งกำเนิด">
            <input
              id="pf-origin"
              v-model="form.origin"
              class="input"
              placeholder="เช่น ศูนย์วิจัยข้าว..."
            />
          </FormField>

          <FormField id="pf-harvest" label="ระยะเวลาเก็บเกี่ยว">
            <input
              id="pf-harvest"
              v-model="form.harvestPeriod"
              class="input"
              placeholder="เช่น 120 วัน"
            />
          </FormField>
        </div>

        <FormField id="pf-disease" label="ความต้านทานโรคและแมลง">
          <input
            id="pf-disease"
            v-model="form.diseaseResistance"
            class="input"
            placeholder="เช่น ต้านทานโรคใบไหม้ระดับปานกลาง"
          />
        </FormField>

        <FormField id="pf-legal" label="ข้อจำกัดทางกฎหมาย">
          <textarea
            id="pf-legal"
            v-model="form.legalRestrictions"
            class="textarea"
            style="min-height:84px"
            placeholder="ระบุเงื่อนไขการคุ้มครองสิทธิ หรือข้อจำกัดสำหรับพันธุ์ควบคุม..."
          />
        </FormField>

        <FormField
          id="pf-photos"
          label="รูปภาพพันธุ์พืช"
          help="รองรับไฟล์ JPG หรือ PNG ขนาดไม่เกิน 5MB ต่อไฟล์"
          :error="errors.photos"
        >
          <input
            id="pf-photos"
            ref="fileInput"
            type="file"
            accept=".jpg,.jpeg,.png,image/jpeg,image/png"
            multiple
            class="input"
            style="padding:8px 12px"
            @change="onFilesSelected"
          />

          <div v-if="existingPhotos.length || newPhotos.length" class="photo-grid">
            <div
              v-for="(url, idx) in existingPhotos"
              :key="`old-${idx}`"
              :class="['photo-item', { removed: removedPhotoSet.has(url) }]"
            >
              <img :src="url" alt="รูปภาพเดิมของพันธุ์พืช" />
              <button
                type="button"
                class="photo-act"
                @click="toggleRemoveExisting(url)"
              >
                {{ removedPhotoSet.has(url) ? 'ยกเลิกลบ' : 'ลบรูป' }}
              </button>
            </div>

            <div
              v-for="(item, idx) in newPhotos"
              :key="`new-${idx}`"
              class="photo-item"
            >
              <img :src="item.previewUrl" :alt="item.file.name" />
              <button
                type="button"
                class="photo-act"
                @click="removeNewPhoto(idx)"
              >
                นำออก
              </button>
            </div>
          </div>
        </FormField>

        <div class="mf">
          <BaseButton variant="outline" :disabled="saving" @click="emit('close')">
            ยกเลิก
          </BaseButton>
          <BaseButton
            type="submit"
            :icon="saving ? 'loader' : 'save'"
            :icon-spin="saving"
            :disabled="saving"
          >
            {{ saving ? 'กำลังบันทึก…' : 'บันทึกข้อมูล' }}
          </BaseButton>
        </div>
      </form>
    </div>
  </div>
</template>

<style scoped>
.plant-modal {
  width: min(740px, 100%);
}

.photo-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(112px, 1fr));
  gap: 10px;
  margin-top: 8px;
}

.photo-item {
  position: relative;
  border: 1px solid var(--border);
  border-radius: var(--r-md);
  overflow: hidden;
  background: var(--bg-2);
}

.photo-item.removed {
  opacity: 0.45;
  border-color: var(--err);
}

.photo-item img {
  width: 100%;
  height: 82px;
  object-fit: cover;
  display: block;
}

.photo-act {
  width: 100%;
  border: 0;
  border-top: 1px solid var(--border);
  background: var(--bg);
  color: var(--text);
  font-size: 12px;
  font-weight: 600;
  padding: 5px 6px;
  cursor: pointer;
}

.photo-act:hover {
  background: var(--bg-2);
}
</style>
