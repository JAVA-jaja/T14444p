<script setup>
/* U8: one requirement — choose any version (draft, in use, older) and see everything stored in it. */
import { computed } from 'vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import DemoDataNotice from '@/subsystems/plant-activity/components/PlantDataNotice.vue'
import RequirementDetailBody from '@/subsystems/plant-activity/components/RequirementDetailBody.vue'
import { useAdminRequirement } from '@/subsystems/plant-activity/composables/useAdminRequirement'

const { id, detail, loading, error, draft, inUse, load } = useAdminRequirement({ fromParams: true })
const title = computed(() => (detail.value ? `${detail.value.code} · ${detail.value.versions[0].title}` : 'รายละเอียดข้อกำหนด'))
</script>

<template>
  <PageHeader :title="title" sub="ข้อมูลทั้งหมดของข้อกำหนดแยกตามเวอร์ชัน"
              :crumbs="[{ label: 'หน้าหลัก', to: { name: 'plant.home' } }, { label: 'จัดการข้อกำหนด', to: { name: 'plant.requirements' } }, { label: detail?.code || 'รายละเอียด' }]">
    <template v-if="detail" #actions>
      <BaseButton variant="outline" icon="git-branch" :to="{ name: 'plant.versions', query: { id } }">จัดการเวอร์ชัน</BaseButton>
      <BaseButton icon="pencil" :to="{ name: 'plant.requirement-form', params: { id } }">{{ draft ? `แก้ไขร่างฉบับที่ ${draft.no}` : 'แก้ไข (สร้างร่าง)' }}</BaseButton>
    </template>
  </PageHeader>
  <DemoDataNotice />

  <StateBlock v-if="error" kind="error" title="ไม่พบข้อมูลข้อกำหนด" :message="error"><BaseButton icon="arrow-left" :to="{ name: 'plant.requirements' }">กลับไปรายการข้อกำหนด</BaseButton></StateBlock>
  <StateBlock v-else-if="loading || !detail" kind="loading" title="กำลังโหลด…" />
  <RequirementDetailBody v-else :id="id" :detail="detail" :draft="draft" :in-use="inUse" @changed="load" />
</template>
