/* Loads one requirement (all versions) for an Admin page.
   id comes from the route (params.id), from ?id= (pages with a requirement picker), or from a ref given as `of` (pop-up). */
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { plantAdminApi } from '@/subsystems/plant-activity/services/plantCheckApi'

export function useAdminRequirement ({ fromParams = false, of = null } = {}) {
  const route = useRoute()
  const router = useRouter()
  const id = computed({
    get: () => String((of ? of.value : fromParams ? route.params.id : route.query.id) || ''),
    set: v => { const query = { ...route.query }; if (v) query.id = v; else delete query.id; router.replace({ query }) }
  })
  const detail = ref(null)
  const loading = ref(false)
  const error = ref('')

  async function load () {
    detail.value = null; error.value = ''
    if (!id.value) return
    loading.value = true
    try { detail.value = await plantAdminApi.getRequirement(id.value) } catch (e) { error.value = e.message || 'ไม่สามารถโหลดข้อมูลข้อกำหนดได้' } finally { loading.value = false }
  }
  watch(id, load, { immediate: true })

  /** versions are newest first */
  const draft = computed(() => detail.value?.versions.find(v => (v.status === 'draft' || v.status === 'reviewed')) || null) // not yet published
  const latest = computed(() => detail.value?.versions[0] || null)
  const inUse = computed(() => detail.value?.versions.find(v => v.state === 'in_use') || null)
  return { id, detail, loading, error, draft, latest, inUse, load }
}
