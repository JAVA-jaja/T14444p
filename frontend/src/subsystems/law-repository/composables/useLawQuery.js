import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { repo, lawById } from '@/subsystems/law-repository/store/repository'

/* The law a page works on is kept in the URL (?law=L1) so links can be shared.
   When the URL has none, the last law the user opened is used, then the first law. */
const lastLawId = ref(null)
export const rememberLaw = id => { if (id) lastLawId.value = id }

export function useLawQuery (param = 'law') {
  const route = useRoute()
  const router = useRouter()
  const lawId = computed(() => {
    const q = route.query[param] || route.params.id
    return (q && lawById(q) ? q : null) || (lawById(lastLawId.value) ? lastLawId.value : null) || repo.laws[0]?.id
  })
  watch(lawId, rememberLaw, { immediate: true })
  const law = computed(() => lawById(lawId.value))
  /** Change query values on the current page without adding history entries. */
  const setQuery = patch => router.replace({ query: { ...route.query, ...patch } })
  return { lawId, law, setQuery, route, router }
}
