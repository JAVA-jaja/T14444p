/* Country list (table Country: ISO 3166-1 destination countries, Thailand left out). Real reference data that
   ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม keeps (RuleScope and CheckRecord are its only users), so it follows that
   system's switch: VITE_PLANT_CHECK_USE_MOCK (when not set, VITE_USE_MOCK).
   Backend: GET /api/plant-check/countries → [{ code, name, nameEn }] in Thai alphabetical order.
   Without the backend: the same list from src/shared/data/countries.js. */
import { http, USE_MOCK } from '@/shared/services/http'
import * as mock from '@/shared/mocks/countries'

const flag = import.meta.env.VITE_PLANT_CHECK_USE_MOCK
const USE_COUNTRY_MOCK = flag === undefined || flag === '' ? USE_MOCK : String(flag) !== 'false'

export const countryApi = {
  /** @returns {Promise<Array<{ code: string, name: string, nameEn: string }>>} */
  list: () => (USE_COUNTRY_MOCK ? mock.listCountries() : http.get('/plant-check/countries')),
  nameOf: code => mock.countryNameSync(code)
}
