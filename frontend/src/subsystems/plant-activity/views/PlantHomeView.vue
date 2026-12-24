<script setup>
/* หน้าหลัก of ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม — content depends on the role.
   Farmer: overview, how to use, shortcuts, latest saved checks. Admin: dashboard (admin/AdminHomeView). */
import { computed, onMounted, ref } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import DemoDataNotice from '@/subsystems/plant-activity/components/PlantDataNotice.vue'
import PermitBadge from '@/subsystems/plant-activity/components/PermitBadge.vue'
import AdminHomeView from './admin/AdminHomeView.vue'
import { useSession } from '@/shared/auth/session'
import { plantCheckApi } from '@/subsystems/plant-activity/services/plantCheckApi'
import { activityLabel, DISCLAIMER } from '@/subsystems/plant-activity/config/lookups'
import { useDetailQuery } from '@/shared/composables/useDetailQuery'
import { fmtD } from '@/shared/utils/format'

const { can, user } = useSession()
const isFarmer = computed(() => can('plant.check'))
const { link: openRecord } = useDetailQuery('record')
const recent = ref(null)
onMounted(async () => {
  if (!isFarmer.value) return
  recent.value = (await plantCheckApi.listMyChecks().catch(() => [])).slice(0, 3)
})
const howTo = [
  ['leaf', 'เลือกชนิดพืชและกิจกรรม', 'เช่น ข้าว + ขาย หรือ ทุเรียน + ส่งออก'],
  ['list-checks', 'ระบุข้อมูลเพิ่มเติมถ้าจำเป็น', 'ประเทศปลายทางเมื่อส่งออก หรือพันธุ์พืชเมื่อข้อกำหนดต่างกันตามพันธุ์'],
  ['clipboard-check', 'อ่านผลการตรวจสอบ', 'ต้องขออนุญาตหรือไม่ เงื่อนไข เอกสารที่ต้องเตรียม และแหล่งอ้างอิง แล้วบันทึกหรือพิมพ์เก็บไว้']
]
</script>

<template>
  <template v-if="isFarmer">
    <PageHeader title="ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม" :sub="`สวัสดี ${user.name} · ตรวจสอบว่าการเก็บเมล็ด แลกเปลี่ยน ขาย หรือส่งออก ต้องทำอะไรบ้าง`"
                :crumbs="[{ label: 'หน้าหลัก' }]" />
    <DemoDataNotice />

    <section class="hero" aria-labelledby="h-pa-hero">
      <h1 id="h-pa-hero">ตรวจสอบข้อกำหนดก่อนเริ่มกิจกรรม</h1>
      <p>เลือกชนิดพืชและกิจกรรมที่ต้องการ ระบบจะบอกว่าต้องขออนุญาตหรือไม่ ต้องปฏิบัติตามเงื่อนไขใด และต้องเตรียมเอกสารอะไรบ้าง</p>
      <div class="actions">
        <BaseButton size="lg" icon="clipboard-check" :to="{ name: 'plant.check' }">เริ่มตรวจสอบข้อกำหนด</BaseButton>
        <BaseButton size="lg" variant="outline" icon="history" :to="{ name: 'plant.history' }">ดูประวัติการตรวจสอบ</BaseButton>
      </div>
    </section>

    <section class="card" aria-labelledby="h-howto">
      <h2 id="h-howto">วิธีใช้งาน 3 ขั้นตอน</h2>
      <div class="quick">
        <div v-for="([icon, t, d], i) in howTo" :key="t" class="qcard" style="cursor:default">
          <span class="ib"><AppIcon :name="icon" :size="24" /></span>
          <h3>{{ i + 1 }}. {{ t }}</h3>
          <span class="t2">{{ d }}</span>
        </div>
      </div>
    </section>

    <section class="card" aria-labelledby="h-recent">
      <div class="row"><h2 id="h-recent">การตรวจสอบล่าสุดของฉัน</h2><span class="spacer" />
        <BaseButton variant="ghost" icon="chevron-right" :to="{ name: 'plant.history' }">ดูประวัติทั้งหมด</BaseButton></div>
      <StateBlock v-if="!recent" kind="loading" title="กำลังโหลด…" />
      <StateBlock v-else-if="!recent.length" title="ยังไม่มีข้อมูลประวัติการตรวจสอบ" message="ผลที่คุณบันทึกไว้จะแสดงที่นี่" />
      <div v-else class="stack s8">
        <RouterLink v-for="h in recent" :key="h.id" class="list-btn" :to="openRecord(h.id)">
          <AppIcon name="leaf" :size="16" />
          <span>{{ h.result.input.plantName }} · {{ activityLabel(h.result.input.activity) }}<template v-if="h.result.input.countryName"> · {{ h.result.input.countryName }}</template></span>
          <span class="cnt row" style="gap:8px"><PermitBadge :value="h.result.overall" /><span class="num">{{ fmtD(h.result.checkedAt) }}</span></span>
        </RouterLink>
      </div>
    </section>

    <InfoBanner tone="neu" icon="info" title="ระบบนี้ให้ข้อมูลประกอบการตัดสินใจ" :message="DISCLAIMER" />
  </template>
  <AdminHomeView v-else />
</template>
