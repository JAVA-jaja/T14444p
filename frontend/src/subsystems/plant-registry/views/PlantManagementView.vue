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
import { toast, saveFailed } from '@/shared/composables/useFeedback'
import { fmtDT } from '@/shared/utils/format'
import PlantStatusBadge from '../components/PlantStatusBadge.vue'
import PlantFormModal from '../components/PlantFormModal.vue'
import PlantHistoryDrawer from '../components/PlantHistoryDrawer.vue'
import { PLANT_STATUS_OPTIONS } from '../mocks/plantVarieties'
import { plantService } from '../services/plantService'

const { state, can } = useSession()

const search = ref('')
const status = ref('')
const plantType = ref('')
const page = ref(1)
const perPage = 10

const items = ref([])
const total = ref(0)
const plantTypes = ref([])
const loading = ref(false)
const error = ref('')

// Modal state
const formOpen = ref(false)
const editingPlant = ref(null)
const saving = ref(false)
const saveError = ref('')

// History drawer state
const historyOpen = ref(false)
const historyPlant = ref(null)
const histories = ref([])
const historyLoading = ref(false)
const historyError = ref('')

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
    error.value = e?.message || 'ไม่สามารถโหลดข้อมูลทะเบียนพันธุ์พืชได้'
    items.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function submitFilter () {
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

function openCreateModal () {
  editingPlant.value = null
  saveError.value = ''
  formOpen.value = true
}

function openEditModal (plant) {
  editingPlant.value = { ...plant }
  saveError.value = ''
  formOpen.value = true
}

async function handleSave ({ isEdit, id, payload, photoFiles }) {
  saving.value = true
  saveError.value = ''
  try {
    if (isEdit) {
      await plantService.update(id, payload, photoFiles)
      toast('ok', 'บันทึกการแก้ไขเรียบร้อยแล้ว', `อัปเดตข้อมูล "${payload.name}" แล้ว`)
    } else {
      await plantService.create(payload, photoFiles)
      toast('ok', 'เพิ่มพันธุ์พืชเรียบร้อยแล้ว', `บันทึก "${payload.name}" (${payload.code}) ลงทะเบียนแล้ว`)
    }
    formOpen.value = false
    await loadPlants()
  } catch (e) {
    saveError.value = e?.message || 'บันทึกข้อมูลไม่สำเร็จ'
    saveFailed(e)
  } finally {
    saving.value = false
  }
}

async function openHistoryDrawer (plant) {
  historyPlant.value = plant
  historyOpen.value = true
  await loadHistories(plant.id)
}

async function loadHistories (varietyId) {
  historyLoading.value = true
  historyError.value = ''
  histories.value = []
  try {
    histories.value = await plantService.getHistories(varietyId)
  } catch (e) {
    historyError.value = e?.message || 'ไม่สามารถโหลดประวัติการแก้ไขได้'
  } finally {
    historyLoading.value = false
  }
}

watch(() => state.simulate.searchError, loadPlants)
onMounted(loadPlants)
</script>

<template>
  <PageHeader
    title="จัดการทะเบียนพันธุ์พืช"
    sub="เพิ่ม แก้ไข กำหนดสถานะ และตรวจสอบประวัติการเปลี่ยนแปลงข้อมูลพันธุ์พืช"
    :crumbs="[
      { label: 'แคตตาล็อกพันธุ์พืช', to: { name: 'plant.catalog' } },
      { label: 'จัดการทะเบียนพันธุ์พืช' }
    ]"
  >
    <template #actions>
      <BaseButton v-if="can('plant-registry.manage')" icon="plus" @click="openCreateModal">
        เพิ่มพันธุ์พืชใหม่
      </BaseButton>
    </template>
  </PageHeader>

  <DemoDataNotice />

  <form class="toolbar" @submit.prevent="submitFilter">
    <FormField id="adm-search" label="ค้นหาชื่อหรือรหัส" style="flex:1 1 260px">
      <div class="inwrap">
        <AppIcon name="search" :size="18" />
        <input
          id="adm-search"
          v-model="search"
          type="search"
          class="input"
          placeholder="ชื่อพันธุ์พืช หรือรหัส เช่น PV-001"
        />
      </div>
    </FormField>

    <FormField id="adm-status" label="สถานะพันธุ์" style="flex:1 1 190px;max-width:240px">
      <select id="adm-status" v-model="status" class="select" @change="submitFilter">
        <option value="">ทุกสถานะ</option>
        <option v-for="opt in PLANT_STATUS_OPTIONS" :key="opt.value" :value="opt.value">
          {{ opt.label }}
        </option>
      </select>
    </FormField>

    <FormField id="adm-type" label="ชนิดพืช" style="flex:1 1 170px;max-width:220px">
      <select id="adm-type" v-model="plantType" class="select" @change="submitFilter">
        <option value="">ทุกชนิดพืช</option>
        <option v-for="t in plantTypes" :key="t" :value="t">{{ t }}</option>
      </select>
    </FormField>

    <div class="row" style="gap:8px">
      <BaseButton type="submit" icon="search">ค้นหา</BaseButton>
      <BaseButton v-if="hasActiveFilter" variant="ghost" icon="x" @click="clearFilters">
        ล้างตัวกรอง
      </BaseButton>
    </div>
  </form>

  <StateBlock
    v-if="loading"
    kind="loading"
    title="กำลังโหลดทะเบียนพันธุ์พืช…"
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
    message="ลองเปลี่ยนคำค้นหาหรือล้างตัวกรองสถานะเพื่อดูรายการทั้งหมด"
  >
    <BaseButton v-if="hasActiveFilter" variant="outline" icon="x" @click="clearFilters">
      ล้างตัวกรอง
    </BaseButton>
  </StateBlock>

  <template v-else>
    <div class="tbl-wrap cards">
      <table class="tbl cards">
        <thead>
          <tr>
            <th>รหัส</th>
            <th>ชื่อพันธุ์พืช</th>
            <th>ชนิดพืช</th>
            <th>สถานะพันธุ์</th>
            <th>แก้ไขล่าสุด</th>
            <th>จัดการ</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="plant in items" :key="plant.id">
            <td data-label="รหัส" class="num strong">{{ plant.code }}</td>
            <td data-label="ชื่อพันธุ์พืช" class="name">
              <div class="row" style="gap:10px;flex-wrap:nowrap">
                <div class="mini-thumb">
                  <img v-if="plant.photoUrls?.length" :src="plant.photoUrls[0]" :alt="plant.name" />
                  <AppIcon v-else name="leaf" :size="16" />
                </div>
                <div class="stack" style="gap:2px;min-width:0">
                  <span>{{ plant.name }}</span>
                  <span class="small muted tbl-traits">{{ plant.traits }}</span>
                </div>
              </div>
            </td>
            <td data-label="ชนิดพืช">{{ plant.plantType }}</td>
            <td data-label="สถานะพันธุ์"><PlantStatusBadge :status="plant.status" /></td>
            <td data-label="แก้ไขล่าสุด" class="num t2">{{ fmtDT(plant.updatedAt) }}</td>
            <td data-label="จัดการ">
              <div class="row" style="gap:6px">
                <BaseButton
                  variant="ghost"
                  size="sm"
                  icon="eye"
                  :to="{ name: 'plant.detail', params: { id: plant.id } }"
                >
                  ดู
                </BaseButton>
                <BaseButton
                  v-if="can('plant-registry.manage')"
                  variant="outline"
                  size="sm"
                  icon="pencil"
                  @click="openEditModal(plant)"
                >
                  แก้ไข
                </BaseButton>
                <BaseButton
                  v-if="can('plant-registry.manage')"
                  variant="outline"
                  size="sm"
                  icon="history"
                  @click="openHistoryDrawer(plant)"
                >
                  ประวัติ
                </BaseButton>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <PaginationBar
      :total="total"
      :page="page"
      :per-page="perPage"
      @update:page="onPageChange"
    />
  </template>

  <PlantFormModal
    :open="formOpen"
    :plant="editingPlant"
    :saving="saving"
    :server-error="saveError"
    @close="formOpen = false"
    @submit="handleSave"
  />

  <PlantHistoryDrawer
    :open="historyOpen"
    :plant="historyPlant"
    :histories="histories"
    :loading="historyLoading"
    :error="historyError"
    @close="historyOpen = false"
    @retry="historyPlant && loadHistories(historyPlant.id)"
  />
</template>

<style scoped>
.mini-thumb {
  width: 44px;
  height: 44px;
  border-radius: var(--r-sm);
  border: 1px solid var(--border);
  background: var(--bg-2);
  overflow: hidden;
  display: grid;
  place-items: center;
  flex: none;
  color: var(--muted);
}

.mini-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.tbl-traits {
  font-weight: 400;
  max-width: 280px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
</style>
