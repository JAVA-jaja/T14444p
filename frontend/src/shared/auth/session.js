import { reactive, computed } from 'vue'
import { can as roleCan, ROLES } from './permissions'
import { http, setAuthProvider, DEMO_LOGIN_ENABLED } from '@/shared/services/http'

/* Who is signed in and with which role (shared by every subsystem).
   Sign-in calls the team's endpoint POST /api/auth/login (backend/…/AuthController) exactly like the
   original login page did (same URL, body and token key). Demo sign-in only when VITE_DEMO_LOGIN=true.
   Identity and role belong to ระบบจัดการผู้ใช้งานและสิทธิ์เข้าถึง; subsystems never manage them.
   ROLE: the backend does not return a role yet. When the login answer includes `role`
   ('Admin' | 'Verifier' | 'Farmer' | 'Public') and `name`, they are used. Until then the role comes
   from the prototype tools in the sidebar (default: Public = least access). */
export const DEMO_USERS = {
  Admin: { name: 'สมชาย ใจดี', roleLabel: 'ผู้ดูแลระบบ' },
  Verifier: { name: 'วิภา ตรวจดี', roleLabel: 'ผู้ตรวจสอบข้อมูล' },
  Farmer: { name: 'ประยูร ทำนาดี', roleLabel: 'เกษตรกร' },
  Public: { name: 'ผู้เยี่ยมชม', roleLabel: 'บุคคลทั่วไป' }
}

const KEY = 'plant-rights-session'
const TEAM_TOKEN_KEY = 'plant-rights-token' // key used by the team's original login page
const read = () => { try { return JSON.parse(localStorage.getItem(KEY) || sessionStorage.getItem(KEY) || 'null') } catch { return null } }
const saved = read()

const state = reactive({
  role: saved?.role && ROLES.includes(saved.role) ? saved.role : 'Admin',
  auth: { signedIn: !!saved?.token, token: saved?.token || null, username: saved?.username || '', name: saved?.name || '', remember: !!saved?.remember },
  /* Prototype-only switches to show error states without a backend. */
  simulate: { searchError: false, saveError: false }
})

function persist () {
  const store = state.auth.remember ? localStorage : sessionStorage
  try {
    localStorage.removeItem(KEY); sessionStorage.removeItem(KEY)
    if (state.auth.signedIn) {
      store.setItem(KEY, JSON.stringify({ token: state.auth.token, username: state.auth.username, name: state.auth.name, role: state.role, remember: state.auth.remember }))
      sessionStorage.setItem(TEAM_TOKEN_KEY, state.auth.token)
    } else sessionStorage.removeItem(TEAM_TOKEN_KEY)
  } catch { /* storage unavailable */ }
}

/* Demo sign-in (VITE_DEMO_LOGIN=true, for prototypes without a backend): username admin / verifier / farmer / public picks the role; any password. */
const DEMO_LOGIN = { admin: 'Admin', verifier: 'Verifier', farmer: 'Farmer', public: 'Public' }

/** Signs in. Throws an Error with a Thai message on failure. */
export async function signIn ({ username, password, remember }) {
  let result
  if (DEMO_LOGIN_ENABLED) {
    await new Promise(r => setTimeout(r, 300))
    const role = DEMO_LOGIN[username.trim().toLowerCase()] || 'Public'
    result = { token: `demo-${Date.now()}`, role, name: DEMO_USERS[role].name }
  } else {
    result = await http.post('/auth/login', { username: username.trim(), password, remember }, { skipAuth: true })
  }
  state.auth = { signedIn: true, token: result.token, username: username.trim(), name: result.name || '', remember: !!remember }
  state.role = ROLES.includes(result.role) ? result.role : 'Public'
  persist()
}

export function signOut () {
  state.auth = { signedIn: false, token: null, username: '', name: '', remember: false }
  persist()
}

/* Every API call sends the token; a 401 signs out (the route guard then shows /login). */
let unauthorizedHandler = () => {}
export const onUnauthorized = fn => { unauthorizedHandler = fn }
setAuthProvider({
  getToken: () => state.auth.token,
  // TEMPORARY (see http.js): who is signed in, read by the backend's CurrentUser.java
  getIdentity: () => (state.auth.signedIn ? { 'X-User-Name': encodeURIComponent(currentUserName()), 'X-User-Role': state.role } : {}),
  onUnauthorized: () => { signOut(); unauthorizedHandler() }
})

/** Permission check for the signed-in user (see permissions.js). */
export const can = permission => roleCan(state.role, permission)

export function useSession () {
  const user = computed(() => ({
    /* demo login → demo names; real login → name from the backend, else the username typed */
    name: DEMO_LOGIN_ENABLED ? DEMO_USERS[state.role].name : (state.auth.name || state.auth.username || DEMO_USERS[state.role].name),
    roleLabel: DEMO_USERS[state.role].roleLabel
  }))
  return {
    state,
    user,
    can,
    /* Named shortcuts kept for existing pages; they read the permission table. */
    isAdmin: computed(() => can('law.manage')),
    canVerify: computed(() => can('law.verify')),
    canSeeEdits: computed(() => can('law.editHistory.view')),
    setRole: role => { state.role = role; persist() },
    signOut
  }
}

/** Plain access for non-component code (services, mocks). */
export const sessionState = state
export const currentUserName = () => DEMO_USERS[state.role].name
export const persistSession = persist
