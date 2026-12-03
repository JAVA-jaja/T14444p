/* Demo stand-in for the platform's central country list (ข้อมูลกลางของแพลตฟอร์ม) — ข้อมูลสาธิต.
   No subsystem manages countries; replace with the platform API when it exists. */
export const COUNTRIES = [
  { code: 'CN', name: 'จีน' }, { code: 'JP', name: 'ญี่ปุ่น' }, { code: 'VN', name: 'เวียดนาม' },
  { code: 'LA', name: 'ลาว' }, { code: 'MY', name: 'มาเลเซีย' }, { code: 'US', name: 'สหรัฐอเมริกา' }
]
export const countryNameSync = code => COUNTRIES.find(c => c.code === code)?.name || code

export async function listCountries () {
  await new Promise(r => setTimeout(r, 150))
  return COUNTRIES.map(c => ({ ...c }))
}
