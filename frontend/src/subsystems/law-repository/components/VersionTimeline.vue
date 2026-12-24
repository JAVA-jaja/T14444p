<script setup>
/* List of versions, newest first. `manage` adds dates in bold, length and the edit button (admin page). */
import { ref } from 'vue'
import DetailDialog from '@/shared/ui/DetailDialog.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import VersionBadge from '@/subsystems/law-repository/components/VersionBadge.vue'
import VerificationBadge from '@/subsystems/law-repository/components/VerificationBadge.vue'
import VersionCompare from '@/subsystems/law-repository/components/VersionCompare.vue'
import { currentVersion, versionsDesc, verificationStatus } from '@/subsystems/law-repository/store/repository'
import { fmtD, fmtNum } from '@/shared/utils/format'

defineProps({
  law: { type: Object, required: true },
  manage: Boolean
})
defineEmits(['read', 'edit'])
const comparing = ref(null) // version shown in the comparison pop-up
const check = (law, no) => verificationStatus(law.id, 'version', no)
</script>

<template>
  <div class="timeline">
    <div v-for="v in versionsDesc(law)" :key="v.no" :class="['tl-item', { cur: v.no === currentVersion(law).no }]">
      <span class="tl-dot" />
      <div class="stack s8">
        <div class="row" style="gap:8px">
          <h3>ฉบับที่ {{ v.no }}</h3>
          <VersionBadge :law="law" :no="v.no" />
          <VerificationBadge :status="check(law, v.no).status" :extra="check(law, v.no).last ? fmtD(check(law, v.no).last.verifiedAt) : ''" />
        </div>
        <div class="tags num">
          <template v-if="manage">
            <span class="tag">วันที่ประกาศ <b>{{ fmtD(v.publishedOn) }}</b></span><span class="tag">มีผลใช้บังคับ <b>{{ fmtD(v.effectiveOn) }}</b></span>
            <span class="tag">{{ v.previousNo ? `เชื่อมโยงกับฉบับที่ ${v.previousNo}` : 'ฉบับแรก' }}</span><span class="tag">{{ fmtNum(v.content.length) }} ตัวอักษร</span>
          </template>
          <template v-else>
            <span class="tag">ประกาศ {{ fmtD(v.publishedOn) }}</span><span class="tag">มีผลใช้บังคับ {{ fmtD(v.effectiveOn) }}</span>
            <span class="tag">{{ v.previousNo ? `ต่อจากฉบับที่ ${v.previousNo}` : 'ฉบับแรก' }}</span>
          </template>
        </div>
        <p class="t2">{{ manage ? 'สาระสำคัญ: ' : '' }}{{ v.changeNote }}</p>
      </div>
      <div class="actions">
        <BaseButton v-if="v.previousNo" variant="ghost" icon="git-compare" @click="comparing = v">เทียบกับฉบับที่ {{ v.previousNo }}</BaseButton>
        <BaseButton variant="ghost" icon="eye" @click="$emit('read', v.no)">{{ manage ? 'ดูเนื้อหา' : 'อ่านเนื้อหา' }}</BaseButton>
        <BaseButton v-if="manage" variant="outline" icon="pencil" @click="$emit('edit', v.no)">แก้ไข</BaseButton>
      </div>
    </div>
  </div>
  <DetailDialog v-if="comparing" title="เปรียบเทียบเวอร์ชัน" :sub="law.name" @close="comparing = null">
    <VersionCompare :law="law" :version="comparing" />
  </DetailDialog>
</template>
