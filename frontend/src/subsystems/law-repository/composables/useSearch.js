import { reactive } from 'vue'
import { actions, topicName } from '@/subsystems/law-repository/store/repository'

/* Search criteria and results shared by the search form and the results page (spec 3.4). */
const emptyCriteria = () => ({ keyword: '', scope: { name: true, content: true, summary: true }, lawName: '', plant: '', topicId: '', type: '', status: '' })

export const search = reactive({
  criteria: emptyCriteria(),
  page: 1,
  loading: false,
  error: null,
  resultIds: null,
  needsCondition: false
})

const SCOPE_LABEL = { name: 'ชื่อกฎหมาย', content: 'เนื้อหาฉบับเต็ม', summary: 'สรุปกฎหมาย' }

/** Selected conditions as removable chips: [key, label]. */
export function conditionList (q = search.criteria) {
  const c = []
  if (q.keyword) c.push(['keyword', `คำค้น: ${q.keyword}`])
  if (q.keyword && !(q.scope.name && q.scope.content && q.scope.summary)) {
    c.push(['scope', 'ค้นคำสำคัญใน: ' + Object.keys(SCOPE_LABEL).filter(k => q.scope[k]).map(k => SCOPE_LABEL[k]).join(', ')])
  }
  if (q.lawName) c.push(['lawName', `ชื่อกฎหมาย: ${q.lawName}`])
  if (q.plant) c.push(['plant', `ชื่อพืช: ${q.plant}`])
  if (q.topicId) c.push(['topicId', `หัวข้อ: ${topicName(q.topicId)}`])
  if (q.type) c.push(['type', `ประเภท: ${q.type}`])
  if (q.status) c.push(['status', `สถานะ: ${q.status}`])
  return c
}

export function removeCondition (key) {
  if (key === 'scope') search.criteria.scope = { name: true, content: true, summary: true }
  else search.criteria[key] = ''
}
export function resetCriteria (patch = {}) { search.criteria = { ...emptyCriteria(), ...patch } }

/** U8 alternative flow 2: the user must give at least one condition before searching. */
export const hasConditions = () => conditionList().length > 0
export const NEED_CONDITION_MSG = 'กรุณาระบุเงื่อนไขการค้นหาอย่างน้อย 1 ข้อ เช่น คำสำคัญ ชื่อกฎหมาย ชื่อพืช หรือหัวข้อ'

/** Runs the search. Returns false (and searches nothing) when no condition is given. */
export async function runSearch () {
  if (!hasConditions()) {
    Object.assign(search, { page: 1, loading: false, error: null, resultIds: null, needsCondition: true })
    return false
  }
  Object.assign(search, { page: 1, loading: true, error: null, resultIds: null, needsCondition: false })
  try {
    search.resultIds = await actions.searchLaws(JSON.parse(JSON.stringify(search.criteria)), conditionList().map(c => c[1]))
  } catch (e) {
    search.error = e
  } finally {
    search.loading = false
  }
}
