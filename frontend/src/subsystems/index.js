/* Registry of the subsystems built in this app — the ONLY file the shell reads to know them.
   To add a subsystem: create src/subsystems/<name>/ (routes.js, navigation.js, permissions.js)
   and add one entry to MODULES below. See frontend/README.md → "เพิ่มระบบย่อยของทีม".
   Key = index in src/shared/config/platform.js (SUBSYSTEMS). With no entry, the shell still runs
   and shows the platform home page. */
import { registerPermissions } from '@/shared/auth/permissions'
import * as usersRoutes from './users/routes'
import * as usersNav from './users/navigation'
import * as usersPermissions from './users/permissions'

import * as plantRoutes from './plant-activity/routes'
import * as plantNav from './plant-activity/navigation'
import * as plantPermissions from './plant-activity/permissions'
import * as checklistRoutes from './checklist/routes'
import * as checklistNav from './checklist/navigation'
import * as checklistPermissions from './checklist/permissions'

const MODULES = [
  {
    index: plantRoutes.PLANT_SUBSYSTEM, home: 'plant.home', ui: 'roomy',
    routes: plantRoutes.plantRoutes,
    nav: plantNav.NAV, parentRoute: plantNav.PARENT_ROUTE, permissions: plantPermissions
  },
  {
    index: usersRoutes.USER_MANAGEMENT_SUBSYSTEM,
    home: 'users.home',
    routes: usersRoutes.routes,
    nav: usersNav.NAV,
    parentRoute: usersNav.PARENT_ROUTE,
    permissions: usersPermissions
  },
  {
    index: checklistRoutes.CHECKLIST_SUBSYSTEM, home: 'checklist.home',
    routes: checklistRoutes.routes, nav: checklistNav.NAV,
    parentRoute: checklistNav.PARENT_ROUTE, permissions: checklistPermissions
  }
]

MODULES.forEach(m => registerPermissions(m.permissions))

/** index → { home, nav, parentRoute, ui } used by the sidebar, header and breadcrumbs.
 *  ui: 'roomy' = larger text and more space on that subsystem's pages (assets/styles/readable.css). */
export const SUBSYSTEM_MODULES = Object.fromEntries(MODULES.map(m => [m.index, { home: m.home, nav: m.nav, parentRoute: m.parentRoute, ui: m.ui || null }]))

/** The subsystem "/" opens (first registered), or null when none is registered. */
export const DEFAULT_SUBSYSTEM = MODULES[0]?.index ?? null

export const subsystemRoutes = MODULES.flatMap(m => m.routes)
