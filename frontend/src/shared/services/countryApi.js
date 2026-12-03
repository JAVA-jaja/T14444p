/* Central country list of the platform (master data, read-only).
   STATUS: no platform API yet — uses src/shared/mocks/countries.js. Path is a proposal. */
import { http, USE_MOCK } from '@/shared/services/http'
import * as mock from '@/shared/mocks/countries'

export const countryApi = {
  /** @returns {Promise<Array<{ code: string, name: string }>>} */
  list: () => (USE_MOCK ? mock.listCountries() : http.get('/master/countries')),
  nameOf: code => mock.countryNameSync(code)
}
