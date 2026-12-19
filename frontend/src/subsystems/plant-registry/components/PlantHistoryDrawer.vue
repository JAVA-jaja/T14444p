<script setup>
import { watch, ref, nextTick } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import { fmtDT } from '@/shared/utils/format'
import { getStatusMeta } from '../services/plantService'

const props = defineProps({
  open: Boolean,
  plant: { type: Object, default: null },
  histories: { type: Array, default: () => [] },
  loading: Boolean,
  error: { type: String, default: '' }
})

const emit = defineEmits(['close', 'retry'])

const closeBtn = ref(null)

watch(() => props.open, async open => {
  if (open) {
    await nextTick()
    closeBtn.value?.focus()
  }
})

const FIELD_LABELS = {
  code: 'รหัสพันธุ์',
  name: 'ชื่อพันธุ์พืช',
  plantType: 'ชนิดพืช',
  status: 'สถานะพันธุ์',
  traits: 'ลักษณะประจำพันธุ์',
  origin: 'แหล่งกำเนิด',
  harvestPeriod: 'ระยะเวลาเก็บเกี่ยว',
  diseaseResistance: 'ความต้านทานโรค',
  legalRestrictions: 'ข้อจำกัดทางกฎหมาย',
  plantId: 'รหัสอ้างอิงพืช',
  photoUrls: 'รูปภาพประกอบ'
}

function actionMeta (action) {
  switch (action) {
    case 'CREATE':
      return { label: 'เพิ่มพันธุ์พืชใหม่', cls: 'b-sage' }
    case 'STATUS_CHANGE':
      return { label: 'เปลี่ยนสถานะพันธุ์', cls: 'b-warn' }
    case 'UPDATE':
      return { label: 'แก้ไขข้อมูล', cls: 'b-olive' }
    default:
      return { label: action || 'บันทึกข้อมูล', cls: 'b-neu' }
  }
}

function formatVal (field, val) {
  if (val === null || val === undefined || val === '') return '(ว่าง)'
  if (field === 'status') return getStatusMeta(String(val)).label
  if (field === 'photoUrls' && Array.isArray(val)) {
    return val.length ? `รูปภาพ ${val.length} รูป` : 'ไม่มีรูปภาพ'
  }
  if (Array.isArray(val)) return `${val.length} รายการ`
  return String(val)
}

function onKey (e) {
  if (e.key === 'Escape') emit('close')
}
</script>

<template>
  <div v-if="open" class="drawer-root" @click.self="emit('close')" @keydown="onKey">
    <aside
      class="drawer"
      role="dialog"
      aria-modal="true"
      aria-labelledby="history-drawer-title"
    >
      <div class="drawer-head">
        <div class="stack s8" style="gap:4px">
          <h2 id="history-drawer-title">ประวัติการแก้ไขข้อมูล</h2>
          <p v-if="plant" class="cap t2">{{ plant.name }} ({{ plant.code }})</p>
        </div>
        <button
          ref="closeBtn"
          type="button"
          class="icon-btn"
          aria-label="ปิดแผงประวัติ"
          @click="emit('close')"
        >
          <AppIcon name="x" />
        </button>
      </div>

      <div class="drawer-body">
        <StateBlock
          v-if="loading"
          kind="loading"
          title="กำลังโหลดประวัติการแก้ไข…"
          message="กรุณารอสักครู่"
        />

        <StateBlock
          v-else-if="error"
          kind="error"
          title="โหลดประวัติไม่สำเร็จ"
          :message="error"
        >
          <BaseButton icon="refresh" @click="emit('retry')">ลองใหม่</BaseButton>
        </StateBlock>

        <StateBlock
          v-else-if="!histories.length"
          title="ยังไม่มีการเปลี่ยนแปลงข้อมูล"
          message="เมื่อมีการเพิ่มหรือแก้ไขข้อมูลพันธุ์พืช ระบบจะบันทึกผู้แก้ไข เวลา ค่าเดิม และค่าใหม่ไว้ที่นี่"
        />

        <div v-else class="card tight" style="padding:0;overflow:hidden">
          <div class="timeline">
            <div
              v-for="(item, idx) in histories"
              :key="item.id || idx"
              :class="['tl-item', { cur: idx === 0 }]"
            >
              <span class="tl-dot" aria-hidden="true" />

              <div class="stack s8">
                <div class="row" style="justify-content:space-between;gap:8px">
                  <span :class="['badge', actionMeta(item.action).cls]">
                    {{ actionMeta(item.action).label }}
                  </span>
                  <span class="small muted num">{{ fmtDT(item.updatedAt) }}</span>
                </div>

                <div class="cap t2 row" style="gap:6px">
                  <AppIcon name="user" :size="14" />
                  <span>ผู้แก้ไข: <b style="color:var(--text)">{{ item.officerName || item.officerId || 'เจ้าหน้าที่' }}</b></span>
                </div>

                <div
                  v-if="item.changedData && Object.keys(item.changedData).length"
                  class="cmp"
                  style="grid-column:auto"
                >
                  <div
                    v-for="(diff, field) in item.changedData"
                    :key="field"
                    class="stack s8"
                  >
                    <span class="cap strong">{{ FIELD_LABELS[field] || field }}</span>
                    <div class="diff">
                      <div class="before">
                        <span class="small strong" style="display:block;color:var(--err)">ค่าเดิม</span>
                        <span>{{ formatVal(field, diff.old) }}</span>
                      </div>
                      <div class="after">
                        <span class="small strong" style="display:block;color:var(--ok)">ค่าใหม่</span>
                        <span>{{ formatVal(field, diff.new) }}</span>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div class="drawer-foot">
        <BaseButton variant="outline" @click="emit('close')">ปิดหน้าต่าง</BaseButton>
      </div>
    </aside>
  </div>
</template>

<style scoped>
.drawer-root {
  position: fixed;
  inset: 0;
  z-index: 100;
  background: var(--overlay);
  display: flex;
  justify-content: flex-end;
}

.drawer {
  width: min(560px, 100vw);
  height: 100%;
  background: var(--bg-2);
  box-shadow: var(--shadow-lg);
  display: flex;
  flex-direction: column;
}

.drawer-head {
  background: var(--bg);
  border-bottom: 1px solid var(--border);
  padding: 20px 24px;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.drawer-body {
  flex: 1;
  overflow-y: auto;
  padding: 20px 24px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.drawer-foot {
  background: var(--bg);
  border-top: 1px solid var(--border);
  padding: 16px 24px;
  display: flex;
  justify-content: flex-end;
}

.tl-item {
  grid-template-columns: 16px minmax(0, 1fr);
}
</style>
