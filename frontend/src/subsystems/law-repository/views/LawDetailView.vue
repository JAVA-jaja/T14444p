<script setup>
import { computed, watch } from 'vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import LawDetailBody from '@/subsystems/law-repository/components/LawDetailBody.vue'
import LawTags from '@/subsystems/law-repository/components/LawTags.vue'
import { useLawQuery, rememberLaw } from '@/subsystems/law-repository/composables/useLawQuery'
import { useSession } from '@/shared/auth/session'
import { lawById } from '@/subsystems/law-repository/store/repository'

const { setQuery, route } = useLawQuery()
const law = computed(() => lawById(route.params.id))
watch(() => law.value?.id, rememberLaw, { immediate: true })
const { can } = useSession()
const canReadSummary = computed(() => can('law.summary.read')) // FR9–10 / U9: not General Public
</script>

<template>
  <template v-if="law">
    <PageHeader :title="law.name" :crumbs="[{ label: 'หน้าหลัก', to: { name: 'home' } }, { label: 'ผลการค้นหา', to: { name: 'results' } }, { label: 'รายละเอียดกฎหมาย' }]">
      <template #actions>
        <BaseButton v-if="canReadSummary" variant="secondary" icon="book-open" :to="{ name: 'summary', query: { law: law.id } }">อ่านสรุปกฎหมาย</BaseButton>
        <BaseButton variant="outline" icon="external-link" :href="law.sourceUrl">เปิดแหล่งที่มาต้นฉบับ</BaseButton>
      </template>
    </PageHeader>
    <div class="row" style="gap:8px;margin-top:-12px">
      <LawTags :law="law" />
    </div>
    <LawDetailBody :law="law" :tab="route.query.tab" :ver="Number(route.query.ver) || null" @update:tab="t => setQuery({ tab: t })" @read="no => setQuery({ tab: 'content', ver: no })" />
  </template>
  <StateBlock v-else title="ไม่พบกฎหมายที่ต้องการ" message="กฎหมายนี้อาจถูกลบหรือลิงก์ไม่ถูกต้อง">
    <BaseButton icon="search" :to="{ name: 'search' }">ค้นหากฎหมาย</BaseButton>
  </StateBlock>
</template>
