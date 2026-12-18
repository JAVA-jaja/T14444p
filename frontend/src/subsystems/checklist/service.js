import { request, http } from '@/shared/services/http'

const base = '/checklists'
const part = value => encodeURIComponent(value)
export const fileTypes = ['pdf', 'jpg', 'jpeg', 'png', 'doc', 'docx', 'xls', 'xlsx']
export const checklistApi = {
  templates: () => http.get(base + '/templates'),
  createTemplate: data => http.post(base + '/templates', data),
  setActive: (id, active) => http.patch(base + '/templates/' + part(id) + '/active', { active }),
  sample: (id, itemId, file) => upload(base + '/templates/' + part(id) + '/items/' + part(itemId) + '/sample', file),
  sampleDownload: (id, itemId, name) => download(base + '/templates/' + part(id) + '/items/' + part(itemId) + '/sample', name),
  mine: () => http.get(base),
  create: data => http.post(base, data),
  get: id => http.get(base + '/' + part(id)),
  check: (id, itemId, checked) => http.patch(base + '/' + part(id) + '/items/' + part(itemId), { checked }),
  upload: (id, itemId, file) => upload(base + '/' + part(id) + '/items/' + part(itemId) + '/file', file),
  remove: (id, itemId) => http.delete(base + '/' + part(id) + '/items/' + part(itemId) + '/file'),
  download: (id, itemId, name) => download(base + '/' + part(id) + '/items/' + part(itemId) + '/file', name),
  itemSample: (id, itemId, name) => download(base + '/' + part(id) + '/items/' + part(itemId) + '/sample', name)
}

function upload (path, file) {
  const form = new FormData()
  form.append('file', file)
  return request('POST', path, form)
}

async function download (path, name) {
  const blob = await request('GET', path, undefined, { responseType: 'blob' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = name || 'document'
  link.click()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}

export const statusLabel = status => status === 'ready' ? 'พร้อมดำเนินการ' : 'กำลังเตรียมเอกสาร'
