/**
 * Pure-JS zero-dependency file exporters for U10 Analytics:
 * - Real multi-sheet Office Open XML (.xlsx) generator (valid ZIP STORE archive)
 * - Printable A4 HTML report generator (for PDF print/save)
 * - RFC 5545 (.ics) calendar generator for farmers
 */

const textEncoder = new TextEncoder()

function crc32 (bytes) {
  let crc = 0xffffffff
  for (let i = 0; i < bytes.length; i++) {
    crc ^= bytes[i]
    for (let j = 0; j < 8; j++) {
      crc = (crc >>> 1) ^ (crc & 1 ? 0xedb88320 : 0)
    }
  }
  return (crc ^ 0xffffffff) >>> 0
}

function u16 (n) {
  return [n & 0xff, (n >>> 8) & 0xff]
}

function u32 (n) {
  return [n & 0xff, (n >>> 8) & 0xff, (n >>> 16) & 0xff, (n >>> 24) & 0xff]
}

/**
 * Builds an uncompressed ZIP archive from [{ name, data: Uint8Array }]
 */
function buildZip (entries) {
  const localParts = []
  const centralParts = []
  let offset = 0

  for (const entry of entries) {
    const nameBytes = textEncoder.encode(entry.name)
    const data = entry.data
    const crc = crc32(data)

    const localHeader = new Uint8Array([
      0x50, 0x4b, 0x03, 0x04, // Local file header signature
      20, 0,                  // Version needed
      0x00, 0x08,             // UTF-8 filename flag (bit 11 = 0x0800)
      0, 0,                   // Compression method: 0 (STORE)
      0, 0, 0, 0,             // Mod time & date
      ...u32(crc),
      ...u32(data.length),
      ...u32(data.length),
      ...u16(nameBytes.length),
      0, 0                    // Extra field length
    ])

    localParts.push(localHeader, nameBytes, data)

    const centralHeader = new Uint8Array([
      0x50, 0x4b, 0x01, 0x02, // Central directory signature
      20, 0, 20, 0,           // Versions
      0x00, 0x08,             // UTF-8 flag
      0, 0,                   // STORE
      0, 0, 0, 0,             // Mod time & date
      ...u32(crc),
      ...u32(data.length),
      ...u32(data.length),
      ...u16(nameBytes.length),
      0, 0, 0, 0, 0, 0,       // Extra, comment, disk
      0, 0, 0, 0, 0, 0,       // Attributes
      ...u32(offset)
    ])

    centralParts.push(centralHeader, nameBytes)
    offset += localHeader.length + nameBytes.length + data.length
  }

  const centralSize = centralParts.reduce((s, p) => s + p.length, 0)
  const endRecord = new Uint8Array([
    0x50, 0x4b, 0x05, 0x06, // End of central directory
    0, 0, 0, 0,
    ...u16(entries.length),
    ...u16(entries.length),
    ...u32(centralSize),
    ...u32(offset),
    0, 0
  ])

  const totalLen = offset + centralSize + endRecord.length
  const out = new Uint8Array(totalLen)
  let pos = 0
  for (const part of [...localParts, ...centralParts, endRecord]) {
    out.set(part, pos)
    pos += part.length
  }
  return out
}

function escapeXml (str) {
  return String(str ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&apos;')
}

function colLetters (idx) {
  let s = ''
  let n = idx + 1
  while (n > 0) {
    const r = (n - 1) % 26
    s = String.fromCharCode(65 + r) + s
    n = Math.floor((n - 1) / 26)
  }
  return s
}

function sanitizeSheetName (name, fallback) {
  const cleaned = String(name || fallback)
    .replace(/[\[\]:*?\/\\]/g, ' ')
    .trim()
    .slice(0, 31)
  return cleaned || fallback
}

function buildWorksheetXml (rows) {
  const xmlRows = rows.map((row, rIdx) => {
    const rNum = rIdx + 1
    const cells = row.map((val, cIdx) => {
      const ref = `${colLetters(cIdx)}${rNum}`
      if (typeof val === 'number' && Number.isFinite(val)) {
        return `<c r="${ref}"><v>${val}</v></c>`
      }
      const styleAttr = rIdx === 0 ? ' s="1"' : ''
      return `<c r="${ref}" t="inlineStr"${styleAttr}><is><t>${escapeXml(val)}</t></is></c>`
    }).join('')
    return `<row r="${rNum}">${cells}</row>`
  }).join('')

  return `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
    `<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">` +
    `<sheetData>${xmlRows}</sheetData>` +
    `</worksheet>`
}

/**
 * Generates a real multi-sheet .xlsx file bytes (Uint8Array) & Blob.
 * @param {Array<{ name: string, rows: Array<Array<string|number>> }>} sheets
 * @returns {{ bytes: Uint8Array, blob: Blob }}
 */
export function buildXlsxWorkbook (sheets) {
  const safeSheets = (sheets && sheets.length > 0 ? sheets : [{ name: 'Summary', rows: [['ไม่มีข้อมูล']] }])
    .map((s, idx) => ({
      name: sanitizeSheetName(s.name, `Sheet${idx + 1}`),
      rows: s.rows || []
    }))

  const contentTypes = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
    `<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">` +
    `<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>` +
    `<Default Extension="xml" ContentType="application/xml"/>` +
    `<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>` +
    `<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>` +
    safeSheets.map((_, i) =>
      `<Override PartName="/xl/worksheets/sheet${i + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>`
    ).join('') +
    `</Types>`

  const rootRels = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
    `<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">` +
    `<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>` +
    `</Relationships>`

  const workbookXml = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
    `<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">` +
    `<sheets>` +
    safeSheets.map((s, i) =>
      `<sheet name="${escapeXml(s.name)}" sheetId="${i + 1}" r:id="rId${i + 1}"/>`
    ).join('') +
    `</sheets></workbook>`

  const workbookRels = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
    `<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">` +
    safeSheets.map((_, i) =>
      `<Relationship Id="rId${i + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${i + 1}.xml"/>`
    ).join('') +
    `<Relationship Id="rId${safeSheets.length + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>` +
    `</Relationships>`

  const stylesXml = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
    `<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">` +
    `<fonts count="2"><font><sz val="11"/><name val="Sarabun"/></font><font><b/><sz val="11"/><name val="Sarabun"/></font></fonts>` +
    `<fills count="2"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill></fills>` +
    `<borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>` +
    `<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>` +
    `<cellXfs count="2"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/><xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0"/></cellXfs>` +
    `</styleSheet>`

  const entries = [
    { name: '[Content_Types].xml', data: textEncoder.encode(contentTypes) },
    { name: '_rels/.rels', data: textEncoder.encode(rootRels) },
    { name: 'xl/workbook.xml', data: textEncoder.encode(workbookXml) },
    { name: 'xl/_rels/workbook.xml.rels', data: textEncoder.encode(workbookRels) },
    { name: 'xl/styles.xml', data: textEncoder.encode(stylesXml) },
    ...safeSheets.map((s, i) => ({
      name: `xl/worksheets/sheet${i + 1}.xml`,
      data: textEncoder.encode(buildWorksheetXml(s.rows))
    }))
  ]

  const bytes = buildZip(entries)
  const blob = typeof Blob !== 'undefined'
    ? new Blob([bytes], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
    : null
  return { bytes, blob }
}

/**
 * Converts report preview payload into Excel sheets (1 section = 1 sheet)
 */
export function buildReportExcelSheets (previewData, sectionKeys = []) {
  const sheets = []
  const keys = sectionKeys.length > 0 ? sectionKeys : ['dashboard', 'sla', 'search', 'issues']

  if (keys.includes('dashboard') && previewData?.dashboard) {
    const d = previewData.dashboard
    const rows = [
      ['สรุปภาระงานคำขอ', 'ค่า'],
      ['คำขอเข้า', d.summary.incoming],
      ['ค้างตรวจ', d.summary.pending],
      ['อนุมัติแล้ว', d.summary.approved],
      ['ตัดสินแล้วทั้งหมด', d.summary.decided],
      [],
      ['ช่วงเวลา', 'คำขอเข้า', 'อนุมัติ'],
      ...(d.trend || []).map(t => [t.label, t.incoming, t.approved]),
      [],
      ['ช่วงอายุคำขอค้าง', 'จำนวนคำขอ'],
      ...(d.pendingByAge || []).map(a => [a.label, a.count]),
      [],
      ['เจ้าหน้าที่', 'ค้างตรวจ', 'เสร็จแล้ว', 'เฉลี่ย (วัน)'],
      ...(d.officerWorkload || []).map(o => [o.name, o.assigned, o.completed, o.avgDays])
    ]
    sheets.push({ name: 'แดชบอร์ดภาระงาน', rows })
  }

  if (keys.includes('sla') && previewData?.sla) {
    const rows = [
      ['ขั้นตอน', 'เป้าหมายตั้งต้น (วัน)', 'เป้าหมายปัจจุบัน (วัน)', 'เวลามัธยฐาน (วัน)', 'เกินเป้าหมาย (%)', 'สถานะ'],
      ...(previewData.sla.steps || []).map(s => [
        s.step,
        s.initialTargetDays ?? s.targetDays,
        s.targetDays,
        s.medianDays,
        s.overTargetPct,
        s.medianDays > s.targetDays ? 'เกินเป้าหมาย' : 'ตามเกณฑ์'
      ])
    ]
    sheets.push({ name: 'วิเคราะห์ SLA', rows })
  }

  if (keys.includes('search') && previewData?.search) {
    const s = previewData.search
    const rows = [
      ['แนวโน้มการค้นหา', 'จำนวนครั้ง'],
      ...(s.trend || []).map(t => [t.label, t.searches]),
      [],
      ['พันธุ์พืชยอดนิยม', 'จำนวนครั้ง'],
      ...(s.topPlants || []).map(p => [p.name, p.count]),
      [],
      ['กฎหมายยอดนิยม', 'จำนวนครั้ง'],
      ...(s.topLaws || []).map(l => [l.name, l.count]),
      [],
      ['คำค้นที่ไม่พบผลลัพธ์', 'จำนวนครั้ง', 'ล่าสุด'],
      ...(s.zeroResultQueries || []).map(z => [z.query, z.count, z.lastSearched])
    ]
    sheets.push({ name: 'วิเคราะห์การค้นหา', rows })
  }

  if (keys.includes('issues') && previewData?.issues) {
    const iss = previewData.issues
    const rows = iss.hasEnoughSamples
      ? [
          ['ข้อที่ตรวจไม่ผ่านบ่อย', 'พืช', 'จำนวนครั้ง'],
          ...(iss.failedChecklistItems || []).map(i => [i.item, i.plant, i.count]),
          [],
          ['เหตุผลปฏิเสธที่พบบ่อย', 'จำนวนครั้ง'],
          ...(iss.rejectionReasons || []).map(r => [r.reason, r.count])
        ]
      : [['หมายเหตุ'], [`ตัวอย่างไม่เพียงพอ (ต้องมีอย่างน้อย ${iss.minSampleSize || 10} รายการ)`]]
    sheets.push({ name: 'ปัญหาที่พบบ่อย', rows })
  }

  return sheets
}

/**
 * Generates printable A4 HTML document with full report tables (for PDF export/print)
 */
export function buildPrintableReportHtml ({ title, reportNo, createdAt, creator, conditions, template, bodyHtml }) {
  const esc = escapeXml
  return `<!doctype html>
<html lang="th">
<head>
  <meta charset="utf-8">
  <title>${esc(title)} (${esc(reportNo)})</title>
  <style>
    @page { size: A4; margin: 16mm; }
    body { font-family: 'Sarabun', sans-serif; color: #0D3243; margin: 0; padding: 20px; line-height: 1.5; }
    .doc-header { display: flex; justify-content: space-between; border-bottom: 2px solid #0D3243; padding-bottom: 10px; margin-bottom: 12px; }
    .cond { background: #F7F8F3; padding: 8px 12px; border-radius: 6px; font-size: 13px; margin-bottom: 16px; }
    h3 { margin: 16px 0 8px; font-size: 16px; color: #0D3243; }
    table { width: 100%; border-collapse: collapse; margin-bottom: 12px; font-size: 13px; }
    th, td { border: 1px solid #cbd5e1; padding: 6px 8px; text-align: left; }
    th { background: #f1f5f9; font-weight: 600; }
    .doc-footer { border-top: 1px solid #cbd5e1; margin-top: 24px; padding-top: 8px; text-align: center; font-size: 12px; color: #475569; }
    .plant-box { border: 1px solid #cbd5e1; border-radius: 6px; padding: 10px; margin-bottom: 10px; }
  </style>
</head>
<body>
  <div class="doc-header">
    <div>
      <strong style="font-size: 17px;">${esc(template?.agencyName || 'กรมวิชาการเกษตร')}</strong><br>
      <span>${esc(title)}</span>
    </div>
    <div style="text-align: right; font-size: 12px;">
      <div>เลขที่: ${esc(reportNo)}</div>
      <div>วันที่: ${esc(createdAt)}</div>
      <div>ผู้สร้าง: ${esc(creator)}</div>
    </div>
  </div>
  <div class="cond"><strong>เงื่อนไข:</strong> ${esc(conditions)}</div>
  ${bodyHtml}
  <div class="doc-footer">${esc(template?.footerText || 'ระบบสารสนเทศสิทธิพันธุ์พืช (ข้อมูลสาธิต)')}</div>
</body>
</html>`
}

/**
 * Generates an RFC 5545 .ics calendar file string for farmer appointments
 */
export function buildFarmerIcsContent (events = []) {
  const lines = [
    'BEGIN:VCALENDAR',
    'VERSION:2.0',
    'PRODID:-//IPM Plant Rights Portal//U10 Analytics//TH',
    'CALSCALE:GREGORIAN'
  ]
  for (const ev of events) {
    lines.push(
      'BEGIN:VEVENT',
      `UID:${ev.uid || `evt-${Date.now()}@ipm.local`}`,
      `DTSTAMP:20261212T020000Z`,
      `DTSTART:${ev.dtStart || '20261220T090000'}`,
      `DTEND:${ev.dtEnd || '20261220T100000'}`,
      `SUMMARY:${ev.summary || 'นัดหมายตรวจแปลงรับรองพันธุ์พืช'}`,
      `DESCRIPTION:${ev.description || 'โปรดเตรียมเอกสารประกอบการตรวจแปลงให้พร้อม'}`,
      `LOCATION:${ev.location || 'แปลงปลูกของเกษตรกร'}`,
      'END:VEVENT'
    )
  }
  lines.push('END:VCALENDAR')
  return lines.join('\r\n')
}

export function triggerDownloadBlob (blob, filename) {
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  document.body.appendChild(a)
  a.click()
  a.remove()
  URL.revokeObjectURL(url)
}

export function openPrintPdfDialog (html) {
  const win = window.open('', '_blank', 'width=900,height=700')
  if (!win) return false
  win.document.open()
  win.document.write(html)
  win.document.close()
  win.focus()
  setTimeout(() => win.print(), 250)
  return true
}

export function renderOfficerReportBodyHtml (previewData, sectionKeys = []) {
  const esc = escapeXml
  const keys = sectionKeys.length > 0 ? sectionKeys : ['dashboard', 'sla', 'search', 'issues']
  const parts = []

  if (keys.includes('dashboard') && previewData?.dashboard) {
    const d = previewData.dashboard
    parts.push(`<h3>1. แดชบอร์ดภาระงานคำขอ</h3>`)
    parts.push(`<table><thead><tr><th>คำขอเข้า</th><th>ค้างตรวจ</th><th>อนุมัติแล้ว</th><th>ตัดสินแล้ว</th></tr></thead><tbody><tr><td>${d.summary.incoming}</td><td>${d.summary.pending}</td><td>${d.summary.approved}</td><td>${d.summary.decided}</td></tr></tbody></table>`)
    parts.push(`<table><thead><tr><th>ช่วงเวลา</th><th>คำขอเข้า</th><th>อนุมัติ</th></tr></thead><tbody>${(d.trend || []).map(t => `<tr><td>${esc(t.label)}</td><td>${t.incoming}</td><td>${t.approved}</td></tr>`).join('')}</tbody></table>`)
  }

  if (keys.includes('sla') && previewData?.sla) {
    parts.push(`<h3>2. วิเคราะห์ SLA</h3>`)
    parts.push(`<table><thead><tr><th>ขั้นตอน</th><th>เป้าหมายตั้งต้น</th><th>เป้าหมายปัจจุบัน</th><th>มัธยฐาน</th><th>เกินเป้า (%)</th><th>สถานะ</th></tr></thead><tbody>${(previewData.sla.steps || []).map(s => `<tr><td>${esc(s.step)}</td><td>${s.initialTargetDays ?? s.targetDays} วัน</td><td>${s.targetDays} วัน</td><td>${s.medianDays} วัน</td><td>${s.overTargetPct}%</td><td>${s.medianDays > s.targetDays ? 'เกินเป้าหมาย' : 'ตามเกณฑ์'}</td></tr>`).join('')}</tbody></table>`)
  }

  if (keys.includes('search') && previewData?.search) {
    const s = previewData.search
    parts.push(`<h3>3. วิเคราะห์การค้นหา</h3>`)
    parts.push(`<table><thead><tr><th>พันธุ์พืชยอดนิยม</th><th>จำนวนครั้ง</th></tr></thead><tbody>${(s.topPlants || []).map(p => `<tr><td>${esc(p.name)}</td><td>${p.count}</td></tr>`).join('')}</tbody></table>`)
    parts.push(`<table><thead><tr><th>คำค้นที่ไม่พบผลลัพธ์</th><th>จำนวนครั้ง</th><th>ล่าสุด</th></tr></thead><tbody>${(s.zeroResultQueries || []).map(z => `<tr><td>${esc(z.query)}</td><td>${z.count}</td><td>${esc(z.lastSearched)}</td></tr>`).join('')}</tbody></table>`)
  }

  if (keys.includes('issues') && previewData?.issues) {
    const iss = previewData.issues
    parts.push(`<h3>4. วิเคราะห์ปัญหาที่พบบ่อย</h3>`)
    if (!iss.hasEnoughSamples) {
      parts.push(`<p>ตัวอย่างไม่เพียงพอ (ต้องมีอย่างน้อย ${iss.minSampleSize || 10} รายการ)</p>`)
    } else {
      parts.push(`<table><thead><tr><th>ข้อที่ตรวจไม่ผ่านบ่อย</th><th>พืช</th><th>จำนวนครั้ง</th></tr></thead><tbody>${(iss.failedChecklistItems || []).map(i => `<tr><td>${esc(i.item)}</td><td>${esc(i.plant)}</td><td>${i.count}</td></tr>`).join('')}</tbody></table>`)
    }
  }

  return parts.join('\n')
}

export function renderFarmerReportBodyHtml (previewData) {
  const esc = escapeXml
  const parts = []

  if (previewData?.requests?.length) {
    parts.push(`<h3>1. สรุปคำขอ</h3><table><thead><tr><th>รหัส</th><th>พืช</th><th>วันที่ยื่น</th><th>สถานะ</th></tr></thead><tbody>${previewData.requests.map(r => `<tr><td>${esc(r.id)}</td><td>${esc(r.crop)}</td><td>${esc(r.date)}</td><td>${esc(r.status)}</td></tr>`).join('')}</tbody></table>`)
  }
  if (previewData?.docs?.length) {
    parts.push(`<h3>2. ความพร้อมเอกสาร</h3><table><thead><tr><th>รายการเอกสาร</th><th>สถานะ</th></tr></thead><tbody>${previewData.docs.map(d => `<tr><td>${esc(d.name)}</td><td>${esc(d.status)}</td></tr>`).join('')}</tbody></table>`)
  }
  if (previewData?.certs?.length) {
    parts.push(`<h3>3. ประวัติใบรับรอง</h3><table><thead><tr><th>เลขใบรับรอง</th><th>วันออก</th><th>วันหมดอายุ</th><th>สถานะ</th></tr></thead><tbody>${previewData.certs.map(c => `<tr><td>${esc(c.no)}</td><td>${esc(c.issued)}</td><td>${esc(c.expire)}</td><td>${esc(c.status)}</td></tr>`).join('')}</tbody></table>`)
  }
  if (previewData?.plantLaws?.length) {
    parts.push(`<h3>4. ข้อมูลพันธุ์พืชและกฎหมายที่เกี่ยวข้อง</h3>`)
    for (const p of previewData.plantLaws) {
      parts.push(`<div class="plant-box"><strong>${esc(p.plantName)}</strong> (พันธุ์: ${esc(p.variety)} · ${esc(p.certType)})`)
      if (!p.laws?.length) {
        parts.push(`<div>ไม่มีกฎหมายที่เกี่ยวข้อง</div>`)
      } else {
        for (let i = 0; i < p.laws.length; i++) {
          const law = p.laws[i]
          parts.push(`<div style="margin-top:6px;"><strong>${i + 1}. ${esc(law.lawCode)}</strong> — ${esc(law.lawName)}<ul>${law.versions.map(v => `<li>ฉบับที่ ${v.version}: ${v.version === 1 ? `มีผลบังคับ ${esc(v.date)}` : `เปลี่ยนแปลง ${esc(v.date)}`} — ${esc(v.summary)} ${v.isCurrent ? '<strong>(ใช้บังคับปัจจุบัน)</strong>' : ''}</li>`).join('')}</ul></div>`)
        }
      }
      parts.push(`</div>`)
    }
  }
  return parts.join('\n')
}
