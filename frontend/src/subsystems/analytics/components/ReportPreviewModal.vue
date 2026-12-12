<script setup>
import { ref, watch } from 'vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'

const props = defineProps({
  open: { type: Boolean, default: false },
  title: { type: String, default: 'ตัวอย่างเอกสาร' },
  conditions: { type: String, default: '' },
  sections: { type: Array, default: () => [] },
  data: { type: Object, default: null },
  format: { type: String, default: 'PDF' }, // 'PDF' | 'Excel'
  creator: { type: String, default: 'ผู้ใช้งานระบบ' },
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' },
  downloading: { type: Boolean, default: false }
})

const emit = defineEmits(['close', 'download', 'retry'])

const activeSheet = ref(0)
watch(() => props.sections, () => {
  activeSheet.value = 0
}, { deep: true })
</script>

<template>
  <div v-if="open" class="rpm-backdrop" @click.self="emit('close')">
    <div class="card rpm-modal stack">
      <div class="card-h">
        <div>
          <h3>{{ title }}</h3>
          <div class="small muted">รูปแบบ: {{ format }} · เงื่อนไข: {{ conditions || 'ข้อมูลส่วนบุคคล' }}</div>
        </div>
        <button type="button" class="btn btn-outline btn-sm" @click="emit('close')">ปิด</button>
      </div>

      <StateBlock v-if="loading" kind="loading" title="กำลังสร้างตัวอย่างเอกสาร..." />

      <StateBlock
        v-else-if="error"
        kind="error"
        title="ไม่สามารถโหลดตัวอย่างได้"
        :sub="error"
      >
        <template #actions>
          <BaseButton size="sm" @click="emit('retry')">ลองใหม่</BaseButton>
        </template>
      </StateBlock>

      <StateBlock
        v-else-if="!data || sections.length === 0"
        kind="empty"
        title="ไม่มีข้อมูลสำหรับแสดงตัวอย่าง"
        sub="กรุณาเลือกอย่างน้อย 1 ส่วนข้อมูล หรือเปลี่ยนเงื่อนไขตัวกรอง"
      />

      <template v-else>
        <!-- Excel Sheet Tabs -->
        <div v-if="format === 'Excel'" class="tabs" style="margin-bottom: 4px;">
          <button
            v-for="(sec, idx) in sections"
            :key="sec.key || sec"
            type="button"
            class="tab"
            :class="{ active: activeSheet === idx }"
            @click="activeSheet = idx"
          >
            ชีต {{ idx + 1 }}: {{ sec.label || sec }}
          </button>
        </div>

        <!-- A4 Paper Preview -->
        <div class="rpm-a4-wrap">
          <div class="rpm-a4 stack">
            <!-- Header -->
            <div class="rpm-doc-header">
              <div class="rpm-agency">
                <img
                  v-if="data.template?.logoPreviewUrl"
                  :src="data.template.logoPreviewUrl"
                  alt="โลโก้หน่วยงาน"
                  class="rpm-logo"
                >
                <div>
                  <strong>{{ data.template?.agencyName || 'กรมวิชาการเกษตร (ระบบสารสนเทศสิทธิพันธุ์พืช)' }}</strong>
                  <div class="small muted">{{ title }}</div>
                </div>
              </div>
              <div class="small muted" style="text-align: right;">
                <div>เลขที่: {{ data.reportNo || 'PREVIEW' }}</div>
                <div>วันที่: {{ data.createdAt }}</div>
                <div>ผู้สร้าง: {{ creator }}</div>
              </div>
            </div>

            <div class="rpm-cond small">
              <strong>เงื่อนไข:</strong> {{ conditions || 'ข้อมูลเฉพาะผู้ใช้งานที่เข้าสู่ระบบ' }}
            </div>

            <!-- Content -->
            <div class="rpm-body stack">
              <slot :active-sheet="activeSheet" />
            </div>

            <!-- Footer -->
            <div class="rpm-doc-footer small muted">
              {{ data.template?.footerText || 'เอกสารนี้สร้างจากระบบสารสนเทศสิทธิพันธุ์พืช (ข้อมูลสาธิต)' }}
            </div>
          </div>
        </div>
      </template>

      <div class="form-foot toolbar" style="justify-content: flex-end;">
        <BaseButton variant="outline" @click="emit('close')">ปิด</BaseButton>
        <BaseButton
          v-if="!loading && !error && data && sections.length > 0"
          icon="download"
          :disabled="downloading"
          @click="emit('download')"
        >
          {{ downloading ? 'กำลังสร้างไฟล์...' : 'สร้างและดาวน์โหลด' }}
        </BaseButton>
      </div>
    </div>
  </div>
</template>

<style scoped>
.rpm-backdrop {
  position: fixed;
  inset: 0;
  background: rgba(13, 50, 67, 0.55);
  z-index: 1000;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16px;
}
.rpm-modal {
  width: min(880px, 100%);
  max-height: 90vh;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}
.rpm-a4-wrap {
  overflow: auto;
  background: #f1f3ec;
  padding: 16px;
  border-radius: 8px;
  max-height: 60vh;
}
.rpm-a4 {
  width: 794px;
  min-height: 420px;
  margin: 0 auto;
  background: #fff;
  padding: 28px 32px;
  border-radius: 6px;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.08);
  color: #0D3243;
}
.rpm-doc-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  border-bottom: 2px solid #0D3243;
  padding-bottom: 12px;
}
.rpm-agency { display: flex; align-items: center; gap: 12px; }
.rpm-logo { width: 44px; height: 44px; object-fit: contain; }
.rpm-cond {
  background: #F7F8F3;
  padding: 8px 12px;
  border-radius: 6px;
}
.rpm-body { min-height: 180px; }
.rpm-doc-footer {
  border-top: 1px solid rgba(13, 50, 67, 0.15);
  padding-top: 10px;
  margin-top: 16px;
  text-align: center;
}
</style>
