import { http, USE_MOCK } from '@/shared/services/http'
import * as mock from '../mocks/inspections'

const enc = encodeURIComponent
const API_ORIGIN = String(import.meta.env.VITE_API_URL || 'http://localhost:8080').replace(/\/$/, '')

export const inspectionApi = {
  listQueue: () => (USE_MOCK ? mock.listInspectionQueue() : http.get('/inspections/queue')),
  getDetail: id => (USE_MOCK ? mock.getInspectionDetail(id) : http.get(`/inspections/${enc(id)}`)),
  assignTask: (id, payload) =>
    USE_MOCK ? mock.assignTask(id, payload) : http.post(`/inspections/${enc(id)}/assign`, payload),
  startReview: id =>
    USE_MOCK ? mock.startReview(id) : http.post(`/inspections/${enc(id)}/start-review`, {}),
  verifyDocument: (id, docId, payload) =>
    USE_MOCK
      ? mock.verifyDocument(id, docId, payload)
      : http.put(`/inspections/${enc(id)}/documents/${enc(docId)}`, payload),
  submitDecision: (id, payload) =>
    USE_MOCK
      ? mock.submitInspectionDecision(id, payload)
      : http.post(`/inspections/${enc(id)}/decision`, payload),
  resolveFileUrl: fileUrl => {
    if (!fileUrl || fileUrl.startsWith('#') || fileUrl.startsWith('http') || fileUrl.startsWith('blob:')) return fileUrl
    if (import.meta.env.VITE_API_BASE_URL) return fileUrl
    return fileUrl.startsWith('/') ? `${API_ORIGIN}${fileUrl}` : fileUrl
  },
  resetMock: () => mock.resetMockInspections()
}
