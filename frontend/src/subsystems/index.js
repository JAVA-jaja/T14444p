/* Registry of the subsystems built in this app — the ONLY file the shell reads to know them.
   To add a subsystem: create src/subsystems/<name>/ (routes.js, navigation.js, permissions.js)
   and add one entry below. See frontend/README.md → "เพิ่มระบบย่อยของทีม".
   Key = index in src/shared/config/platform.js (SUBSYSTEMS). With no entry, the shell still runs
   and shows the platform home page. */
import { registerPermissions } from '@/shared/auth/permissions'
import { APPLICATION_SUBSYSTEM } from './application/constants/applicationMeta'
import * as applicationRoutes from './application/routes'
import * as applicationNav from './application/navigation'
import * as applicationPermissions from './application/permissions'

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

import * as lawRoutes from './law-repository/routes'
import * as lawNav from './law-repository/navigation'
import * as lawPermissions from './law-repository/permissions'

import * as inspectionRoutes from './inspection/routes'
import * as inspectionNav from './inspection/navigation'
import * as inspectionPermissions from './inspection/permissions'
import * as certRoutes from './certificates/routes'
import * as certNav from './certificates/navigation'
import * as certPermissions from './certificates/permissions'

const MODULES = [
  {
    index: APPLICATION_SUBSYSTEM,
    home: 'application.list',
    routes: applicationRoutes.routes,
    nav: applicationNav.NAV,
    parentRoute: applicationNav.PARENT_ROUTE,
    permissions: applicationPermissions
  },
  {
    index: inspectionRoutes.INSPECTION_SUBSYSTEM,
    home: 'inspection.queue',
    routes: inspectionRoutes.routes,
    nav: inspectionNav.NAV,
    parentRoute: inspectionNav.PARENT_ROUTE,
    permissions: inspectionPermissions
  },
  {
    index: activityRoutes.PLANT_SUBSYSTEM, home: 'plant.home', ui: 'roomy',
    routes: activityRoutes.plantRoutes, nav: activityNav.NAV,
    parentRoute: activityNav.PARENT_ROUTE, permissions: activityPermissions
  },
  {
    index: lawRoutes.LAW_SUBSYSTEM, home: 'home', ui: 'roomy',
    routes: [...lawRoutes.lawRoutes, ...lawRoutes.lawLegacyRedirects],
    nav: lawNav.NAV, parentRoute: lawNav.PARENT_ROUTE, permissions: lawPermissions
  },
  {
    index: usersRoutes.USER_MANAGEMENT_SUBSYSTEM, home: 'users.home',
    routes: usersRoutes.routes, nav: usersNav.NAV,
    parentRoute: usersNav.PARENT_ROUTE, permissions: usersPermissions
  },
  {
    index: certRoutes.CERT_SUBSYSTEM, home: 'cert.home',
    routes: certRoutes.routes, nav: certNav.NAV,
    parentRoute: certNav.PARENT_ROUTE, permissions: certPermissions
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
