/* Demonstration requirements (ข้อมูลสาธิต) — NOT real legal requirements. Every title ends with "(ตัวอย่าง)".
   Used only when VITE_USE_MOCK=true. Each version holds everything used for checking (agreed in Phase 3):
   title, jurisdiction, permit outcome, conditions, applicability (plant / variety / activity / country),
   documents, references and the effective date. Only published versions whose effective date has
   arrived are used. Plants and varieties are referenced by id from the shared demo plant registry. */

const P = { RICE: 'PLT-000123', CORN: 'PLT-000311', CASSAVA: 'PLT-000450', DURIAN: 'PLT-000502', SOY: 'PLT-000615' }
const app = (plantIds, activities, { varietyIds = null, countries = null } = {}) => plantIds.map(plantId => ({ plantId, varietyIds, activities, countries }))
const DEMO_ADMIN = 'ผู้ดูแลระบบ (ข้อมูลสาธิต)'
const v = (no, status, effectiveFrom, fields) => ({
  no, status, effectiveFrom,
  createdAt: `${effectiveFrom}T08:00:00+07:00`, createdBy: DEMO_ADMIN, note: no === 1 ? 'ฉบับแรก' : '',
  publishedAt: status === 'published' ? `${effectiveFrom}T09:00:00+07:00` : null, publishedBy: status === 'published' ? DEMO_ADMIN : null,
  ...fields
})

/** Legal references. kind "law" points to a law in ระบบคลังกฎหมายและมาตรฐาน (lawId). */
export const REFERENCES = [ // edited by Admin in U11 (copied into saved results, so history never changes)
  { id: 'REF-1', kind: 'law', lawId: 'L1', title: 'พระราชบัญญัติคุ้มครองพันธุ์พืช (ตัวอย่าง)' },
  { id: 'REF-2', kind: 'law', lawId: 'L7', title: 'พระราชบัญญัติพันธุ์พืช (ตัวอย่าง)' },
  { id: 'REF-3', kind: 'law', lawId: 'L5', title: 'มาตรฐาน GAP สำหรับทุเรียน (ตัวอย่าง)' },
  { id: 'REF-4', kind: 'external', title: 'ข้อกำหนดการนำเข้าของประเทศปลายทาง (ลิงก์ตัวอย่าง)', url: 'https://example.org/demo-source/destination-rules' },
  { id: 'REF-5', kind: 'external', title: 'คู่มือการขอใบรับรองสุขอนามัยพืช (ลิงก์ตัวอย่าง)', url: 'https://example.org/demo-source/phyto' }
]

export function createSeed () {
  const requirements = [
    { id: 'R1', code: 'PR-001', versions: [v(1, 'published', '2025-01-01', {
      title: 'การเก็บเมล็ดพันธุ์ข้าวไว้ปลูกเอง (ตัวอย่าง)', jurisdiction: 'TH', permit: 'not_required', checksVarietyStatus: false,
      conditions: 'เก็บเมล็ดพันธุ์ไว้ปลูกในพื้นที่ของตนเองได้ และไม่นำไปจำหน่ายต่อ (ข้อความสาธิต)',
      applicability: app([P.RICE], ['keep_seed']), documents: [], referenceIds: ['REF-1'] })] },
    { id: 'R2', code: 'PR-002', versions: [
      v(1, 'published', '2025-01-01', {
        title: 'การจำหน่ายเมล็ดพันธุ์ข้าว (ตัวอย่าง)', jurisdiction: 'TH', permit: 'conditional', checksVarietyStatus: true,
        conditions: 'ต้องมีฉลากระบุชื่อพันธุ์ (ข้อความสาธิต ฉบับเดิม)',
        applicability: app([P.RICE], ['sell']), documents: [{ name: 'ฉลากเมล็ดพันธุ์', note: '' }], referenceIds: ['REF-2'] }),
      v(2, 'published', '2026-06-01', {
        title: 'การจำหน่ายเมล็ดพันธุ์ข้าว (ตัวอย่าง)', jurisdiction: 'TH', permit: 'conditional', checksVarietyStatus: true,
        note: 'เพิ่มเงื่อนไขแหล่งที่มาของเมล็ดพันธุ์ (ข้อความสาธิต)',
        conditions: 'ต้องมีฉลากระบุชื่อพันธุ์และแหล่งที่มาของเมล็ดพันธุ์ และพันธุ์ที่ได้รับความคุ้มครองต้องได้รับอนุญาตจากผู้ทรงสิทธิ (ข้อความสาธิต)',
        applicability: app([P.RICE], ['sell']), documents: [{ name: 'ฉลากเมล็ดพันธุ์ที่ระบุชื่อพันธุ์และแหล่งที่มา', note: '' }], referenceIds: ['REF-2', 'REF-1'] }),
      v(3, 'draft', '2027-01-01', {
        title: 'การจำหน่ายเมล็ดพันธุ์ข้าว (ตัวอย่าง ร่าง)', jurisdiction: 'TH', permit: 'required', checksVarietyStatus: true,
        note: 'ร่าง: เปลี่ยนเป็นต้องขออนุญาต (ข้อความสาธิต)',
        conditions: 'ร่างที่ยังไม่เผยแพร่ — ไม่ถูกใช้ตรวจสอบ (ข้อความสาธิต)',
        applicability: app([P.RICE], ['sell']), documents: [], referenceIds: ['REF-2'] })] },
    { id: 'R3', code: 'PR-003', versions: [v(1, 'published', '2025-03-01', {
      title: 'การจำหน่ายหรือแลกเปลี่ยนข้าวพันธุ์ที่ได้รับความคุ้มครอง (ตัวอย่าง)', jurisdiction: 'TH', permit: 'required', checksVarietyStatus: true,
      conditions: 'ต้องได้รับอนุญาตจากผู้ทรงสิทธิในพันธุ์พืชก่อนจำหน่ายหรือแลกเปลี่ยน (ข้อความสาธิต)',
      applicability: app([P.RICE], ['sell', 'exchange'], { varietyIds: ['VAR-123-01'] }),
      documents: [{ name: 'หนังสืออนุญาตจากผู้ทรงสิทธิในพันธุ์พืช', note: 'ฉบับจริงหรือสำเนาที่รับรองแล้ว' }], referenceIds: ['REF-1'] })] },
    { id: 'R4', code: 'PR-004', versions: [v(1, 'published', '2025-01-01', {
      title: 'การแลกเปลี่ยนเมล็ดพันธุ์ระหว่างเกษตรกร (ตัวอย่าง)', jurisdiction: 'TH', permit: 'conditional', checksVarietyStatus: false,
      conditions: 'แลกเปลี่ยนได้ในปริมาณที่ใช้เพาะปลูกเอง ไม่ใช่เพื่อการค้า (ข้อความสาธิต)',
      applicability: app([P.RICE, P.CORN, P.SOY], ['exchange']), documents: [], referenceIds: ['REF-1'] })] },
    { id: 'R5', code: 'PR-005', versions: [v(1, 'published', '2025-01-01', {
      title: 'การส่งออกเมล็ดพันธุ์ตามกฎหมายไทย (ตัวอย่าง)', jurisdiction: 'TH', permit: 'required', checksVarietyStatus: false,
      conditions: 'ต้องมีใบรับรองสุขอนามัยพืชก่อนส่งออก (ข้อความสาธิต)',
      applicability: app([P.RICE, P.CORN, P.SOY], ['export']),
      documents: [{ name: 'ใบรับรองสุขอนามัยพืช', note: '' }, { name: 'บัญชีรายการสินค้า', note: '' }], referenceIds: ['REF-2', 'REF-5'] })] },
    { id: 'R6', code: 'PR-006', versions: [v(1, 'published', '2025-06-01', {
      title: 'ข้อกำหนดนำเข้าเมล็ดพันธุ์ข้าวของประเทศญี่ปุ่น (ตัวอย่าง)', jurisdiction: 'DEST', permit: 'required', checksVarietyStatus: false,
      conditions: 'ประเทศปลายทางกำหนดให้ผู้นำเข้าขอใบอนุญาตนำเข้าก่อนส่งสินค้า (ข้อความสาธิต)',
      applicability: app([P.RICE], ['export'], { countries: ['JP'] }),
      documents: [{ name: 'สำเนาใบอนุญาตนำเข้าของประเทศปลายทาง', note: 'ผู้นำเข้าเป็นผู้ขอ' }], referenceIds: ['REF-4'] })] },
    { id: 'R7', code: 'PR-007', versions: [v(1, 'published', '2025-01-01', {
      title: 'การส่งออกผลทุเรียนตามกฎหมายไทย (ตัวอย่าง)', jurisdiction: 'TH', permit: 'conditional', checksVarietyStatus: false,
      conditions: 'ผลผลิตต้องมาจากแปลงที่ได้รับการรับรอง GAP (ข้อความสาธิต)',
      applicability: app([P.DURIAN], ['export']), documents: [{ name: 'ใบรับรอง GAP ของแปลงปลูก', note: '' }], referenceIds: ['REF-3'] })] },
    { id: 'R8', code: 'PR-008', versions: [v(1, 'published', '2025-01-01', {
      title: 'ข้อกำหนดนำเข้าทุเรียนของประเทศจีน (ตัวอย่าง)', jurisdiction: 'DEST', permit: 'required', checksVarietyStatus: false,
      conditions: 'ต้องผ่านการตรวจศัตรูพืชตามข้อกำหนดของประเทศปลายทาง (ข้อความสาธิต)',
      applicability: app([P.DURIAN], ['export'], { countries: ['CN'] }),
      documents: [{ name: 'ใบรับรองสุขอนามัยพืชตามแบบของประเทศปลายทาง', note: '' }], referenceIds: ['REF-4'] })] },
    { id: 'R9', code: 'PR-009', versions: [v(1, 'published', '2027-01-01', {
      title: 'การจำหน่ายเมล็ดพันธุ์ข้าวโพด (ตัวอย่าง ยังไม่ถึงวันมีผล)', jurisdiction: 'TH', permit: 'required', checksVarietyStatus: false,
      conditions: 'เผยแพร่แล้วแต่ยังไม่ถึงวันที่มีผลบังคับใช้ — ยังไม่ถูกใช้ตรวจสอบ (ข้อความสาธิต)',
      applicability: app([P.CORN], ['sell']), documents: [], referenceIds: ['REF-2'] })] },
    { id: 'R10', code: 'PR-010', versions: [v(1, 'draft', '2026-12-01', {
      title: 'การจำหน่ายเมล็ดพันธุ์ถั่วเหลือง (ตัวอย่าง ร่าง)', jurisdiction: 'TH', permit: 'conditional', checksVarietyStatus: false,
      conditions: 'ร่างที่ยังไม่เผยแพร่ — ไม่ถูกใช้ตรวจสอบ (ข้อความสาธิต)',
      applicability: app([P.SOY], ['sell']), documents: [], referenceIds: [] })] }
  ]

  /* Saved checks: two by the demo farmer, one by another farmer (must never be shown to the demo farmer). */
  const savedChecks = [
    { id: 'H1', ownerId: 'ประยูร ทำนาดี', savedAt: '2026-11-12T10:20:00+07:00', input: { plantId: P.RICE, activity: 'sell', varietyId: 'VAR-123-01' } },
    { id: 'H2', ownerId: 'ประยูร ทำนาดี', savedAt: '2026-11-15T14:05:00+07:00', input: { plantId: P.DURIAN, activity: 'export', countryCode: 'CN' } },
    { id: 'H3', ownerId: 'สมศรี ตัวอย่าง (ผู้ใช้อื่น)', savedAt: '2026-11-16T09:00:00+07:00', input: { plantId: P.RICE, activity: 'keep_seed' } }
  ]
  return { requirements, references: REFERENCES, savedChecks }
}
