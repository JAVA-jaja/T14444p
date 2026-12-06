/* Where a law's text comes from. Laws imported from the Office of the Council of State (searchlaw.ocs.go.th) carry their
   source and a link to the document there; such text is the government's own wording. This says only where the text
   comes from: whether a summary is correct is still decided by a Verifier (verification history). */

/** Host of a link ("https://www.ocs.go.th/x" → "ocs.go.th"). Empty when not a URL. */
export function hostOf (url) {
  try { return new URL(url).hostname.replace(/^www\./, '') } catch { return '' }
}

/** Thai government sites (.go.th). */
export const isGovernmentHost = host => /(^|\.)go\.th$/.test(host || '')

/** True when the law names its source and its source link is on a Thai government site. */
export const isOfficialText = law => !!law?.source && isGovernmentHost(hostOf(law.sourceUrl))

/** Effective date (ISO) of the law's current version (highest number), or '' when it has none. */
export function currentEffectiveOn (law) {
  const vs = law?.versions || []
  if (!vs.length) return ''
  return vs.reduce((a, b) => (b.no > a.no ? b : a)).effectiveOn || ''
}

/** Laws ordered by the effective date of their current version, newest first (laws without a date last). */
export const byEffectiveDesc = laws => [...(laws || [])].sort((a, b) => currentEffectiveOn(b).localeCompare(currentEffectiveOn(a)))
