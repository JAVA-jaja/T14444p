/* API of ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม as the frontend needs it.

   Backend: backend/src/main/java/th/ac/ipm/auth/plantcheck (Spring Boot + MongoDB).
   Which one is used: VITE_PLANT_CHECK_USE_MOCK (true = demo data in ./mocks, false = the backend);
   when it is not set, VITE_USE_MOCK decides. So this system can use the backend while the other
   systems (plant registry, countries, law repository) still use their demo data.
   Plants/varieties come from plantRegistryApi and countries from countryApi (both in src/shared/services). */
import { http, USE_MOCK } from '@/shared/services/http'
import { plantRegistryApi, PLANT_REGISTRY_USE_MOCK } from '@/shared/services/plantRegistryApi'
import * as mock from '@/subsystems/plant-activity/mocks/mockServer'
import * as adminMock from '@/subsystems/plant-activity/mocks/adminMockServer'

const flag = import.meta.env.VITE_PLANT_CHECK_USE_MOCK
export const PLANT_CHECK_USE_MOCK = flag === undefined || flag === '' ? USE_MOCK : String(flag) !== 'false'

/* Who the user is: the backend reads it from the token the shared http client sends (see http.js). */

const pick = (mockFn, realFn) => (...args) => (PLANT_CHECK_USE_MOCK ? mockFn(...args) : realFn(...args))
const q = o => new URLSearchParams(o).toString()

export const plantCheckApi = {
  /** U1: the plants to choose from: those the registry has a variety of (demo registry: every plant) → [{ plantId, name }] */
  listPlants: () => (PLANT_CHECK_USE_MOCK || PLANT_REGISTRY_USE_MOCK ? plantRegistryApi.listPlants() : http.get('/plant-check/plants')),
  /** FR4 / U2: do requirements for this plant + activity differ by variety? → { needsVariety } */
  needsVariety: pick(mock.needsVariety, (plantId, activity) => http.get(`/plant-check/variety-dependence?${q({ plantId, activity })}`)),
  /** U3–U4: { plantId, activity, varietyId?, countryCode? } → result (overall, items with versions, documents, warnings) */
  evaluate: pick(mock.evaluate, input => http.post('/plant-check/evaluate', input)),
  /** U5: saves a snapshot of the result for the signed-in farmer → { id } */
  saveCheck: pick(mock.saveCheck, result => http.post('/plant-check/checks', result)),
  /** U6: the signed-in farmer's saved checks, newest first */
  listMyChecks: pick(mock.listMyChecks, () => http.get('/plant-check/checks/me')),
  /** U6 / U7: one saved check of the signed-in farmer (404 if it is not theirs) */
  getMyCheck: pick(mock.getMyCheck, id => http.get(`/plant-check/checks/${encodeURIComponent(id)}`))
}

/* Administrator side (U8–U13). Edits always go to the requirement's single draft version;
   published versions are read-only. Every endpoint needs the plant.manage permission on the backend. */
const R = id => `/plant-check/requirements/${encodeURIComponent(id)}`
export const plantAdminApi = {
  /** Dashboard: counts by state, requirements missing documents/references, latest published versions */
  summary: pick(adminMock.summary, () => http.get('/plant-check/admin/summary')),
  /** U8 */
  listRequirements: pick(adminMock.listRequirements, () => http.get('/plant-check/requirements')),
  getRequirement: pick(adminMock.getRequirement, id => http.get(R(id))),
  createRequirement: pick(adminMock.createRequirement, data => http.post('/plant-check/requirements', data)),
  /** U12: copy the latest version into a new draft / edit draft fields incl. effective date / discard */
  createDraft: pick(adminMock.createDraft, id => http.post(`${R(id)}/versions`)),
  updateDraft: pick(adminMock.updateDraft, (id, data) => http.put(`${R(id)}/versions/draft`, data)),
  discardDraft: pick(adminMock.discardDraft, id => http.delete(`${R(id)}/versions/draft`)),
  /** U9 / U10 / U11 (on the draft) */
  updateApplicability: pick(adminMock.updateApplicability, (id, rows) => http.put(`${R(id)}/versions/draft/applicability`, rows)),
  updateDocuments: pick(adminMock.updateDocuments, (id, docs) => http.put(`${R(id)}/versions/draft/documents`, docs)),
  updateRequirementReferences: pick(adminMock.updateRequirementReferences, (id, ids) => http.put(`${R(id)}/versions/draft/references`, ids)),
  /** U13 */
  listDrafts: pick(adminMock.listDrafts, () => http.get('/plant-check/requirements/drafts')),
  reviewDraft: pick(adminMock.reviewDraft, id => http.post(`${R(id)}/versions/draft/review`)),
  publishDraft: pick(adminMock.publishDraft, id => http.post(`${R(id)}/versions/draft/publish`)),
  /** U12: last day of use of the current version: { endsOn, note } (endsOn '' = take the end date away) */
  setEnd: pick(adminMock.setEnd, (id, data) => http.put(`${R(id)}/end`, data)),
  /** A cited law changed after publishing (lawAlerts): the Admin confirms the version in use is not affected */
  confirmLawChangesReviewed: pick(adminMock.confirmLawChangesReviewed, id => http.post(`${R(id)}/law-alerts/reviewed`)),
  /** U11: legal reference list (law from ระบบคลังกฎหมายและมาตรฐาน by lawId, or external title + link) */
  listReferences: pick(adminMock.listReferences, () => http.get('/plant-check/legal-references')),
  createReference: pick(adminMock.createReference, data => http.post('/plant-check/legal-references', data)),
  updateReference: pick(adminMock.updateReference, (id, data) => http.put(`/plant-check/legal-references/${encodeURIComponent(id)}`, data))
}

/** Same rules as the backend's publish check (used to show the checklist before publishing). */
export { publishCheck } from '@/subsystems/plant-activity/mocks/adminMockServer'
