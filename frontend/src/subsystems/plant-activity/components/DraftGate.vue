<script setup>
/* Published versions are never edited. This gate shows the draft being edited, or offers to create one
   (a copy of the latest version). Default slot = editor (only when a draft exists); #readonly = latest version. */
import { computed, ref } from 'vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import { toast } from '@/shared/composables/useFeedback'
import { plantAdminApi } from '@/subsystems/plant-activity/services/plantCheckApi'

/* bypass: render the editor with no gate (a new requirement that does not exist yet). */
const props = defineProps({ detail: { type: Object, default: null }, bypass: Boolean })
const emit = defineEmits(['update:detail'])
const draft = computed(() => props.detail?.versions.find(v => (v.status === 'draft' || v.status === 'reviewed')) || null) // not yet published
const latest = computed(() => props.detail?.versions[0])
const busy = ref(false)

async function createDraft () {
  busy.value = true
  try {
    const d = await plantAdminApi.createDraft(props.detail.id)
    emit('update:detail', d)
    toast('ok', `สร้างร่างฉบับที่ ${latest.value.no + 1} แล้ว`, 'แก้ไขร่างได้เลย ร่างจะยังไม่ถูกใช้ตรวจสอบจนกว่าจะเผยแพร่')
  } catch (e) {
    toast('err', 'สร้างร่างไม่สำเร็จ', e.message)
  } finally { busy.value = false }
}
</script>

<template>
  <slot v-if="bypass" :draft="null" />
  <template v-else-if="draft">
    <InfoBanner tone="info" icon="pencil" :title="`กำลังแก้ไขร่างฉบับที่ ${draft.no} ของ ${detail.code}`"
                :message="draft.status === 'reviewed' ? 'ร่างนี้ตรวจทานแล้ว ถ้าแก้ไขอีก ร่างจะกลับเป็นสถานะร่างและต้องตรวจทานใหม่ก่อนเผยแพร่' : 'การแก้ไขบันทึกลงร่างเท่านั้น เกษตรกรยังเห็นฉบับที่เผยแพร่แล้วจนกว่าจะเผยแพร่ร่างนี้'">
      <div><BaseButton variant="ghost" size="sm" icon="check-square" :to="{ name: 'plant.publish', query: { id: detail.id } }">ไปหน้าเผยแพร่</BaseButton></div>
    </InfoBanner>
    <slot :draft="draft" />
  </template>
  <template v-else>
    <InfoBanner tone="warn" icon="lock" :title="`ฉบับที่ ${latest.no} เผยแพร่แล้ว จึงแก้ไขโดยตรงไม่ได้`"
                message="สร้างร่างฉบับใหม่จากฉบับล่าสุดก่อน แล้วแก้ไขในร่าง ผลการตรวจสอบที่เกษตรกรบันทึกไว้แล้วจะไม่เปลี่ยน">
      <div><BaseButton :icon="busy ? 'loader' : 'file-plus'" :icon-spin="busy" :disabled="busy" @click="createDraft">สร้างร่างฉบับที่ {{ latest.no + 1 }} จากฉบับล่าสุด</BaseButton></div>
    </InfoBanner>
    <slot name="readonly" :latest="latest" />
  </template>
</template>
