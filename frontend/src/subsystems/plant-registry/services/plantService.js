import { http, USE_MOCK, ApiError } from '@/shared/services/http'
import { sessionState, currentUserName, signOut } from '@/shared/auth/session'
import { initialPlantVarieties, initialPlantHistories } from '../mocks/plantVarieties'

const clone = v => JSON.parse(JSON.stringify(v))
const wait = ms => new Promise(resolve => setTimeout(resolve, ms))

const API_BASE = import.meta.env.VITE_API_BASE_URL ||
  `${String(import.meta.env.VITE_API_URL || 'http://localhost:8080').replace(/\/$/, '')}/api`

const API_ORIGIN = import.meta.env.VITE_API_URL
  ? String(import.meta.env.VITE_API_URL).replace(/\/$/, '')
  : (String(import.meta.env.VITE_API_BASE_URL || '').startsWith('/') ? '' : 'http://localhost:8080')

const MAX_PHOTO_BYTES = 5 * 1024 * 1024
const ALLOWED_PHOTO_TYPES = ['image/jpeg', 'image/png']
const INVALID_PHOTO_MSG = 'ไฟล์รูปภาพไม่รองรับหรือขนาดเกินกำหนด (รองรับ JPG/PNG ไม่เกิน 5MB)'

// เก็บสถานะจำลองไว้ในหน่วยความจำระหว่างเปิดแอป (ใช้เมื่อ VITE_USE_MOCK=true)
const mockVarieties = clone(initialPlantVarieties)
const mockHistories = clone(initialPlantHistories)

export function getStatusMeta (status) {
  switch (status) {
    case 'NATIVE':
      return { value: 'NATIVE', label: 'พันธุ์พื้นเมือง', badgeClass: 'b-sage', icon: 'check-circle' }
    case 'NEW_REGISTERED':
      return { value: 'NEW_REGISTERED', label: 'พันธุ์ใหม่ที่จดทะเบียน', badgeClass: 'b-olive', icon: 'award' }
    case 'CONTROLLED':
      return { value: 'CONTROLLED', label: 'พันธุ์ควบคุม', badgeClass: 'b-warn', icon: 'alert-circle' }
    default:
      return { value: status, label: status || 'ไม่ระบุ', badgeClass: 'b-neu', icon: 'info' }
  }
}

export function validatePhotoFile (file) {
  if (!file) return null
  const name = (file.name || '').toLowerCase()
  const validExt = name.endsWith('.jpg') || name.endsWith('.jpeg') || name.endsWith('.png')
  const validMime = ALLOWED_PHOTO_TYPES.includes(file.type)
  if ((!validMime && !validExt) || file.size > MAX_PHOTO_BYTES) {
    return INVALID_PHOTO_MSG
  }
  return null
}

function resolveMediaUrl (url) {
  if (!url) return ''
  if (/^(https?:|data:|blob:)/i.test(url)) return url
  if (url.startsWith('/uploads/') && API_ORIGIN) return `${API_ORIGIN}${url}`
  return url
}

function toServerPhotoPath (url) {
  if (!url) return ''
  if (API_ORIGIN && url.startsWith(`${API_ORIGIN}/uploads/`)) {
    return url.slice(API_ORIGIN.length)
  }
  return url
}

function normalizePlant (item) {
  if (!item) return item
  return {
    ...item,
    photoUrls: Array.isArray(item.photoUrls) ? item.photoUrls.map(resolveMediaUrl) : []
  }
}

async function requestMultipart (method, path, formData) {
  const token = sessionState.auth.token
  let res
  try {
    res = await fetch(API_BASE + path, {
      method,
      headers: {
        Accept: 'application/json',
        ...(token ? { Authorization: `Bearer ${token}` } : {})
      },
      body: formData
    })
  } catch {
    throw new ApiError('ไม่สามารถเชื่อมต่อระบบได้ กรุณาลองใหม่อีกครั้ง', 0, null)
  }

  const text = await res.text()
  let data = null
  try { data = text ? JSON.parse(text) : null } catch { data = null }
  if (res.status === 401) {
    signOut()
  }
  if (!res.ok) {
    throw new ApiError(data?.message || `HTTP ${res.status}`, res.status, data)
  }
  return normalizePlant(data)
}

function buildMultipartBody (payload, photoFiles) {
  for (const file of photoFiles || []) {
    const err = validatePhotoFile(file)
    if (err) {
      throw new ApiError(err, 400, { status: 400, message: err })
    }
  }

  const dataObj = {
    name: payload.name,
    plantType: payload.plantType,
    traits: payload.traits,
    origin: payload.origin || null,
    harvestPeriod: payload.harvestPeriod || null,
    diseaseResistance: payload.diseaseResistance || null,
    legalRestrictions: payload.legalRestrictions || null,
    status: payload.status,
    plantId: payload.plantId || null,
    version: payload.version ?? null,
    removePhotoUrls: (payload.removePhotoUrls || []).map(toServerPhotoPath)
  }

  const fd = new FormData()
  fd.append('data', JSON.stringify(dataObj))
  for (const file of photoFiles || []) {
    fd.append('photos', file)
  }
  return fd
}

function fileToDataUrl (file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => resolve(String(reader.result || ''))
    reader.onerror = () => reject(new Error('ไม่สามารถอ่านไฟล์รูปภาพได้'))
    reader.readAsDataURL(file)
  })
}

async function readMockPhotos (files) {
  const urls = []
  for (const file of files || []) {
    const err = validatePhotoFile(file)
    if (err) {
      throw new ApiError(err, 400, { status: 400, message: err })
    }
    urls.push(await fileToDataUrl(file))
  }
  return urls
}

const cleanStr = v => {
  const t = v == null ? '' : String(v).trim()
  return t === '' ? null : t
}

function nextMockCode () {
  let max = 0
  for (const item of mockVarieties) {
    const match = /^PV-(\d+)$/i.exec(String(item.code || '').trim())
    if (match) {
      max = Math.max(max, Number(match[1]))
    }
  }
  return `PV-${String(max + 1).padStart(3, '0')}`
}

export const plantService = {
  /**
   * ค้นหาและแบ่งหน้ารายการพันธุ์พืช (S1 / S3)
   */
  async list ({ search = '', status = '', plantType = '', page = 1, size = 6 } = {}) {
    if (USE_MOCK) {
      await wait(200)
      if (sessionState.simulate.searchError) {
        throw new ApiError('ไม่สามารถค้นหาข้อมูลพันธุ์พืชได้ในขณะนี้ (จำลองข้อผิดพลาด)', 503, null)
      }

      const q = search.trim().toLowerCase()
      const filtered = mockVarieties.filter(item => {
        const matchSearch = !q ||
          item.name.toLowerCase().includes(q) ||
          item.code.toLowerCase().includes(q)
        const matchStatus = !status || item.status === status
        const matchType = !plantType || item.plantType === plantType
        return matchSearch && matchStatus && matchType
      })

      const total = filtered.length
      const safePage = Math.max(1, page)
      const start = (safePage - 1) * size
      const items = clone(filtered.slice(start, start + size))
      const plantTypes = [...new Set(mockVarieties.map(v => v.plantType).filter(Boolean))]

      return { items, page: safePage, size, total, plantTypes }
    }

    const qs = new URLSearchParams()
    qs.set('page', String(Math.max(1, page)))
    qs.set('size', String(size))
    if (search.trim()) qs.set('search', search.trim())
    if (status) qs.set('status', status)
    if (plantType) qs.set('plantType', plantType)

    const res = await http.get(`/v1/plant-varieties?${qs.toString()}`)
    const items = (res?.items || []).map(normalizePlant)
    const plantTypes = [...new Set(items.map(v => v.plantType).filter(Boolean))]
    return {
      items,
      page: res?.page ?? page,
      size: res?.size ?? size,
      total: res?.total ?? items.length,
      plantTypes
    }
  },

  /**
   * ดึงข้อมูลพันธุ์พืชรายตัว (S2)
   */
  async getById (id) {
    if (USE_MOCK) {
      await wait(160)
      if (sessionState.simulate.searchError) {
        throw new ApiError('ไม่สามารถโหลดรายละเอียดพันธุ์พืชได้ในขณะนี้ (จำลองข้อผิดพลาด)', 503, null)
      }
      const found = mockVarieties.find(v => v.id === id || v.code === id)
      if (!found) {
        throw new ApiError('ไม่พบข้อมูลพันธุ์พืช', 404, { status: 404, message: 'ไม่พบข้อมูลพันธุ์พืช' })
      }
      return clone(found)
    }

    const item = await http.get(`/v1/plant-varieties/${encodeURIComponent(id)}`)
    return normalizePlant(item)
  },

  /**
   * เพิ่มพันธุ์พืชใหม่ (S3 - Verifier)
   */
  async create (payload, photoFiles = []) {
    if (USE_MOCK) {
      await wait(250)
      if (sessionState.simulate.saveError) {
        throw new ApiError('ไม่สามารถบันทึกข้อมูลพันธุ์พืชได้ (จำลองข้อผิดพลาด)', 503, null)
      }

      const name = cleanStr(payload.name)
      const plantType = cleanStr(payload.plantType)
      const traits = cleanStr(payload.traits)
      const status = payload.status

      if (!name || !plantType || !traits || !status) {
        throw new ApiError('กรุณากรอกข้อมูลสำคัญให้ครบถ้วน', 400, { status: 400, message: 'กรุณากรอกข้อมูลสำคัญให้ครบถ้วน' })
      }

      const code = nextMockCode()

      const photoUrls = await readMockPhotos(photoFiles)
      const now = new Date().toISOString()
      const id = `pv-${Date.now()}`

      const created = {
        id,
        code,
        name,
        plantType,
        traits,
        origin: cleanStr(payload.origin) || '',
        harvestPeriod: cleanStr(payload.harvestPeriod) || '',
        diseaseResistance: cleanStr(payload.diseaseResistance) || '',
        legalRestrictions: cleanStr(payload.legalRestrictions) || '',
        status,
        plantId: cleanStr(payload.plantId) || '',
        photoUrls,
        createdAt: now,
        updatedAt: now,
        version: 1
      }

      mockVarieties.unshift(created)

      const changedData = {
        code: { old: null, new: code },
        name: { old: null, new: name },
        plantType: { old: null, new: plantType },
        status: { old: null, new: status }
      }
      if (photoUrls.length) {
        changedData.photoUrls = { old: [], new: photoUrls }
      }

      mockHistories[id] = [
        {
          id: `hist-${Date.now()}`,
          varietyId: id,
          officerId: 'VERIFIER-001',
          officerName: currentUserName(),
          action: 'CREATE',
          changedData,
          updatedAt: now
        }
      ]

      return clone(created)
    }

    const fd = buildMultipartBody(payload, photoFiles)
    return requestMultipart('POST', '/v1/plant-varieties', fd)
  },

  /**
   * แก้ไขข้อมูลพันธุ์พืช (S3 - Verifier)
   */
  async update (id, payload, photoFiles = []) {
    if (USE_MOCK) {
      await wait(250)
      if (sessionState.simulate.saveError) {
        throw new ApiError('ไม่สามารถบันทึกข้อมูลพันธุ์พืชได้ (จำลองข้อผิดพลาด)', 503, null)
      }

      const idx = mockVarieties.findIndex(v => v.id === id)
      if (idx < 0) {
        throw new ApiError('ไม่พบข้อมูลพันธุ์พืช', 404, { status: 404, message: 'ไม่พบข้อมูลพันธุ์พืช' })
      }

      const existing = mockVarieties[idx]
      if (payload.version != null && payload.version !== existing.version) {
        throw new ApiError('ข้อมูลถูกแก้ไขโดยผู้อื่น กรุณาโหลดใหม่', 409, { status: 409, message: 'ข้อมูลถูกแก้ไขโดยผู้อื่น กรุณาโหลดใหม่' })
      }

      const name = cleanStr(payload.name)
      const plantType = cleanStr(payload.plantType)
      const traits = cleanStr(payload.traits)
      const status = payload.status

      if (!name || !plantType || !traits || !status) {
        throw new ApiError('กรุณากรอกข้อมูลสำคัญให้ครบถ้วน', 400, { status: 400, message: 'กรุณากรอกข้อมูลสำคัญให้ครบถ้วน' })
      }

      const removeSet = new Set(payload.removePhotoUrls || [])
      const oldPhotos = existing.photoUrls || []
      const keptPhotos = oldPhotos.filter(u => !removeSet.has(u))
      const addedPhotos = await readMockPhotos(photoFiles)
      const nextPhotos = [...keptPhotos, ...addedPhotos]

      const nextValues = {
        name,
        plantType,
        traits,
        origin: cleanStr(payload.origin) || '',
        harvestPeriod: cleanStr(payload.harvestPeriod) || '',
        diseaseResistance: cleanStr(payload.diseaseResistance) || '',
        legalRestrictions: cleanStr(payload.legalRestrictions) || '',
        status
      }

      const changedData = {}
      const trackedFields = ['name', 'plantType', 'traits', 'origin', 'harvestPeriod', 'diseaseResistance', 'legalRestrictions']
      for (const f of trackedFields) {
        const oldVal = cleanStr(existing[f])
        const newVal = cleanStr(nextValues[f])
        if (oldVal !== newVal) {
          changedData[f] = { old: oldVal, new: newVal }
        }
      }

      const statusChanged = existing.status !== status
      if (statusChanged) {
        changedData.status = { old: existing.status, new: status }
      }

      if (JSON.stringify(oldPhotos) !== JSON.stringify(nextPhotos)) {
        changedData.photoUrls = { old: oldPhotos, new: nextPhotos }
      }

      // ถ้าไม่มีค่าใดเปลี่ยน ไม่สร้างประวัติ
      if (Object.keys(changedData).length === 0) {
        return clone(existing)
      }

      const now = new Date().toISOString()
      const updated = {
        ...existing,
        ...nextValues,
        photoUrls: nextPhotos,
        updatedAt: now,
        version: (existing.version || 1) + 1
      }
      mockVarieties[idx] = updated

      if (!mockHistories[id]) mockHistories[id] = []
      mockHistories[id].unshift({
        id: `hist-${Date.now()}`,
        varietyId: id,
        officerId: 'VERIFIER-001',
        officerName: currentUserName(),
        action: statusChanged ? 'STATUS_CHANGE' : 'UPDATE',
        changedData,
        updatedAt: now
      })

      return clone(updated)
    }

    const fd = buildMultipartBody(payload, photoFiles)
    return requestMultipart('PUT', `/v1/plant-varieties/${encodeURIComponent(id)}`, fd)
  },

  /**
   * ดึงประวัติการแก้ไขของพันธุ์พืช (S3 - Verifier)
   */
  async getHistories (id) {
    if (USE_MOCK) {
      await wait(160)
      if (sessionState.simulate.searchError) {
        throw new ApiError('ไม่สามารถโหลดประวัติการแก้ไขได้ในขณะนี้', 503, null)
      }
      return clone(mockHistories[id] || [])
    }

    const res = await http.get(`/v1/plant-varieties/${encodeURIComponent(id)}/histories`)
    return Array.isArray(res) ? res : []
  }
}
