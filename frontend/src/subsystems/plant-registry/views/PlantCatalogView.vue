<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import FormField from '@/shared/ui/FormField.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import PaginationBar from '@/shared/ui/PaginationBar.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import { useSession } from '@/shared/auth/session'
import { fmtD } from '@/shared/utils/format'
import PlantStatusBadge from '../components/PlantStatusBadge.vue'
import { plantService, getStatusMeta } from '../services/plantService'

const { state } = useSession()

const STATUS_FILTERS = [
  { value: '', label: 'ทั้งหมด' },
  { value: 'NATIVE', label: 'พันธุ์พื้นเมือง' },
  { value: 'NEW_REGISTERED', label: 'พันธุ์ใหม่ที่จดทะเบียน' },
  { value: 'CONTROLLED', label: 'พันธุ์ควบคุม' }
]

const search = ref('')
const status = ref('')
const plantType = ref('')
const page = ref(1)
const perPage = 6

const items = ref([])
const total = ref(0)
const plantTypes = ref([])
const loading = ref(false)
const error = ref('')
const failedImages = ref({})

const hasActiveFilter = computed(() => Boolean(search.value.trim() || status.value || plantType.value))

async function loadPlants () {
  loading.value = true
  error.value = ''
  try {
    const res = await plantService.list({
      search: search.value,
      status: status.value,
      plantType: plantType.value,
      page: page.value,
      size: perPage
    })
    items.value = res.items || []
    total.value = res.total ?? items.value.length
    if (res.plantTypes?.length) {
      plantTypes.value = [...new Set([...plantTypes.value, ...res.plantTypes])]
    }
  } catch (e) {
    error.value = e?.message || 'ไม่สามารถโหลดรายการพันธุ์พืชได้'
    items.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function submitSearch () {
  page.value = 1
  loadPlants()
}

function selectStatus (val) {
  status.value = val
  page.value = 1
  loadPlants()
}

function onTypeChange () {
  page.value = 1
  loadPlants()
}

function clearFilters () {
  search.value = ''
  status.value = ''
  plantType.value = ''
  page.value = 1
  loadPlants()
}

function onPageChange (nextPage) {
  page.value = nextPage
  loadPlants()
}

function onImageError (id) {
  failedImages.value = { ...failedImages.value, [id]: true }
}

watch(() => state.simulate.searchError, () => {
  loadPlants()
})

onMounted(loadPlants)
</script>

<template>
  <PageHeader
    title="แคตตาล็อกพันธุ์พืช"
    sub="ค้นหาพันธุ์พืชที่เหมาะสม ตรวจสอบสถานะทางทะเบียนและข้อจำกัดทางกฎหมาย"
    :crumbs="[{ label: 'ระบบทะเบียนพันธุ์พืช' }, { label: 'แคตตาล็อกพันธุ์พืช' }]"
  />

  <DemoDataNotice />

  <section class="hero" aria-label="ค้นหาพันธุ์พืช">
    <div class="stack s8">
      <h2>ค้นหาพันธุ์พืชที่เหมาะสม</h2>
      <p>พิมพ์ชื่อพันธุ์พืชหรือรหัสพันธุ์ และเลือกตัวกรองสถานะเพื่อตรวจสอบข้อมูลเชิงลึกและข้อจำกัด</p>
    </div>

    <form @submit.prevent="submitSearch">
      <div class="inwrap">
        <AppIcon name="search" :size="18" />
        <input
          v-model="search"
          type="search"
          class="input"
          placeholder="ค้นหาชื่อพันธุ์พืช หรือรหัสพันธุ์ เช่น ข้าวหอมมะลิ, PV-001"
          aria-label="ค้นหาชื่อพันธุ์พืชหรือรหัสพันธุ์"
        />
      </div>
      <BaseButton type="submit" size="lg" icon="search">ค้นหา</BaseButton>
    </form>

    <div class="pills" role="group" aria-label="กรองตามสถานะพันธุ์พืช">
      <span>สถานะพันธุ์:</span>
      <button
        v-for="opt in STATUS_FILTERS"
        :key="opt.value || 'all'"
        type="button"
        :class="['pill-btn', { active: status === opt.value }]"
        :aria-pressed="status === opt.value"
        @click="selectStatus(opt.value)"
      >
        {{ opt.label }}
      </button>
    </div>
  </section>

  <section class="toolbar" aria-label="ตัวกรองเพิ่มเติม">
    <FormField id="filter-plant-type" label="ชนิดพืช" style="flex:1 1 220px;max-width:300px">
      <select id="filter-plant-type" v-model="plantType" class="select" @change="onTypeChange">
        <option value="">ทุกชนิดพืช</option>
        <option v-for="t in plantTypes" :key="t" :value="t">{{ t }}</option>
      </select>
    </FormField>

    <div class="spacer" />

    <div class="row" style="gap:8px">
      <span class="cap t2 num">พบทั้งหมด {{ total }} รายการ</span>
      <BaseButton v-if="hasActiveFilter" variant="ghost" icon="x" @click="clearFilters">
        ล้างตัวกรอง
      </BaseButton>
    </div>
  </section>

  <div v-if="hasActiveFilter" class="tags" aria-label="เงื่อนไขที่เลือกอยู่">
    <span v-if="search.trim()" class="chip">
      คำค้น: {{ search.trim() }}
      <button type="button" aria-label="ลบคำค้น" @click="search = ''; submitSearch()">
        <AppIcon name="x" :size="14" />
      </button>
    </span>
    <span v-if="status" class="chip">
      สถานะ: {{ getStatusMeta(status).label }}
      <button type="button" aria-label="ลบตัวกรองสถานะ" @click="selectStatus('')">
        <AppIcon name="x" :size="14" />
      </button>
    </span>
    <span v-if="plantType" class="chip">
      ชนิดพืช: {{ plantType }}
      <button type="button" aria-label="ลบตัวกรองชนิดพืช" @click="plantType = ''; onTypeChange()">
        <AppIcon name="x" :size="14" />
      </button>
    </span>
  </div>

  <StateBlock
    v-if="loading"
    kind="loading"
    title="กำลังโหลดข้อมูลพันธุ์พืช…"
    message="กรุณารอสักครู่"
  />

  <StateBlock
    v-else-if="error"
    kind="error"
    title="โหลดข้อมูลไม่สำเร็จ"
    :message="error"
  >
    <BaseButton icon="refresh" @click="loadPlants">ลองใหม่</BaseButton>
  </StateBlock>

  <StateBlock
    v-else-if="!items.length"
    title="ไม่พบข้อมูลที่ค้นหา"
    message="ลองปรับคำค้นหาเป็นชื่อหรือรหัสพันธุ์อื่น หรือล้างตัวกรองสถานะทั้งหมด"
  >
    <BaseButton v-if="hasActiveFilter" variant="outline" icon="x" @click="clearFilters">
      ล้างตัวกรอง
    </BaseButton>
  </StateBlock>

  <template v-else>
    <div class="grid3">
      <article v-for="plant in items" :key="plant.id" class="card tight plant-card">
        <div class="plant-thumb">
          <img
            v-if="plant.photoUrls?.length && !failedImages[plant.id]"
            :src="plant.photoUrls[0]"
            :alt="plant.name"
            @error="onImageError(plant.id)"
          />
          <div v-else class="plant-thumb-empty">
            <AppIcon name="leaf" :size="28" />
            <span class="small muted">ไม่มีรูปภาพ</span>
          </div>
          <span class="plant-code num">{{ plant.code }}</span>
        </div>

        <div class="stack s8" style="flex:1">
          <div class="row" style="gap:8px;justify-content:space-between">
            <span class="tag plant">{{ plant.plantType }}</span>
            <PlantStatusBadge :status="plant.status" />
          </div>

          <h3 class="plant-title">{{ plant.name }}</h3>
          <p class="cap t2 plant-traits">{{ plant.traits }}</p>
        </div>

        <div class="stack s8" style="margin-top:auto">
          <p v-if="plant.legalRestrictions" class="small plant-note">
            <AppIcon name="info" :size="14" />
            <span>{{ plant.legalRestrictions }}</span>
          </p>
          <hr class="sep" />
          <div class="row" style="justify-content:space-between;gap:8px">
            <span class="small muted">อัปเดต {{ fmtD(plant.updatedAt) }}</span>
            <BaseButton
              variant="outline"
              size="sm"
              icon="eye"
              :to="{ name: 'plant.detail', params: { id: plant.id } }"
            >
              ดูรายละเอียด
            </BaseButton>
          </div>
        </div>
      </article>
    </div>

    <PaginationBar
      :total="total"
      :page="page"
      :per-page="perPage"
      @update:page="onPageChange"
    />
  </template>
</template>

<style scoped>
.pill-btn.active {
  background: var(--olive);
  border-color: var(--olive);
  color: var(--on-accent);
  font-weight: 600;
}

.plant-card {
  transition: border-color 0.15s ease, box-shadow 0.15s ease;
}

.plant-card:hover {
  border-color: var(--olive);
  box-shadow: var(--shadow);
}

.plant-thumb {
  position: relative;
  height: 176px;
  border-radius: var(--r-md);
  overflow: hidden;
  background: var(--bg-2);
  border: 1px solid var(--border);
}

.plant-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.plant-thumb-empty {
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  color: var(--muted);
}

.plant-code {
  position: absolute;
  left: 10px;
  bottom: 10px;
  background: rgba(13, 50, 67, 0.88);
  color: #ffffff;
  font-size: 12px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: var(--r-sm);
}

.plant-title {
  line-height: 1.4;
}

.plant-traits {
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
  line-height: 1.55;
}

.plant-note {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  padding: 8px 10px;
  border-radius: var(--r-sm);
  background: var(--bg-2);
  color: var(--text-2);
  line-height: 1.45;
}

.plant-note svg {
  margin-top: 2px;
  color: var(--olive-ink);
}

.plant-note span {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
</style>
