<script setup>
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import { useSession } from '@/shared/auth/session'

const router = useRouter()
const { can } = useSession()

onMounted(() => {
  if (can('cert.manage')) {
    router.replace({ name: 'cert.admin' })
  } else if (can('cert.my.view')) {
    router.replace({ name: 'cert.my' })
  }
})
</script>

<template>
  <PageHeader
    title="ระบบใบรับรองและต่ออายุ"
    sub="ตรวจสอบความถูกต้องของใบรับรองมาตรฐานพันธุ์พืช"
    :crumbs="[{ label: 'ระบบใบรับรองและต่ออายุ' }]"
  />

  <section class="card">
    <InfoBanner
      title="ตรวจสอบใบรับรองมาตรฐานพันธุ์พืช"
      message="สำหรับบุคคลทั่วไปหรือผู้ดูแลระบบ สามารถเปิดหน้าตรวจสอบสถานะใบรับรองสาธารณะด้วยเลขที่ใบรับรองหรือ QR Code ได้ทันที"
    />
    <div class="actions">
      <BaseButton icon="shield-check" :to="{ name: 'cert.verify' }">
        ไปที่หน้าตรวจสอบใบรับรองสาธารณะ
      </BaseButton>
    </div>
  </section>
</template>
