import { copyFileSync, existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs'
import { dirname, relative, resolve } from 'node:path'

const systemNames = {
  users: 'ระบบจัดการผู้ใช้งาน',
  'users management': 'ระบบจัดการผู้ใช้งาน',
  checklist: 'ระบบเช็กลิสต์และเอกสาร',
  'checklist and document': 'ระบบเช็กลิสต์และเอกสาร'
}

const zeroWidth = /[\p{Mn}\p{Me}\u0E31\u0E34-\u0E3A\u0E47-\u0E4E]/gu
const displayWidth = str => [...String(str).replace(zeroWidth, '')].length
const padEndWidth = (str, width) => `${str}${' '.repeat(Math.max(0, width - displayWidth(str)))}`

export default class SummaryReporter {
  constructor(options = {}) {
    this.red = options.red || false
    this.evidenceDir = options.evidenceDir
  }

  onBegin(_config, suite) {
    this.tests = suite.allTests()
  }

  onEnd() {
    const groups = new Map()
    for (const test of this.tests || []) {
      const file = relative(process.cwd(), test.location.file).replaceAll('\\', '/')
      if (!groups.has(file)) groups.set(file, [])
      groups.get(file).push(test)
    }
    const systems = new Map()
    for (const [file, tests] of [...groups].sort(([a], [b]) => a.localeCompare(b))) {
      tests.sort((a, b) => a.location.line - b.location.line || a.location.column - b.location.column)
      const rows = tests.map((test, index) => {
        const status = test.results.at(-1)?.status
        return [`TC-${String(index + 1).padStart(2, '0')}`, test.title,
          status === 'passed' ? 'PASS' : status === 'skipped' || !status ? 'SKIP' : 'FAIL']
      })
      const width = Math.max(9, ...rows.map(row => displayWidth(row[1])))
      const border = `+-------+${'-'.repeat(width + 2)}+--------+`
      const row = ([id, name, result]) => `| ${padEndWidth(id, 5)} | ${padEndWidth(name, width)} | ${padEndWidth(result, 6)} |`
      const count = status => rows.filter(r => r[2] === status).length
      const section = [`====== ${file} ======`, border, row(['TC', 'Test Case', 'Result']), border,
        ...rows.map(row), border, `PASS ${count('PASS')} / FAIL ${count('FAIL')} / SKIP ${count('SKIP')} / TOTAL ${rows.length}`, border].join('\n')
      const system = file.split('/')[1]
      if (!systems.has(system)) systems.set(system, [])
      systems.get(system).push(section)
    }
    const marker = '====== RED ที่ตั้งใจให้ FAIL ======'
    for (const [system, sections] of systems) {
      const name = systemNames[system] || system
      const path = resolve(`e2e/results/e2e-${name}.txt`)
      mkdirSync(dirname(path), { recursive: true })
      const previous = existsSync(path) ? readFileSync(path, 'utf8') : ''
      const redSection = previous.includes(marker) ? previous.slice(previous.indexOf(marker)) : ''
      const content = sections.join('\n\n')
      const output = this.red
        ? `${previous.split(marker)[0].trimEnd()}\n\n${marker}\n${content}\n`
        : `====== ${name} ======\n\n${content}\n${redSection ? '\n' + redSection : ''}`
      writeFileSync(path, output.trimStart(), 'utf8')
      process.stdout.write(`\n====== ${name} ======\n\n${content}\n`)
    }
    if (this.evidenceDir) {
      const indices = new Map()
      for (const test of this.tests || []) {
        const system = relative(process.cwd(), test.location.file).replaceAll('\\', '/').split('/')[1]
        const index = (indices.get(system) || 0) + 1
        indices.set(system, index)
        const result = test.results.at(-1)
        if (!result || result.status !== 'failed') continue
        const dir = resolve(this.evidenceDir, system)
        mkdirSync(dir, { recursive: true })
        const prefix = `TC-${String(index).padStart(2, '0')}`
        const errors = result.errors.map(error => error.message || error.value || '').join('\n')
        writeFileSync(resolve(dir, `${prefix}-failure.txt`), String(errors).replace(/\x1b\[[0-9;]*m/g, '') + '\n', 'utf8')
        for (const attachment of result.attachments) {
          if (attachment.path && attachment.name === 'screenshot') copyFileSync(attachment.path, resolve(dir, `${prefix}-screenshot.png`))
          if (attachment.path && attachment.name === 'trace') copyFileSync(attachment.path, resolve(dir, `${prefix}-trace.zip`))
        }
      }
    }
  }
}
