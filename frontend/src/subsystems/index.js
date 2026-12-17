/* Registry of the subsystems built in this app — the ONLY file the shell reads to know them.
   To add a subsystem: create src/subsystems/<name>/ (routes.js, navigation.js, permissions.js)
   and add one entry to MODULES below. See frontend/README.md → "เพิ่มระบบย่อยของทีม".
   Key = index in src/shared/config/platform.js (SUBSYSTEMS). With no entry, the shell still runs
   and shows the platform home page. */
import { registerPermissions } from '@/shared/auth/permissions'
import * as plantRegistryRoutes from './plant-registry/routes'
import * as plantRegistryNav from './plant-registry/navigation'
import * as plantRegistryPermissions from './plant-registry/permissions'

import * as plantActivityRoutes from './plant-activity/routes'
import * as plantActivityNav from './plant-activity/navigation'
import * as plantActivityPermissions from './plant-activity/permissions'

import * as certRoutes from './certificates/routes'
import * as certNav from './certificates/navigation'
import * as certPermissions from './certificates/permissions'

import * as usersRoutes from './users/routes'
import * as usersNav from './users/navigation'
import * as usersPermissions from './users/permissions'

const MODULES = [
  {
    index: plantRegistryRoutes.PLANT_SUBSYSTEM,
    home: 'plant.catalog',
    routes: plantRegistryRoutes.routes,
    nav: plantRegistryNav.NAV,
    parentRoute: plantRegistryNav.PARENT_ROUTE,
    permissions: plantRegistryPermissions
  },
  {
    index: plantActivityRoutes.PLANT_SUBSYSTEM,
    home: 'plant.home',
    ui: 'roomy',
    routes: plantActivityRoutes.plantRoutes,
    nav: plantActivityNav.NAV,
    parentRoute: plantActivityNav.PARENT_ROUTE,
    permissions: plantActivityPermissions
  },
  {
    index: certRoutes.CERT_SUBSYSTEM,
    home: 'cert.home',
    routes: certRoutes.routes,
    nav: certNav.NAV,
    parentRoute: certNav.PARENT_ROUTE,
    permissions: certPermissions
  },
  {
    index: usersRoutes.USER_MANAGEMENT_SUBSYSTEM,
    home: 'users.home',
    routes: usersRoutes.routes,
    nav: usersNav.NAV,
    parentRoute: usersNav.PARENT_ROUTE,
    permissions: usersPermissions
  }
]

MODULES.forEach(m => registerPermissions(m.permissions))

/** index → { home, nav, parentRoute, ui } used by the sidebar, header and breadcrumbs.
 *  ui: 'roomy' = larger text and more space on that subsystem's pages (assets/styles/readable.css). */
export const SUBSYSTEM_MODULES = Object.fromEntries(MODULES.map(m => [m.index, { home: m.home, nav: m.nav, parentRoute: m.parentRoute, ui: m.ui || null }]))

/** The subsystem "/" opens (first registered), or null when none is registered. */
export const DEFAULT_SUBSYSTEM = MODULES[0]?.index ?? null

export const subsystemRoutes = MODULES.flatMap(m => m.routes)
