/* Names for plants, varieties and countries on Admin pages. Read from the plant registry and the platform's
   country list (never stored in this subsystem). Loaded once and cached for the session. */
import { reactive } from 'vue'
import { plantRegistryApi } from '@/shared/services/plantRegistryApi'
import { countryApi } from '@/shared/services/countryApi'

const cache = reactive({ plants: null, countries: null, varieties: {}, failed: false })
let plantsP = null

export function loadRegistry () {
  plantsP ||= Promise.all([plantRegistryApi.listPlants(), countryApi.list()])
    .then(([plants, countries]) => { cache.plants = plants; cache.countries = countries })
    .catch(() => { cache.failed = true; cache.plants = []; cache.countries = []; plantsP = null })
  return plantsP
}
export async function loadVarieties (plantId) {
  if (!plantId || cache.varieties[plantId]) return cache.varieties[plantId] || []
  cache.varieties[plantId] = await plantRegistryApi.listVarieties(plantId).catch(() => [])
  return cache.varieties[plantId]
}
/** Loads the varieties of every plant used in these applicability rows. */
export const loadVarietiesOf = rows => Promise.all([...new Set((rows || []).map(r => r.plantId))].map(loadVarieties))

export const registry = cache
export const plantName = id => cache.plants?.find(p => p.plantId === id)?.name || plantRegistryApi.nameOf(id)
export const varietyName = (plantId, id) => cache.varieties[plantId]?.find(v => v.varietyId === id)?.name || id
export const countryName = code => cache.countries?.find(c => c.code === code)?.name || countryApi.nameOf(code)
