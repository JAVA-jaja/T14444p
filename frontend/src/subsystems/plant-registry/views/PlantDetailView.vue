<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import { useSession } from '@/shared/auth/session'
import { fmtDT } from '@/shared/utils/format'
import PlantStatusBadge from '../components/PlantStatusBadge.vue'
import { plantService } from '../services/plantService'

const route = useRoute()
const { state } = useSession()

const plant = ref(null)
const loading = ref(true)
const error = ref('')
const notFound = ref(false)
const activePhotoIdx = ref(0)
const brokenPhotos = ref({})

const photos = computed(() => plant.value?.photoUrls || [])
const activePhoto = computed(() => {
  const url = photos.value[activePhotoIdx.value]
  return url && !brokenPhotos.value[activePhotoIdx.value] ? url : ''
})

async function loadDetail () {
  loading.value = true
  error.value = ''
  notFound.value = false
  activePhotoIdx.value = 0
  brokenPhotos.value = {}
  try {
    plant.value = await plantService.getById(String(route.params.id))
  } catch (e) {
    plant.value = null
    if (e?.status === 404) {
      notFound.value = true
    } else {
      error.value = e?.message || 'ไม่สามารถโหลดข้อมูลพันธุ์พืชได้'
    }
  } finally {
    loading.value = false
  }
}

function onPhotoError (idx) {
  brokenPhotos.value = { ...brokenPhotos.value, [idx]: true }
}

watch(() => route.params.id, loadDetail)
watch(() => state.simulate.searchError, loadDetail)
onMounted(loadDetail)
</script>

<template>
  <PageHeader
    :title="plant ? plant.name : 'รายละเอียดพันธุ์พืช'"
    :sub="plant ? `รหัสพันธุ์ ${plant.code} · ชนิดพืช ${plant.plantType}` : 'ข้อมูลลักษณะประจำพันธุ์และข้อจำกัดทางกฎหมาย'"
    :crumbs="[
      { label: 'แคตตาล็อกพันธุ์พืช', to: { name: 'plant.catalog' } },
      { label: plant ? plant.name : 'รายละเอียดพันธุ์พืช' }
    ]"
  >
    <template #actions>
      <BaseButton variant="outline" icon="arrow-left" :to="{ name: 'plant.catalog' }">
        กลับไปแคตตาล็อก
      </BaseButton>
    </template>
  </PageHeader>

  <DemoDataNotice />

  <StateBlock
    v-if="loading"
    kind="loading"
    title="กำลังโหลดข้อมูลพันธุ์พืช…"
    message="กรุณารอสักครู่"
  />

  <StateBlock
    v-else-if="notFound"
    title="ไม่พบข้อมูลพันธุ์พืช"
    message="รหัสหรือรายการพันธุ์พืชที่ต้องการอาจไม่มีอยู่ในระบบ"
  >
    <BaseButton variant="outline" icon="arrow-left" :to="{ name: 'plant.catalog' }">
      กลับไปแคตตาล็อกพันธุ์พืช
    </BaseButton>
  </StateBlock>

  <StateBlock
    v-else-if="error"
    kind="error"
    title="โหลดข้อมูลไม่สำเร็จ"
    :message="error"
  >
    <BaseButton icon="refresh" @click="loadDetail">ลองใหม่</BaseButton>
    <BaseButton variant="outline" icon="arrow-left" :to="{ name: 'plant.catalog' }">
      กลับไปแคตตาล็อก
    </BaseButton>
  </StateBlock>

  <template v-else-if="plant">
    <section class="card">
      <div class="detail-top">
        <div class="stack s12">
          <div class="gallery-main">
            <img
              v-if="activePhoto"
              :src="activePhoto"
              :alt="plant.name"
              @error="onPhotoError(activePhotoIdx)"
            />
            <div v-else class="gallery-empty">
              <AppIcon name="leaf" :size="28" />
              <span class="cap muted">ไม่มีรูปภาพพันธุ์พืช</span>
            </div>
          </div>

          <div v-if="photos.length > 1" class="thumbs" role="group" aria-label="รูปภาพเพิ่มเติม">
            <button
              v-for="(url, idx) in photos"
              :key="idx"
              type="button"
              :class="['thumb-btn', { active: idx === activePhotoIdx }]"
              :aria-pressed="idx === activePhotoIdx"
              :aria-label="`ดูรูปที่ ${idx + 1}`"
              @click="activePhotoIdx = idx"
            >
              <img v-if="!brokenPhotos[idx]" :src="url" :alt="`${plant.name} รูปที่ ${idx + 1}`" @error="onPhotoError(idx)" />
              <AppIcon v-else name="leaf" :size="18" />
            </button>
          </div>
        </div>

        <div class="stack">
          <div class="row" style="justify-content:space-between;gap:12px">
            <span class="tag plant">{{ plant.plantType }}</span>
            <PlantStatusBadge :status="plant.status" />
          </div>

          <h2>{{ plant.name }}</h2>

          <dl class="kv">
            <div>
              <dt>รหัสพันธุ์</dt>
              <dd class="num">{{ plant.code }}</dd>
            </div>
            <div>
              <dt>ชนิดพืช</dt>
              <dd>{{ plant.plantType }}</dd>
            </div>
            <div>
              <dt>แหล่งกำเนิด</dt>
              <dd>{{ plant.origin || 'ไม่ระบุ' }}</dd>
            </div>
            <div>
              <dt>ระยะเวลาเก็บเกี่ยว</dt>
              <dd>{{ plant.harvestPeriod || 'ไม่ระบุ' }}</dd>
            </div>
          </dl>

          <InfoBanner
            :tone="plant.status === 'CONTROLLED' ? 'warn' : 'info'"
            :icon="plant.status === 'CONTROLLED' ? 'alert-circle' : 'scale'"
            title="ข้อจำกัดทางกฎหมาย"
            :message="plant.legalRestrictions || 'ไม่มีข้อจำกัดทางกฎหมายเฉพาะ'"
          />
        </div>
      </div>
    </section>

    <section class="card" aria-labelledby="traits-heading">
      <div class="card-h">
        <h2 id="traits-heading">ลักษณะประจำพันธุ์และข้อมูลเชิงลึก</h2>
        <span class="small muted">อัปเดตล่าสุด {{ fmtDT(plant.updatedAt) }}</span>
      </div>

      <div class="grid2">
        <div class="card soft tight">
          <h3>ลักษณะประจำพันธุ์</h3>
          <p class="t2" style="white-space:pre-line">{{ plant.traits }}</p>
        </div>

        <div class="card soft tight">
          <h3>ความต้านทานโรค</h3>
          <p class="t2" style="white-space:pre-line">{{ plant.diseaseResistance || 'ยังไม่มีข้อมูลบันทึกความต้านทานโรค' }}</p>
        </div>
      </div>
    </section>
  </template>
</template>

<style scoped>
.detail-top {
  display: grid;
  grid-template-columns: minmax(0, 400px) minmax(0, 1fr);
  gap: 24px;
  align-items: start;
}

.gallery-main {
  height: 280px;
  border-radius: var(--r-md);
  overflow: hidden;
  border: 1px solid var(--border);
  background: var(--bg-2);
}

.gallery-main img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.gallery-empty {
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: var(--muted);
}

.thumbs {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.thumb-btn {
  width: 72px;
  height: 54px;
  padding: 0;
  border: 2px solid var(--border);
  border-radius: var(--r-sm);
  overflow: hidden;
  background: var(--bg-2);
  cursor: pointer;
  display: grid;
  place-items: center;
}

.thumb-btn.active {
  border-color: var(--olive);
  box-shadow: 0 0 0 2px rgba(180, 189, 98, 0.35);
}

.thumb-btn img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

@media (max-width: 900px) {
  .detail-top {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
