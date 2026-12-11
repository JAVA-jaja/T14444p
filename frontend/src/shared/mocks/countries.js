/* Country list used when the backend is not used. Not demo data: it is the real ISO 3166-1 list
   (src/shared/data/countries.js, the same as the backend's table Country). */
import { COUNTRY_LIST } from '@/shared/data/countries'

export const COUNTRIES = COUNTRY_LIST
const byCode = new Map(COUNTRY_LIST.map(c => [c.code, c]))
export const countryNameSync = code => byCode.get(code)?.name || code

export async function listCountries () {
  await new Promise(r => setTimeout(r, 150))
  return COUNTRY_LIST.map(c => ({ ...c }))
}
