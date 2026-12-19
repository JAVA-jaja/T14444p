/* Read-only access to ระบบทะเบียนพันธุ์พืช (another subsystem).
   Subsystems store only plantId / varietyId references and never create or edit plant data.
   STATUS: the plant-registry API is owned by another team and is not connected yet;
   the mock (src/shared/mocks/plantRegistry.js) uses a small demo registry.
   The paths below are a proposal to agree with that team. */
import { http, USE_MOCK } from '@/shared/services/http'
import * as mock from '@/shared/mocks/plantRegistry'

const enc = encodeURIComponent

export const plantRegistryApi = {
  /** @returns {Promise<{ found: boolean, plantId: string, name?: string }>} */
  lookup: plantId => (USE_MOCK ? mock.lookupPlant(plantId) : http.get(`/plant-registry/plants/${enc(plantId)}`)),
  /** @returns {Promise<Array<{ plantId: string, name: string }>>} */
  listPlants: () => (USE_MOCK ? mock.listPlants() : http.get('/plant-registry/plants')),
  /** @returns {Promise<Array<{ varietyId: string, name: string }>>} */
  listVarieties: plantId => (USE_MOCK ? mock.listVarieties(plantId) : http.get(`/plant-registry/plants/${enc(plantId)}/varieties`)),
  /** @returns {Promise<{ found: boolean, varietyId: string, name?: string, registered?: boolean, protected?: boolean }>} */
  varietyStatus: varietyId => (USE_MOCK ? mock.varietyStatus(varietyId) : http.get(`/plant-registry/varieties/${enc(varietyId)}/status`)),
  /** Display name for a linked plantId (cached registry names). */
  nameOf: plantId => mock.plantNameSync(plantId)
}
