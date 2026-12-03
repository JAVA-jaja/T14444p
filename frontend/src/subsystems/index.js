/* Registry of the subsystems built in this app — the ONLY file the shell reads to know them.
   To add a subsystem: create src/subsystems/<name>/ (routes.js, navigation.js, permissions.js)
   and add one entry to MODULES below. See frontend/README.md → "เพิ่มระบบย่อยของทีม".
   Key = index in src/shared/config/platform.js (SUBSYSTEMS). With no entry, the shell still runs
   and shows the platform home page. */
import { registerPermissions } from '@/shared/auth/permissions'

/* Example entry (one per subsystem):
import * as certRoutes from './cert/routes'
import * as certNav from './cert/navigation'
import * as certPermissions from './cert/permissions'

  {
    index: certRoutes.CERT_SUBSYSTEM, home: 'cert.home', routes: certRoutes.routes,
    nav: certNav.NAV, parentRoute: certNav.PARENT_ROUTE, permissions: certPermissions
  }
*/
const MODULES = []

MODULES.forEach(m => registerPermissions(m.permissions))

/** index → { home, nav, parentRoute } used by the sidebar, header and breadcrumbs. */
export const SUBSYSTEM_MODULES = Object.fromEntries(MODULES.map(m => [m.index, { home: m.home, nav: m.nav, parentRoute: m.parentRoute }]))

/** The subsystem "/" opens (first registered), or null when none is registered. */
export const DEFAULT_SUBSYSTEM = MODULES[0]?.index ?? null

export const subsystemRoutes = MODULES.flatMap(m => m.routes)
