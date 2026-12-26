<script setup>
/* U8: one requirement as a pop-up. */
import { computed, toRef } from 'vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import DetailDialog from '@/shared/ui/DetailDialog.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import PermitBadge from './PermitBadge.vue'
import StateBadge from './StateBadge.vue'
import RequirementDetailBody from './RequirementDetailBody.vue'
import { useDetailQuery } from '@/shared/composables/useDetailQuery'
import { useAdminRequirement } from '@/subsystems/plant-activity/composables/useAdminRequirement'
import { JURISDICTION } from '@/subsystems/plant-activity/config/lookups'

const props = defineProps({ id: { type: String, required: true } })
const { close } = useDetailQuery('req')
const { detail, loading, error, draft, inUse, load } = useAdminRequirement({ of: toRef(props, 'id') })
const newest = computed(() => detail.value?.versions[0])
</script>

<template>
  <DetailDialog :title="detail ? `${detail.code} · ${newest.title}` : 'รายละเอียดข้อกำหนด'" @close="close">
    <template v-if="detail" #tags>
      <StateBadge kind="requirement" :value="detail.state" /><PermitBadge :value="newest.permit" /><span class="tag">{{ JURISDICTION[newest.jurisdiction] }}</span>
    </template>
    <StateBlock v-if="error" kind="error" title="ไม่พบข้อมูลข้อกำหนด" :message="error" />
    <StateBlock v-else-if="loading || !detail" kind="loading" title="กำลังโหลด…" />
    <RequirementDetailBody v-else :id="id" :detail="detail" :draft="draft" :in-use="inUse" @changed="load" />
    <template v-if="detail" #actions>
      <BaseButton variant="ghost" icon="chevron-right" :to="{ name: 'plant.requirement', params: { id } }">เปิดเต็มหน้า</BaseButton>
      <BaseButton variant="outline" icon="git-branch" :to="{ name: 'plant.versions', query: { id } }">จัดการเวอร์ชัน</BaseButton>
      <BaseButton icon="pencil" :to="{ name: 'plant.requirement-form', params: { id } }">{{ draft ? `แก้ไขร่างฉบับที่ ${draft.no}` : 'แก้ไข (สร้างร่าง)' }}</BaseButton>
    </template>
  </DetailDialog>
</template>
