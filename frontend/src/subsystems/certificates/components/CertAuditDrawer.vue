<script setup>
import { watch, ref, nextTick } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import { fmtDT } from '@/shared/utils/format'
import { toast } from '@/shared/composables/useFeedback'
import { certificateService } from '../services/certificateService'

const props = defineProps({
  open: Boolean,
  certificate: { type: Object, default: null },
  logs: { type: Array, default: () => [] },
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

function actionMeta (action) {
  switch (action) {
    case 'ISSUE': return { label: 'ออกใบรับรอง', cls: 'b-sage' }
    case 'RENEW': return { label: 'ต่ออายุใบรับรอง', cls: 'b-olive' }
    case 'SUSPEND': return { label: 'ระงับชั่วคราว', cls: 'b-warn' }
    case 'PROPOSE_REVOKE': return { label: 'เสนอเพิกถอน', cls: 'b-err' }
    case 'REVOKE': return { label: 'เพิกถอนถาวร', cls: 'b-err' }
    default: return { label: action || 'ดำเนินการ', cls: 'b-neu' }
  }
}

async function downloadEvidence (fileId) {
  try {
    await certificateService.downloadFile(fileId, `evidence-${fileId}`)
  } catch (e) {
    toast('err', 'ดาวน์โหลดหลักฐานไม่สำเร็จ', e?.message || 'ไม่สามารถดาวน์โหลดไฟล์ได้')
  }
}

function onKey (e) {
  if (e.key === 'Escape') emit('close')
}
</script>

<template>
  <div v-if="open" class="drawer-root" @click.self="emit('close')" @keydown="onKey">
    <aside class="drawer" role="dialog" aria-modal="true" aria-labelledby="cert-audit-title">
      <div class="drawer-head">
        <div class="stack s8" style="gap:4px">
          <h2 id="cert-audit-title">ประวัติการดำเนินการใบรับรอง</h2>
          <p v-if="certificate" class="cap t2 num">
            {{ certificate.certificateNumber }} · {{ certificate.farmerName }}
          </p>
        </div>
        <button ref="closeBtn" type="button" class="icon-btn" aria-label="ปิดหน้าต่าง" @click="emit('close')">
          <AppIcon name="x" />
        </button>
      </div>

      <div class="drawer-body">
        <StateBlock v-if="loading" kind="loading" title="กำลังโหลดประวัติการดำเนินการ…" />

        <StateBlock v-else-if="error" kind="error" title="โหลดประวัติไม่สำเร็จ" :message="error">
          <BaseButton icon="refresh" @click="emit('retry')">ลองใหม่</BaseButton>
        </StateBlock>

        <StateBlock
          v-else-if="!logs.length"
          title="ยังไม่มีประวัติการดำเนินการ"
          message="การออกใบ ต่ออายุ ระงับ หรือเพิกถอนจะถูกบันทึกที่นี่"
        />

        <div v-else class="card tight" style="padding:0;overflow:hidden">
          <div class="timeline">
            <div v-for="(log, idx) in logs" :key="log.id || idx" :class="['tl-item', { cur: idx === 0 }]">
              <span class="tl-dot" aria-hidden="true" />
              <div class="stack s8">
                <div class="row" style="justify-content:space-between;gap:8px">
                  <span :class="['badge', actionMeta(log.action).cls]">
                    {{ actionMeta(log.action).label }}
                  </span>
                  <span class="small muted num">{{ fmtDT(log.timestamp) }}</span>
                </div>

                <div class="cap t2 row" style="gap:6px">
                  <AppIcon name="user" :size="14" />
                  <span>ผู้ดำเนินการ: <b style="color:var(--text)">{{ log.officerName || log.officerId }}</b></span>
                </div>

                <p class="cap" style="background:var(--bg-2);padding:10px 12px;border-radius:var(--r-sm)">
                  {{ log.reason }}
                </p>

                <div v-if="log.evidenceFileId">
                  <BaseButton
                    variant="outline"
                    size="sm"
                    icon="file-text"
                    @click="downloadEvidence(log.evidenceFileId)"
                  >
                    ดาวน์โหลดไฟล์หลักฐาน
                  </BaseButton>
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
