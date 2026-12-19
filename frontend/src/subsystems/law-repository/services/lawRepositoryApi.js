/* API of ระบบคลังกฎหมายและมาตรฐาน as the frontend needs it.

   Backend: backend/src/main/java/th/ac/ipm/auth/lawrepo (Spring Boot + MongoDB), every path under /law-repository.
   Which one is used: VITE_LAW_USE_MOCK (true = demo data in ./mocks, false = the backend); when it is not set,
   VITE_USE_MOCK decides. Pages never call fetch directly — only this module (through store/repository.js). */
import { http, USE_MOCK } from '@/shared/services/http'
import * as mock from '@/subsystems/law-repository/mocks/mockServer'

const flag = import.meta.env.VITE_LAW_USE_MOCK
export const LAW_USE_MOCK = flag === undefined || flag === '' ? USE_MOCK : String(flag) !== 'false'

const R = '/law-repository'
const api = {
  get: p => http.get(R + p),
  post: (p, b) => http.post(R + p, b),
  put: (p, b) => http.put(R + p, b),
  patch: (p, b) => http.patch(R + p, b),
  delete: p => http.delete(R + p)
}
const pick = (mockFn, realFn) => (...args) => (LAW_USE_MOCK ? mockFn(...args) : realFn(...args))
const enc = encodeURIComponent

export const lawRepositoryApi = {
  /* ---- read ---- */
  listLaws: pick(mock.listLaws, () => api.get('/laws')),
  listTopics: pick(mock.listTopics, () => api.get('/topics')),
  listSummaries: pick(mock.listSummaries, () => api.get('/summaries')),
  listVerifications: pick(mock.listVerifications, () => api.get('/verifications')),
  listEdits: pick(mock.listEdits, () => api.get('/edits')),

  /* ---- search (3.4) — the backend also records the search log ---- */
  searchLaws: pick(mock.searchLaws, (criteria, conditionLabels = []) => api.post('/laws/search', { ...criteria, conditionLabels })),
  listMySearchLog: pick(mock.listMySearchLog, () => api.get('/search-logs/me')),

  /* ---- law main data (3.1) ---- */
  createLaw: pick(mock.createLaw, data => api.post('/laws', data)),
  updateLaw: pick(mock.updateLaw, (id, data) => api.put(`/laws/${id}`, data)),

  /* ---- versions (3.2) ---- */
  saveVersionContent: pick(mock.saveVersionContent, (id, no, data) => api.put(`/laws/${id}/versions/${no}/content`, data)),
  editVersionMinor: pick(mock.editVersionMinor, (id, no, data) => api.patch(`/laws/${id}/versions/${no}`, data)),
  createVersion: pick(mock.createVersion, (id, data) => api.post(`/laws/${id}/versions`, data)),

  /* ---- summary (FR6) ---- */
  saveSummary: pick(mock.saveSummary, (id, no, data) => api.put(`/laws/${id}/versions/${no}/summary`, data)),

  /* ---- topics (3.8) ---- */
  createTopic: pick(mock.createTopic, name => api.post('/topics', { name })),
  renameTopic: pick(mock.renameTopic, (topicId, name) => api.put(`/topics/${topicId}`, { name })),
  linkTopic: pick(mock.linkTopic, (lawId, topicId) => api.post(`/laws/${lawId}/topics`, { topicId })),
  unlinkTopic: pick(mock.unlinkTopic, (lawId, topicId) => api.delete(`/laws/${lawId}/topics/${enc(topicId)}`)),

  /* ---- plant links by plantId (3.8) ---- */
  linkPlant: pick(mock.linkPlant, (lawId, plantId, relation) => api.post(`/laws/${lawId}/plants`, { plantId, relation })),
  unlinkPlant: pick(mock.unlinkPlant, (lawId, plantId) => api.delete(`/laws/${lawId}/plants/${enc(plantId)}`)),

  /* ---- import real laws from สำนักงานคณะกรรมการกฤษฎีกา (backend only: the browser cannot call that site) ---- */
  searchOcs: pick(mock.searchOcs, (q, page = 1) => api.get(`/import/ocs/search?q=${enc(q)}&page=${page}`)),
  previewOcs: pick(mock.previewOcs, timelineId => api.get(`/import/ocs/document?id=${enc(timelineId)}`)),
  importOcs: pick(mock.importOcs, data => api.post('/import/ocs', data)),

  /* ---- verification (3.6) ---- */
  recordVerification: pick(mock.recordVerification, data => api.post('/verifications', data))
}
