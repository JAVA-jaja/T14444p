/* Read-only access to ระบบทะเบียนพันธุ์พืช (another subsystem).
   Subsystems store only plantId / varietyId references and never create or edit plant data.
   Which one is used: VITE_PLANT_REGISTRY_USE_MOCK (false = the backend, true = the demo registry in
   src/shared/mocks/plantRegistry.js); when it is not set, VITE_USE_MOCK decides.
   Backend: GET /api/plant-registry/… reads the varieties that the registry's own pages manage. */
import { reactive } from 'vue'
import { http, USE_MOCK } from '@/shared/services/http'
import * as mock from '@/shared/mocks/plantRegistry'

const flag = import.meta.env.VITE_PLANT_REGISTRY_USE_MOCK
export const PLANT_REGISTRY_USE_MOCK = flag === undefined || flag === '' ? USE_MOCK : String(flag) !== 'false'

const enc = encodeURIComponent
/* plantId → name, from the last listPlants() answer, so that nameOf() can answer at once. */
const names = reactive({ loaded: false, byId: {} })

async function listPlants () {
  const plants = await (PLANT_REGISTRY_USE_MOCK ? mock.listPlants() : http.get('/plant-registry/plants'))
  names.byId = Object.fromEntries(plants.map(p => [p.plantId, p.name]))
  names.loaded = true
  return plants
}

export const plantRegistryApi = {
  /** @returns {Promise<{ found: boolean, plantId: string, name?: string }>} */
  lookup: plantId => (PLANT_REGISTRY_USE_MOCK ? mock.lookupPlant(plantId) : http.get(`/plant-registry/plants/${enc(plantId)}`)),
  /** @returns {Promise<Array<{ plantId: string, name: string }>>} */
  listPlants,
  /** @returns {Promise<Array<{ varietyId: string, name: string }>>} */
  listVarieties: plantId => (PLANT_REGISTRY_USE_MOCK ? mock.listVarieties(plantId) : http.get(`/plant-registry/plants/${enc(plantId)}/varieties`)),
  /** registered / protected: null = the registry does not say.
   *  @returns {Promise<{ found: boolean, varietyId: string, name?: string, registryStatus?: string, registered?: boolean|null, protected?: boolean|null }>} */
  varietyStatus: varietyId => (PLANT_REGISTRY_USE_MOCK ? mock.varietyStatus(varietyId) : http.get(`/plant-registry/varieties/${enc(varietyId)}/status`)),
  /** Display name for a linked plantId (reactive). Call listPlants() first; until it answers the plantId itself is shown. */
  nameOf: plantId => {
    if (PLANT_REGISTRY_USE_MOCK) return mock.plantNameSync(plantId)
    return names.byId[plantId] || (names.loaded ? '(ไม่พบในทะเบียนพืช)' : plantId)
  }
}
