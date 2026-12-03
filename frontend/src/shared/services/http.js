/* Thin fetch wrapper for the Spring Boot REST API (shared by every subsystem).
   Sends the signed-in user's token as "Authorization: Bearer …"; a 401 answer signs the user out.
   Base URL: VITE_API_BASE_URL (e.g. /api, proxied by Vite) — or the team's VITE_API_URL + /api. */
const BASE = import.meta.env.VITE_API_BASE_URL ||
  (import.meta.env.VITE_API_URL ? `${String(import.meta.env.VITE_API_URL).replace(/\/$/, '')}/api` : '/api')

export class ApiError extends Error {
  constructor (message, status, body) { super(message); this.status = status; this.body = body }
}

/* Set by src/shared/auth/session.js (avoids an import cycle). */
let auth = { getToken: () => null, onUnauthorized: () => {} }
export const setAuthProvider = provider => { auth = { ...auth, ...provider } }

export async function request (method, path, body, { skipAuth = false } = {}) {
  const token = skipAuth ? null : auth.getToken()
  let res
  try {
    res = await fetch(BASE + path, {
      method,
      headers: {
        Accept: 'application/json',
        ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}),
        ...(token ? { Authorization: `Bearer ${token}` } : {})
      },
      body: body !== undefined ? JSON.stringify(body) : undefined
    })
  } catch {
    throw new ApiError('ไม่สามารถเชื่อมต่อระบบได้ กรุณาลองใหม่อีกครั้ง', 0, null)
  }
  const text = await res.text()
  let data = null
  try { data = text ? JSON.parse(text) : null } catch { data = { message: text } }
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

export const USE_MOCK = String(import.meta.env.VITE_USE_MOCK ?? 'true') !== 'false'
