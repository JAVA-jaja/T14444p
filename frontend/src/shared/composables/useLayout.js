import { reactive, ref } from 'vue'
import { CURRENT_SUBSYSTEM } from '@/shared/config/platform'

/* Shell state shared by header, sidebar and breadcrumb bar. */
const read = (k, d) => { try { const v = localStorage.getItem(k); return v === null ? d : JSON.parse(v) } catch { return d } }
const write = (k, v) => { try { localStorage.setItem(k, JSON.stringify(v)) } catch { /* storage unavailable */ } }

export const layout = reactive({
  rail: read('sb-rail', false), // collapsed 76px sidebar (desktop only)
  navOpen: false, // off-canvas sidebar (below 1024px)
  activeSubsystem: CURRENT_SUBSYSTEM,
  closedSubsystems: read('sb-closed', []), // systems whose menu the user folded (every menu starts open)
  toolsOpen: false
})

export const toggleRail = () => { layout.rail = !layout.rail; write('sb-rail', layout.rail) }

/** Fold or open the menu of one system in the sidebar; the choice is remembered. */
export function setSubsystemOpen (i, open) {
  layout.closedSubsystems = open ? layout.closedSubsystems.filter(x => x !== i) : [...new Set([...layout.closedSubsystems, i])]
  write('sb-closed', layout.closedSubsystems)
}
export function setAllSubsystemsOpen (indexes, open) { layout.closedSubsystems = open ? [] : [...indexes]; write('sb-closed', layout.closedSubsystems) }

/** true at 1024px and wider (sidebar is docked; below that it slides in). */
const mq = typeof window !== 'undefined' ? window.matchMedia('(min-width:1024px)') : null
export const isWide = ref(mq ? mq.matches : true)
mq?.addEventListener('change', e => { isWide.value = e.matches; if (e.matches) layout.navOpen = false })

/** Breadcrumb trail set by each page: [{ label, to? }] — the last item is the current page. */
export const breadcrumbs = ref(null)
