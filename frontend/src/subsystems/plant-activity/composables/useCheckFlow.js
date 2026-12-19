import { reactive } from 'vue'
import { plantCheckApi } from '@/subsystems/plant-activity/services/plantCheckApi'

/* State of the 3-step check (U1 → U2 → U3/U4), kept while the farmer moves between steps.
   Step 2 is shown only when the activity is export or the variety matters: either the requirements differ by variety
   (needsVariety, the variety is then asked for with a warning when left out) or a requirement depends on the variety's
   registration / protection status (varietyStatusMatters, the variety is optional). */
const blank = () => ({
  step: 'select', plantId: '', activity: '', countryCode: '', varietyId: '',
  needsVariety: false, varietyStatusMatters: false, result: null, savedId: null, busy: false, error: null
})
export const flow = reactive(blank())

export const asksVariety = () => flow.needsVariety || flow.varietyStatusMatters
export const needsDetails = () => flow.activity === 'export' || asksVariety()
export const resetFlow = () => Object.assign(flow, blank())

/** Step 1 → step 2 (or straight to the result when no extra information is needed). */
export async function confirmSelection () {
  flow.busy = true; flow.error = null
  try {
    const dep = await plantCheckApi.needsVariety(flow.plantId, flow.activity)
    flow.needsVariety = !!dep.needsVariety; flow.varietyStatusMatters = !!dep.varietyStatusMatters
    if (flow.activity !== 'export') flow.countryCode = ''
    if (!asksVariety()) flow.varietyId = ''
    if (needsDetails()) { flow.step = 'details'; return }
  } catch (e) { flow.error = e; return } finally { flow.busy = false }
  await runCheck()
}

/** U3 → U4 */
export async function runCheck () {
  flow.busy = true; flow.error = null; flow.result = null; flow.savedId = null; flow.step = 'result'
  try {
    flow.result = await plantCheckApi.evaluate({
      plantId: flow.plantId, activity: flow.activity,
      varietyId: asksVariety() ? flow.varietyId || undefined : undefined,
      countryCode: flow.activity === 'export' ? flow.countryCode : undefined
    })
  } catch (e) { flow.error = e } finally { flow.busy = false }
}

/** U5: save a snapshot of the current result. */
export async function saveResult () {
  const r = await plantCheckApi.saveCheck(flow.result)
  flow.savedId = r.id
  return r.id
}
