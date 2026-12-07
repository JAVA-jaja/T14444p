<script setup>
/* Step 1 of U9–U12: choose the requirement to work on. v-model = requirement id. */
import { onMounted, ref } from 'vue'
import FormField from '@/shared/ui/FormField.vue'
import { plantAdminApi } from '@/subsystems/plant-activity/services/plantCheckApi'

const model = defineModel({ type: String, default: '' })
defineProps({ id: { type: String, default: 'req-pick' } })
const rows = ref(null)
const failed = ref(false)
onMounted(async () => {
  try { rows.value = await plantAdminApi.listRequirements() } catch { failed.value = true; rows.value = [] }
})
</script>

<template>
  <FormField :id="id" label="ข้อกำหนด" required :error="failed ? 'ไม่สามารถโหลดรายการข้อกำหนดได้' : ''" style="max-width:640px">
    <select :id="id" v-model="model" class="select" :disabled="!rows">
      <option value="">{{ rows ? 'เลือกข้อกำหนดที่ต้องการ' : 'กำลังโหลด…' }}</option>
      <option v-for="r in rows || []" :key="r.id" :value="r.id">{{ r.code }} · {{ r.title }}{{ r.draftNo ? ` (มีร่างฉบับที่ ${r.draftNo})` : '' }}</option>
    </select>
  </FormField>
</template>
