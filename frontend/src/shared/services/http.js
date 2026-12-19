/* Thin fetch wrapper for the Spring Boot REST API (shared by every subsystem).
   Sends the signed-in user's token as "Authorization: Bearer …"; a 401 answer signs the user out.
   Base URL: VITE_API_BASE_URL if set (e.g. /api through the Vite proxy); otherwise the same address the
   team's original login page used: (VITE_API_URL || http://localhost:8080) + /api. */
const BASE = import.meta.env.VITE_API_BASE_URL ||
  `${String(import.meta.env.VITE_API_URL || 'http://localhost:8080').replace(/\/$/, '')}/api`

export class ApiError extends Error {
  constructor (message, status, body) { super(message); this.status = status; this.body = body }
}

/* Set by src/shared/auth/session.js (avoids an import cycle).
   getIdentity: TEMPORARY headers that say who the user is (X-User-Name, X-User-Role), because the team's login
   does not yet let the backend resolve the token. Remove when ระบบจัดการผู้ใช้งานและสิทธิ์เข้าถึง does. */
let auth = { getToken: () => null, getIdentity: () => ({}), onUnauthorized: () => {} }
export const setAuthProvider = provider => { auth = { ...auth, ...provider } }

export async function request (method, path, body, { skipAuth = false, headers: extraHeaders = {}, responseType = 'json' } = {}) {
  const token = skipAuth ? null : auth.getToken()
  const multipart = typeof FormData !== 'undefined' && body instanceof FormData
  let res
  try {
    res = await fetch(BASE + path, {
      method,
      credentials: 'include',
      headers: {
        Accept: 'application/json',
        ...(body !== undefined && !multipart ? { 'Content-Type': 'application/json' } : {}),
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...(skipAuth ? {} : auth.getIdentity()),
        ...extraHeaders
      },
      body: body === undefined ? undefined : multipart ? body : JSON.stringify(body)
    })
  } catch {
    throw new ApiError('ไม่สามารถเชื่อมต่อระบบได้ กรุณาลองใหม่อีกครั้ง', 0, null)
  }
  if (res.ok && responseType === 'blob') return res.blob()
  const text = await res.text()
  let data = null
  try { data = text ? JSON.parse(text) : null } catch { data = null } // e.g. an HTML error page: never show it as a message
  if (res.status === 401 && !skipAuth) auth.onUnauthorized()
  if (!res.ok) throw new ApiError(data?.message || `HTTP ${res.status}`, res.status, data)
  return data
}

export const http = {
  get: p => request('GET', p),
  post: (p, b, o) => request('POST', p, b ?? {}, o),
  put: (p, b) => request('PUT', p, b ?? {}),
  patch: (p, b) => request('PATCH', p, b ?? {}),
  delete: p => request('DELETE', p)
}

/** Subsystem data: demo data in the browser unless VITE_USE_MOCK=false. */
export const USE_MOCK = String(import.meta.env.VITE_USE_MOCK ?? 'true') !== 'false'
/** Sign-in: the real backend (as the original login page) unless VITE_DEMO_LOGIN=true (demo users, no backend). */
export const DEMO_LOGIN_ENABLED = String(import.meta.env.VITE_DEMO_LOGIN ?? 'false') === 'true'
