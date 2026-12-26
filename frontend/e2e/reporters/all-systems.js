import { mkdirSync, readFileSync, writeFileSync } from 'node:fs'
import { basename, dirname, relative, resolve } from 'node:path'

/* Terminal แสดงตารางสรุปทุกระบบ และเหตุผลสั้น ๆ ของข้อที่ไม่ผ่าน
   ตาราง TC / Test Case / Result ครบทุกข้อเก็บใน e2e/results/all-systems.txt ดูด้วย npm run test:e2e:detail */
const DETAIL = 'e2e/results/all-systems.txt'
const SYSTEMS = [
  ['ระบบ 1 จัดการผู้ใช้งานและสิทธิ์การเข้าถึง', 'users management/users-management.spec.js'],
  ['ระบบ 2 เช็กลิสต์และเอกสาร', 'checklist and document/checklist.spec.js'],
  ['ระบบ 3 ยื่นคำขอรับรองและขึ้นทะเบียน', 'application/application.spec.js'],
  ['ระบบ 4 ตรวจสอบและอนุมัติคำขอ', 'inspection/inspection.spec.js'],
  ['ระบบ 5 ทะเบียนพันธุ์พืช', 'tests/plant-variety.spec.ts'],
  ['ระบบ 6 ใบรับรองและต่ออายุ', 'tests/certificate.spec.ts'],
  ['ระบบ 7 แจ้งเตือนและติดตามสถานะพันธุ์พืช', 'tests/system9-notification.spec.ts'],
  ['ระบบ 8 รายงานและสถิติ', 'tests/system10-report.spec.ts'],
  ['ระบบ 9 ตรวจสอบข้อกำหนดตามพืชและกิจกรรม', 'plant-law/plant-activity.spec.ts'],
  ['ระบบ 10 คลังกฎหมายและมาตรฐาน', 'plant-law/law-repository.spec.ts']
]

const width = text => [...text.replace(/\p{Mn}/gu, '')].length // สระบนล่างและวรรณยุกต์ไม่กินช่อง
const pad = (text, size) => text + ' '.repeat(Math.max(0, size - width(text)))
const result = test => ({ skipped: 'SKIP', unexpected: 'FAIL' })[test.outcome()] || 'PASS'
const summary = tests => {
  const count = value => tests.filter(test => result(test) === value).length
  return `PASS ${count('PASS')} / FAIL ${count('FAIL')} / SKIP ${count('SKIP')} / TOTAL ${tests.length}`
}

/** เหตุผลสั้น ๆ ของข้อที่ไม่ผ่าน: บรรทัดแรกของ error ค่าที่คาดและค่าที่ได้ และบรรทัดในไฟล์ test */
function reason(test) {
  const errors = test.results.at(-1)?.errors || []
  const error = errors.find(item => !/^Test timeout/.test((item.message || '').replace(/\x1b\[[0-9;]*m/g, ''))) || errors[0]
  if (!error) return ['ไม่ได้รันจนจบ']
  const lines = (error.message || error.value || '').replace(/\x1b\[[0-9;]*m/g, '').split('\n').map(text => text.trim())
  const pick = pattern => lines.find(text => pattern.test(text))
  const expected = pick(/^Expected/)
  const received = pick(/^Received/)
  const waiting = pick(/^- waiting for/)
  return [
    lines[0].replace(/^Error: /, ''),
    expected && received ? `${expected.replace(/\s+/g, ' ')} | ${received.replace(/\s+/g, ' ')}` : waiting?.replace(/^- waiting for/, 'ค้างที่ขั้นรอ:'),
    error.location && `${basename(error.location.file)}:${error.location.line}`
  ].filter(Boolean)
}

/** เลข TC นับจาก test ทั้งไฟล์ (ไม่นับข้อ RED) จึงคงที่แม้รันแค่บางข้อ */
function numbers(path) {
  const lines = new Map()
  readFileSync(path, 'utf8').split('\n').forEach((source, index) => {
    if (/^\s*test\(/.test(source) && !/^\s*test\(\s*['"`]RED /.test(source)) lines.set(index + 1, lines.size + 1)
  })
  return lines
}

export default class AllSystemsReporter {
  onBegin(config, suite) {
    this.root = config.projects[0].testDir
    this.suite = suite
  }

  printsToStdio() {
    return true
  }

  onTestEnd() {
    this.done = (this.done || 0) + 1
    if (process.stdout.isTTY) process.stdout.write(`\rรันแล้ว ${this.done}/${this.suite.allTests().length} ข้อ`)
  }

  onError(error) {
    process.stdout.write(`\n${error.message || error.value}\n`)
  }

  onEnd() {
    const files = new Map()
    for (const test of this.suite.allTests()) {
      const file = relative(this.root, test.location.file).replaceAll('\\', '/')
      files.set(file, [...(files.get(file) || []), test])
    }
    const known = SYSTEMS.filter(([, file]) => files.has(file))
    const others = [...files.keys()].filter(file => !SYSTEMS.some(([, name]) => name === file)).map(file => [file, file])
    const out = []
    const totals = []
    const failed = []
    for (const [name, file] of [...known, ...others]) {
      const tests = files.get(file).sort((a, b) => a.location.line - b.location.line)
      const order = numbers(tests[0].location.file)
      const rows = tests.map(test => {
        const own = test.title.match(/^(TC-\d+)\s+(.*)$/)
        const row = own ? [own[1], own[2], result(test)]
          : [`TC-${String(order.get(test.location.line) || 0).padStart(2, '0')}`, test.title, result(test)]
        if (row[2] === 'FAIL') failed.push([name, row[0], row[1], reason(test)])
        return row
      })
      const size = Math.max(9, ...rows.map(row => width(row[1])))
      const border = `+-------+${'-'.repeat(size + 2)}+--------+`
      const line = ([tc, title, value]) => `| ${pad(tc, 5)} | ${pad(title, size)} | ${pad(value, 6)} |`
      out.push('', `====== ${name} ======`, `e2e/${file}`, border, line(['TC', 'Test Case', 'Result']), border, ...rows.map(line), border, summary(tests), border)
      totals.push([name, tests])
    }
    if (!totals.length) return
    const all = this.suite.allTests()
    const count = (tests, value) => String(tests.filter(test => result(test) === value).length)
    const size = Math.max(...totals.map(([name]) => width(name)))
    const border = `+-${'-'.repeat(size)}-+------+------+------+-------+`
    const line = (name, ...cells) => `| ${pad(name, size)} | ${cells.map((cell, i) => cell.padStart(i === 3 ? 5 : 4)).join(' | ')} |`
    const row = ([name, tests]) => line(name, count(tests, 'PASS'), count(tests, 'FAIL'), count(tests, 'SKIP'), String(tests.length))
    const brief = ['', '====== สรุปผล E2E ทุกระบบ ======', border, line('ระบบย่อย', 'PASS', 'FAIL', 'SKIP', 'TOTAL'), border,
      ...totals.map(row), border, row(['รวม', all]), border]
    const reasons = [] // เก็บในไฟล์รายละเอียด ไม่แสดงบน Terminal
    if (failed.length) {
      reasons.push('', `====== ข้อที่ไม่ผ่าน ${failed.length} ข้อ ======`)
      let last
      for (const [name, tc, title, why] of failed) {
        if (name !== last) reasons.push(name)
        last = name
        reasons.push(`  ${tc} ${title}`, ...why.map(text => `        ${text.length > 150 ? text.slice(0, 149) + '…' : text}`))
      }
    }
    const path = resolve(DETAIL)
    mkdirSync(dirname(path), { recursive: true })
    writeFileSync(path, [...brief, ...reasons, ...out, ''].join('\n').trimStart(), 'utf8')
    process.stdout.write([process.stdout.isTTY ? '\r' + ' '.repeat(30) : '', ...brief, ''].join('\n'))
  }
}
