<script setup>
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import { fmtD } from '@/shared/utils/format'
import CertStatusBadge from './CertStatusBadge.vue'

defineProps({
  open: Boolean,
  loading: Boolean,
  error: { type: String, default: '' },
  chain: { type: Object, default: () => ({ certificates: [], renewals: [] }) }
})

const emit = defineEmits(['close', 'retry'])

function onKey (e) {
  if (e.key === 'Escape') emit('close')
}
</script>

<template>
  <div v-if="open" class="modal-root" @click.self="emit('close')" @keydown="onKey">
    <div class="modal" style="width:min(680px,100%)" role="dialog" aria-modal="true" aria-labelledby="chain-title">
      <div class="mh">
        <div class="mi"><AppIcon name="git-branch" /></div>
        <h2 id="chain-title">สายประวัติใบรับรอง (ฉบับเดิมถึงฉบับใหม่)</h2>
        <button type="button" class="icon-btn" aria-label="ปิดหน้าต่าง" @click="emit('close')">
          <AppIcon name="x" />
        </button>
      </div>

      <StateBlock v-if="loading" kind="loading" title="กำลังโหลดสายใบรับรอง…" />

      <StateBlock v-else-if="error" kind="error" title="โหลดสายใบรับรองไม่สำเร็จ" :message="error">
        <BaseButton icon="refresh" @click="emit('retry')">ลองใหม่</BaseButton>
      </StateBlock>

      <StateBlock
        v-else-if="!chain.certificates?.length"
        title="ไม่พบสายประวัติใบรับรอง"
      />

      <div v-else class="card tight" style="padding:0;overflow:hidden">
        <div class="timeline">
          <div
            v-for="(cert, idx) in chain.certificates"
            :key="cert.id"
            :class="['tl-item', { cur: idx === chain.certificates.length - 1 }]"
            style="grid-template-columns:16px minmax(0,1fr)"
          >
            <span class="tl-dot" aria-hidden="true" />
            <div class="stack s8">
              <div class="row" style="justify-content:space-between;gap:8px">
                <strong class="num">{{ cert.certificateNumber }}</strong>
                <CertStatusBadge :status="cert.status" />
              </div>

              <div class="cap t2">
                พันธุ์พืช: <b style="color:var(--text)">{{ cert.varietyName }}</b> ·
                พื้นที่: {{ cert.plantingArea }}
              </div>

              <div class="row cap t2 num" style="gap:16px">
                <span>วันเริ่มรับรอง: <b>{{ fmtD(cert.validFrom) }}</b></span>
                <span>วันหมดอายุ: <b>{{ fmtD(cert.expiryDate) }}</b></span>
              </div>

              <div v-if="cert.previousCertificateId" class="small muted">
                ต่ออายุจากใบรับรองก่อนหน้า
              </div>
              <div v-else class="small muted">
                ใบรับรองตั้งต้น (คำขอ {{ cert.applicationId || '-' }})
              </div>
            </div>
          </div>
        </div>
      </div>

      <div class="mf">
        <BaseButton variant="outline" @click="emit('close')">ปิดหน้าต่าง</BaseButton>
      </div>
    </div>
  </div>
</template>
