/* Registry of the subsystems built in this app — the ONLY file the shell reads to know them.
   To add a subsystem: create src/subsystems/<name>/ (routes.js, navigation.js, permissions.js)
   and add one entry to MODULES below. See frontend/README.md → "เพิ่มระบบย่อยของทีม".
   Key = index in src/shared/config/platform.js (SUBSYSTEMS). With no entry, the shell still runs
   and shows the platform home page. */
import { registerPermissions } from '@/shared/auth/permissions'
import * as plantRoutes from './plant-registry/routes'
import * as plantNav from './plant-registry/navigation'
import * as plantPermissions from './plant-registry/permissions'

const MODULES = [
  {
    index: plantRoutes.PLANT_SUBSYSTEM,
    home: 'plant.catalog',
    routes: plantRoutes.routes,
    nav: plantNav.NAV,
    parentRoute: plantNav.PARENT_ROUTE,
    permissions: plantPermissions
  }
]

MODULES.forEach(m => registerPermissions(m.permissions))

/** index → { home, nav, parentRoute } used by the sidebar, header and breadcrumbs. */
export const SUBSYSTEM_MODULES = Object.fromEntries(MODULES.map(m => [m.index, { home: m.home, nav: m.nav, parentRoute: m.parentRoute }]))

/** The subsystem "/" opens (first registered), or null when none is registered. */
export const DEFAULT_SUBSYSTEM = MODULES[0]?.index ?? null

export const subsystemRoutes = MODULES.flatMap(m => m.routes)
