import { registerPermissions } from '@/shared/auth/permissions'
import * as usersRoutes from './users/routes'
import * as usersNav from './users/navigation'
import * as usersPermissions from './users/permissions'
import * as activityRoutes from './plant-activity/routes'
import * as activityNav from './plant-activity/navigation'
import * as activityPermissions from './plant-activity/permissions'
import * as checklistRoutes from './checklist/routes'
import * as checklistNav from './checklist/navigation'
import * as checklistPermissions from './checklist/permissions'
import * as registryRoutes from './plant-registry/routes'
import * as registryNav from './plant-registry/navigation'
import * as registryPermissions from './plant-registry/permissions'
import * as analyticsRoutes from './analytics/routes'
import * as analyticsNav from './analytics/navigation'
import * as analyticsPermissions from './analytics/permissions'
import * as notifRoutes from './notifications/routes'
import * as notifNav from './notifications/navigation'
import * as notifPermissions from './notifications/permissions'

const MODULES = [
  {
    index: activityRoutes.PLANT_SUBSYSTEM, home: 'plant.home', ui: 'roomy',
    routes: activityRoutes.plantRoutes, nav: activityNav.NAV,
    parentRoute: activityNav.PARENT_ROUTE, permissions: activityPermissions
  },
  {
    index: usersRoutes.USER_MANAGEMENT_SUBSYSTEM, home: 'users.home',
    routes: usersRoutes.routes, nav: usersNav.NAV,
    parentRoute: usersNav.PARENT_ROUTE, permissions: usersPermissions
  },
  {
    index: checklistRoutes.CHECKLIST_SUBSYSTEM, home: 'checklist.home',
    routes: checklistRoutes.routes, nav: checklistNav.NAV,
    parentRoute: checklistNav.PARENT_ROUTE, permissions: checklistPermissions
  },
  {
    index: registryRoutes.PLANT_SUBSYSTEM, home: 'plant.catalog',
    routes: registryRoutes.routes, nav: registryNav.NAV,
    parentRoute: registryNav.PARENT_ROUTE, permissions: registryPermissions
  },
  {
    index: analyticsRoutes.ANALYTICS_SUBSYSTEM, home: 'analytics.home',
    routes: analyticsRoutes.routes, nav: analyticsNav.NAV,
    parentRoute: analyticsNav.PARENT_ROUTE, permissions: analyticsPermissions
  },
  {
    index: notifRoutes.NOTIFICATIONS_SUBSYSTEM,
    home: 'notifications.settings',
    routes: notifRoutes.routes,
    nav: notifNav.NAV,
    parentRoute: notifNav.PARENT_ROUTE,
    permissions: notifPermissions
  }
]

MODULES.forEach(m => registerPermissions(m.permissions))

export const SUBSYSTEM_MODULES = Object.fromEntries(MODULES.map(m => [m.index, { home: m.home, nav: m.nav, parentRoute: m.parentRoute, ui: m.ui || null }]))
export const DEFAULT_SUBSYSTEM = MODULES[0]?.index ?? null
export const subsystemRoutes = MODULES.flatMap(m => m.routes)
