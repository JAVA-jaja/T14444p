import { computed, inject } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useSession } from '@/shared/auth/session'

/* Which subsystem is on screen and which of its menu items the user may see.
   The app provides the registry (src/subsystems/index.js) from App.vue as 'subsystemRegistry'. */
export function useShell () {
  const route = useRoute()
  const router = useRouter()
  const { state, can } = useSession()
  const registry = inject('subsystemRegistry', { modules: {}, defaultIndex: null })

  const routeOf = loc => { try { return router.resolve(loc) } catch { return null } }

  /** Subsystem index of the current page (403 page → subsystem of the page that was refused). */
  const activeSubsystem = computed(() => {
    if (route.name === 'subsystem') return Number(route.params.index)
    if (route.name === 'forbidden' && route.query.from) {
      const from = routeOf(String(route.query.from))
      if (from?.meta?.subsystem !== undefined) return from.meta.subsystem
    }
    return route.meta.subsystem ?? registry.defaultIndex
  })
  const moduleOf = i => registry.modules[i] || null
  const activeModule = computed(() => moduleOf(activeSubsystem.value))

  /** Menu groups of a subsystem for the current role, keeping only items the role may open. */
  const groupsOf = i => {
    const mod = moduleOf(i)
    if (!mod) return []
    return (mod.nav[state.role] || [])
      .map(g => ({ ...g, items: g.items.filter(it => can(routeOf({ name: it.route })?.meta?.permission)) }))
      .filter(g => g.items.length)
  }
  const homeOf = i => moduleOf(i)?.home || null
  /** Link to a subsystem's home, or to the platform home when that subsystem is not registered. */
  const homeLinkOf = i => (homeOf(i) ? { name: homeOf(i) } : { name: 'platform-home' })

  return { route, router, registry, activeSubsystem, activeModule, moduleOf, groupsOf, homeOf, homeLinkOf }
}
