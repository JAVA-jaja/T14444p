<script setup>
/* One law as a pop-up over the current page. Opened with readLaw() of useLawReader; used by the law pages and,
   for legal references, by ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม. */
import { computed, ref, watch } from 'vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import DetailDialog from '@/shared/ui/DetailDialog.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import LawDetailBody from '@/subsystems/law-repository/components/LawDetailBody.vue'
import LawTags from '@/subsystems/law-repository/components/LawTags.vue'
import { useLawReader } from '@/subsystems/law-repository/composables/useLawReader'
import { useLawData } from '@/subsystems/law-repository/composables/useLawData'
import { rememberLaw } from '@/subsystems/law-repository/composables/useLawQuery'
import { useSession } from '@/shared/auth/session'
import { repo, loadAll, lawById } from '@/subsystems/law-repository/store/repository'

useLawData()
const { value, close } = useLawReader()
const { can } = useSession()
const lawId = computed(() => value.value.split(':')[0])
const law = computed(() => (lawId.value ? lawById(lawId.value) : null))
const tab = ref('info')
const ver = ref(null)
watch(value, v => { const no = Number(v.split(':')[1]); ver.value = no || null; tab.value = no ? 'content' : 'info' }, { immediate: true })
watch(() => law.value?.id, rememberLaw)
const read = no => { ver.value = no; tab.value = 'content' }
</script>

<template>
  <DetailDialog v-if="value" :title="law ? law.name : 'รายละเอียดกฎหมาย'" @close="close">
    <template v-if="law" #tags><LawTags :law="law" /></template>
    <LawDetailBody v-if="law" :key="law.id" v-model:tab="tab" :law="law" :ver="ver" @read="read" />
    <StateBlock v-else-if="repo.error" kind="error" title="โหลดข้อมูลไม่สำเร็จ" message="ไม่สามารถเชื่อมต่อระบบได้ในขณะนี้ กรุณาลองใหม่อีกครั้ง"><BaseButton icon="refresh" @click="loadAll">ลองใหม่อีกครั้ง</BaseButton></StateBlock>
    <StateBlock v-else-if="!repo.loaded" kind="loading" title="กำลังโหลดข้อมูล…" />
    <StateBlock v-else title="ไม่พบกฎหมายที่ต้องการ" message="กฎหมายนี้อาจถูกลบหรือลิงก์ไม่ถูกต้อง" />
    <template v-if="law" #actions>
      <BaseButton variant="ghost" icon="chevron-right" :to="{ name: 'law', params: { id: law.id } }">เปิดเต็มหน้า</BaseButton>
      <BaseButton variant="outline" icon="external-link" :href="law.sourceUrl">เปิดแหล่งที่มาต้นฉบับ</BaseButton>
      <BaseButton v-if="can('law.summary.read')" icon="book-open" :to="{ name: 'summary', query: { law: law.id } }">อ่านสรุปกฎหมาย</BaseButton>
    </template>
  </DetailDialog>
</template>
