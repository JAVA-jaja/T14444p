<script setup>
/* Type, status, version and last check of a law, as tags. */
import { computed } from 'vue'
import LawStatusBadge from '@/subsystems/law-repository/components/LawStatusBadge.vue'
import VersionBadge from '@/subsystems/law-repository/components/VersionBadge.vue'
import VerificationBadge from '@/subsystems/law-repository/components/VerificationBadge.vue'
import { currentVersion, verificationStatus } from '@/subsystems/law-repository/store/repository'
import { fmtD } from '@/shared/utils/format'

const props = defineProps({ law: { type: Object, required: true } })
const cur = computed(() => currentVersion(props.law))
const check = computed(() => verificationStatus(props.law.id, 'version', cur.value.no))
</script>

<template>
  <span class="tag">{{ law.type }}</span>
  <LawStatusBadge :status="law.status" /><VersionBadge :law="law" :no="cur.no" />
  <VerificationBadge :status="check.status" :extra="check.last ? fmtD(check.last.verifiedAt) : ''" />
</template>
