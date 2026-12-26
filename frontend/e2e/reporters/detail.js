import { existsSync, readFileSync } from 'node:fs'

/* แสดงตาราง TC ครบทุกข้อของรอบล่าสุด: npm run test:e2e:detail หรือเฉพาะบางระบบ เช่น -- 8 */
const path = new URL('../results/all-systems.txt', import.meta.url)
if (!existsSync(path)) {
  console.log('ยังไม่มีผล ให้รัน npm run test:e2e:all ก่อน')
  process.exit(1)
}
const text = readFileSync(path, 'utf8')
const wanted = process.argv.slice(2)
const sections = text.split(/\n(?======= )/)
const shown = wanted.length ? sections.filter(part => wanted.some(no => part.startsWith(`====== ระบบ ${no} `))) : sections
console.log(shown.length ? shown.join('\n') : `ไม่พบระบบ ${wanted.join(', ')} ในผลรอบล่าสุด`)
