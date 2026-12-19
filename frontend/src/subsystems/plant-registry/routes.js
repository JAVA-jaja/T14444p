export const PLANT_SUBSYSTEM = 3

const m = permission => ({ subsystem: PLANT_SUBSYSTEM, permission })

export const routes = [
  {
    path: '/plants',
    name: 'plant.catalog',
    component: () => import('./views/PlantCatalogView.vue'),
    meta: m('plant-registry.view')
  },
  {
    path: '/plants/:id',
    name: 'plant.detail',
    component: () => import('./views/PlantDetailView.vue'),
    meta: m('plant-registry.view')
  },
  {
    path: '/admin/plants',
    name: 'plant.manage',
    component: () => import('./views/PlantManagementView.vue'),
    meta: m('plant-registry.manage')
  }
]
