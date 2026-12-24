import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'

/* Which detail pop-up is open is kept in the URL (?read=L9), so Back closes it, and a link to it can be shared.
   link(value) → `to` of the link that opens it on the current page. */
export function useDetailQuery (key) {
  const route = useRoute()
  const router = useRouter()
  const value = computed(() => String(route.query[key] || ''))
  const link = v => ({ query: { ...route.query, [key]: v } })
  function close () {
    const { [key]: _closed, ...query } = route.query
    const to = router.resolve({ query })
    if (window.history.state?.back === to.fullPath) router.back()
    else router.replace(to)
  }
  return { value, link, close }
}
