<script setup>
/* List of versions, newest first. `manage` adds dates in bold, length and the edit button (admin page). */
import { ref } from 'vue'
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
const compareOpen = ref(null)
const toggleCompare = no => { compareOpen.value = compareOpen.value === no ? null : no }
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
        <div class="row cap t2 num" style="gap:24px">
          <template v-if="manage">
            <span>วันที่ประกาศ <b>{{ fmtD(v.publishedOn) }}</b></span><span>มีผลใช้บังคับ <b>{{ fmtD(v.effectiveOn) }}</b></span>
            <span>{{ v.previousNo ? `เชื่อมโยงกับฉบับที่ ${v.previousNo}` : 'ฉบับแรก' }}</span><span>{{ fmtNum(v.content.length) }} ตัวอักษร</span>
          </template>
          <template v-else>
            <span>ประกาศ {{ fmtD(v.publishedOn) }}</span><span>มีผลใช้บังคับ {{ fmtD(v.effectiveOn) }}</span>
            <span>{{ v.previousNo ? `ต่อจากฉบับที่ ${v.previousNo}` : 'ฉบับแรก' }}</span>
          </template>
        </div>
        <p class="t2">{{ manage ? 'สาระสำคัญ: ' : '' }}{{ v.changeNote }}</p>
      </div>
      <div class="actions">
        <BaseButton v-if="v.previousNo" variant="ghost" icon="git-compare" :aria-expanded="compareOpen === v.no" @click="toggleCompare(v.no)">
          {{ compareOpen === v.no ? 'ซ่อนการเปรียบเทียบ' : `เทียบกับฉบับที่ ${v.previousNo}` }}
        </BaseButton>
        <BaseButton variant="ghost" icon="eye" @click="$emit('read', v.no)">{{ manage ? 'ดูเนื้อหา' : 'อ่านเนื้อหา' }}</BaseButton>
        <BaseButton v-if="manage" variant="outline" icon="pencil" @click="$emit('edit', v.no)">แก้ไข</BaseButton>
      </div>
      <VersionCompare v-if="compareOpen === v.no" :law="law" :version="v" />
    </div>
  </div>
</template>
