import { watch } from 'vue'
import { sessionState, can, onUnauthorized } from './session'

/* Route guard for every page of every subsystem:
   1. Not signed in → /login (then back to the page that was asked for). Pages with meta.public skip this.
   2. Signed in but the role lacks meta.permission → 403 page — from the sidebar, a link or a typed URL.
   When the role changes (demo role switch) or the user signs out, the open page is checked again. */
export const FORBIDDEN = 'forbidden'
export const LOGIN = 'login'

export const canOpen = route => can(route?.meta?.permission)

export function installGuard (router) {
  router.beforeEach(to => {
    if (to.meta.public) {
      if (to.name === LOGIN && sessionState.auth.signedIn) return to.query.redirect ? String(to.query.redirect) : '/'
      return true
    }
    if (!sessionState.auth.signedIn) return { name: LOGIN, query: to.fullPath !== '/' ? { redirect: to.fullPath } : {}, replace: true }
    if (to.name === FORBIDDEN || canOpen(to)) return true
    return { name: FORBIDDEN, query: { from: to.fullPath }, replace: true }
  })

  const toLogin = () => {
    const cur = router.currentRoute.value
    if (!cur.meta.public) router.replace({ name: LOGIN, query: { redirect: cur.fullPath } })
  }
  onUnauthorized(toLogin)
  watch(() => sessionState.auth.signedIn, signedIn => { if (!signedIn) toLogin() })

  watch(() => sessionState.role, () => {
    const cur = router.currentRoute.value
    if (cur.meta.public) return
    if (cur.name === FORBIDDEN) {
      const from = cur.query.from && router.resolve(String(cur.query.from))
      if (from && canOpen(from)) router.replace(from.fullPath)
    } else if (!canOpen(cur)) {
      router.replace({ name: FORBIDDEN, query: { from: cur.fullPath } })
    }
  })
}
