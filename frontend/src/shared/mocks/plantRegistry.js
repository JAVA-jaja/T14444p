/* Demo stand-in for ระบบทะเบียนพันธุ์พืช (another subsystem) — ข้อมูลสาธิต, not real registry data.
   Shared by every subsystem that references plants by plantId. Used only when VITE_USE_MOCK=true.
   The subsystems read from it only; they never create or edit plant data. */

/** plantId → plant name */
export const PLANT_REGISTRY = {
  'PLT-000123': 'ข้าว', 'PLT-000311': 'ข้าวโพด', 'PLT-000450': 'มันสำปะหลัง',
  'PLT-000502': 'ทุเรียน', 'PLT-000615': 'ถั่วเหลือง', 'PLT-000720': 'อ้อย',
  'PLT-000810': 'กัญชง'
}

/** Varieties per plant with their registration / protection status (demo). */
export const VARIETY_REGISTRY = {
  'PLT-000123': [
    { varietyId: 'VAR-123-01', name: 'ข้าวพันธุ์ตัวอย่าง ก', registered: true, protected: true },
    { varietyId: 'VAR-123-02', name: 'ข้าวพันธุ์ตัวอย่าง ข', registered: true, protected: false },
    { varietyId: 'VAR-123-03', name: 'ข้าวพันธุ์พื้นเมืองตัวอย่าง', registered: false, protected: false }
  ],
  'PLT-000311': [
    { varietyId: 'VAR-311-01', name: 'ข้าวโพดพันธุ์ตัวอย่าง ก', registered: true, protected: true }
  ],
  'PLT-000502': [
    { varietyId: 'VAR-502-01', name: 'ทุเรียนพันธุ์ตัวอย่าง ก', registered: true, protected: false },
    { varietyId: 'VAR-502-02', name: 'ทุเรียนพันธุ์ตัวอย่าง ข', registered: false, protected: false }
  ]
}

export const plantNameSync = id => PLANT_REGISTRY[id] || '(ไม่พบในทะเบียนพืช)'

const wait = ms => new Promise(r => setTimeout(r, ms))
const findVariety = varietyId => Object.values(VARIETY_REGISTRY).flat().find(v => v.varietyId === varietyId)

/** Read-only lookup by plantId. */
export async function lookupPlant (plantId) {
  await wait(700)
  const id = String(plantId || '').trim().toUpperCase()
  return PLANT_REGISTRY[id] ? { found: true, plantId: id, name: PLANT_REGISTRY[id] } : { found: false, plantId: id }
}

/** All plants in the registry. */
export async function listPlants () {
  await wait(250)
  return Object.entries(PLANT_REGISTRY).map(([plantId, name]) => ({ plantId, name }))
}

/** Varieties of one plant (name only). */
export async function listVarieties (plantId) {
  await wait(200)
  return (VARIETY_REGISTRY[plantId] || []).map(({ varietyId, name }) => ({ varietyId, name }))
}

/** Registration / protection status of one variety. */
export async function varietyStatus (varietyId) {
  await wait(200)
  const v = findVariety(varietyId)
  return v ? { found: true, varietyId, name: v.name, registered: v.registered, protected: v.protected } : { found: false, varietyId }
}
