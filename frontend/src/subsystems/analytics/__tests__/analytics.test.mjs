import { describe, it, beforeEach } from 'node:test'
import assert from 'node:assert/strict'
import { resetMockDb } from '../mocks/mockDb.js'
import { SECTION_ROLES, MIN_SAMPLE_SIZE } from '../mocks/analyticsMock.js'
import {
  fetchDashboard,
  fetchPoolTasks,
  claimPoolTask,
  createHelpRequest,
  respondHelpRequest,
  fetchSlaAnalysis,
  updateSlaTarget,
  fetchSearchAnalytics,
  fetchCommonIssues,
  createContentImprovement,
  updateImprovementStatus,
  fetchContentImprovements,
  fetchFarmerPlantLaws,
  previewFarmerReport,
  generateFarmerReport,
  previewReport,
  generateReport,
  fetchExportHistory,
  reExportReport,
  fetchTemplateSettings,
  saveTemplateSettings,
  resetTemplateSettings
} from '../services/analyticsApi.js'
import {
  buildXlsxWorkbook,
  buildReportExcelSheets,
  buildPrintableReportHtml,
  renderOfficerReportBodyHtml,
  buildFarmerIcsContent
} from '../utils/fileExporters.js'

describe('U10 Analytics & Reporting Subsystem', () => {
  beforeEach(() => {
    resetMockDb()
  })

  it('Dashboard: returns weekly/daily/monthly/yearly totals matching summary and empty period returns null', async () => {
    const empty = await fetchDashboard({ period: 'empty' })
    assert.equal(empty, null)

    for (const granularity of ['daily', 'weekly', 'monthly', 'yearly']) {
      const dash = await fetchDashboard({ period: '30d', area: 'all', certType: 'all', granularity })
      assert.ok(dash, `Expected dashboard for ${granularity}`)
      assert.ok(dash.weeklyRequests.length > 0)
      if (granularity !== 'yearly') {
        const sumIncoming = dash.weeklyRequests.reduce((s, w) => s + w.incoming, 0)
        assert.equal(dash.summary.incoming, sumIncoming)
      }
    }
  })

  it('Dashboard Pool & Help Requests: persists claim, delegation, and accept/reject decisions', async () => {
    const initial = await fetchPoolTasks()
    assert.ok(initial.poolTasks.length >= 3)

    const target = initial.poolTasks[0]
    const claimRes = await claimPoolTask(target.id, 'สมหญิง ตรวจดี')
    assert.equal(claimRes.ok, true)

    const helpRes = await createHelpRequest({
      reqId: target.id,
      crop: target.crop,
      fromOfficer: 'สมหญิง ตรวจดี',
      toOfficer: 'วิภาดา รักงาน'
    })
    assert.equal(helpRes.ok, true)
    assert.equal(helpRes.helpRequest.status, 'รอตอบรับ')

    const rejectRes = await respondHelpRequest(helpRes.helpRequest.id, 'ปฏิเสธ')
    assert.equal(rejectRes.ok, true)
    assert.equal(rejectRes.helpRequest.status, 'ปฏิเสธ')

    const after = await fetchPoolTasks()
    assert.equal(after.poolTasks[0].assignedTo, 'สมหญิง ตรวจดี')
    assert.equal(after.helpRequests[0].status, 'ปฏิเสธ')
  })

  it('SLA: keeps initialTargetDays locked while updating targetDays and recording audit log', async () => {
    const before = await fetchSlaAnalysis({ period: '30d' })
    const firstStep = before.steps[0]
    const lockedInitial = firstStep.initialTargetDays

    const res = await updateSlaTarget({
      period: '30d',
      stepName: firstStep.step,
      nextTargetDays: 5,
      by: 'สมชาย ใจดี'
    })
    assert.equal(res.ok, true)

    const after = await fetchSlaAnalysis({ period: '30d' })
    const updatedStep = after.steps.find(s => s.step === firstStep.step)
    assert.equal(updatedStep.initialTargetDays, lockedInitial)
    assert.equal(updatedStep.targetDays, 5)
    assert.equal(after.auditLogs.length, 1)
    assert.equal(after.auditLogs[0].toDays, 5)
  })

  it('Search Analytics: supports 7d/30d/90d/empty periods and daily/weekly/monthly/yearly granularities', async () => {
    const empty = await fetchSearchAnalytics({ period: 'empty' })
    assert.equal(empty.sufficient, false)

    const s7d = await fetchSearchAnalytics({ period: '7d', granularity: 'daily' })
    const s90d = await fetchSearchAnalytics({ period: '90d', granularity: 'yearly' })
    assert.equal(s7d.sufficient, true)
    assert.equal(s7d.trend.length, 5)
    assert.equal(s90d.trend.length, 3)
    assert.notEqual(s7d.topPlants[0].count, s90d.topPlants[0].count)
  })

  it('Common Issues & Content Improvement: respects MIN_SAMPLE_SIZE and prevents duplicate improvements', async () => {
    assert.equal(MIN_SAMPLE_SIZE, 10)
    const issues = await fetchCommonIssues({ plant: 'all', certType: 'all' })
    assert.equal(issues.sufficient, true)

    const firstCreate = await createContentImprovement({
      sourceType: 'U10-04',
      sourceKey: 'zq-unique-test',
      title: 'ทดสอบเพิ่มเนื้อหา'
    })
    assert.equal(firstCreate.ok, true)

    const dupCreate = await createContentImprovement({
      sourceType: 'U10-04',
      sourceKey: 'zq-unique-test',
      title: 'ทดสอบเพิ่มเนื้อหา'
    })
    assert.equal(dupCreate.ok, false)
    assert.equal(dupCreate.reason, 'DUPLICATE')

    await updateImprovementStatus(firstCreate.item.id, 'รอตรวจสอบ', 'สมชาย ใจดี', { newText: 'เนื้อหาใหม่' })
    const list = await fetchContentImprovements()
    const saved = list.find(i => i.id === firstCreate.item.id)
    assert.equal(saved.status, 'รอตรวจสอบ')
    assert.equal(saved.newText, 'เนื้อหาใหม่')
  })

  it('Farmer Export: returns plant laws with versions oldest-to-newest and rejects all-empty export', async () => {
    const plants = await fetchFarmerPlantLaws('farmer_1')
    const rice = plants.find(p => p.plantId === 'plant-jasmine-105')
    assert.ok(rice)
    assert.equal(rice.laws[0].lawCode, 'พ.ร.บ. คุ้มครองพันธุ์พืช พ.ศ. 2542')
    assert.equal(rice.laws[0].versions.length, 3)
    assert.equal(rice.laws[0].versions[2].isCurrent, true)

    const emptyRes = await generateFarmerReport({
      userId: 'farmer_1',
      sections: ['certHistory'],
      plantIds: [],
      simulateEmptyCert: true
    })
    assert.equal(emptyRes.ok, false)
    assert.equal(emptyRes.reason, 'EMPTY_DATA')

    const preview = await previewFarmerReport({
      userId: 'farmer_1',
      sections: ['requestsSummary', 'plantLaws'],
      plantIds: ['plant-jasmine-105']
    })
    assert.equal(preview.ok, true)
    assert.equal(preview.plantLaws.length, 1)
  })

  it('Officer Export, History, Permissions & Template reset', async () => {
    assert.ok(SECTION_ROLES.dashboard.includes('Verifier'))
    assert.ok(SECTION_ROLES.dashboard.includes('Admin'))

    const emptyGen = await generateReport({
      filters: { period: 'empty', area: 'all', certType: 'all' },
      sections: ['แดชบอร์ดภาระงาน'],
      sectionKeys: ['dashboard'],
      format: 'Excel'
    })
    assert.equal(emptyGen.ok, false)

    const gen = await generateReport({
      filters: { period: '30d', area: 'all', certType: 'all' },
      granularity: 'monthly',
      filterSummary: '30 วันที่ผ่านมา · รายเดือน',
      sections: ['แดชบอร์ดภาระงาน', 'วิเคราะห์ SLA'],
      sectionKeys: ['dashboard', 'sla'],
      format: 'Excel',
      createdBy: 'สมชาย ใจดี'
    })
    assert.equal(gen.ok, true)

    const history = await fetchExportHistory()
    assert.equal(history[0].id, gen.entry.id)

    const reExp = await reExportReport(gen.entry.id, 'สมหญิง ตรวจดี')
    assert.equal(reExp.ok, true)

    await saveTemplateSettings({ agencyName: 'หน่วยงานทดสอบ', logoName: '', logoPreviewUrl: '', footerText: 'ท้ายกระดาษ' })
    const savedTpl = await fetchTemplateSettings()
    assert.equal(savedTpl.agencyName, 'หน่วยงานทดสอบ')
    const resetTpl = await resetTemplateSettings()
    assert.notEqual(resetTpl.agencyName, 'หน่วยงานทดสอบ')
  })

  it('Exporters: builds valid PK-ZIP multi-sheet .xlsx, full A4 HTML, and RFC 5545 .ics', async () => {
    const preview = await previewReport({
      filters: { period: '30d', area: 'all', certType: 'all' },
      granularity: 'weekly',
      sections: ['dashboard', 'sla', 'search', 'issues']
    })
    const sheets = buildReportExcelSheets(preview, ['dashboard', 'sla', 'search', 'issues'])
    assert.equal(sheets.length, 4)

    const { bytes } = buildXlsxWorkbook(sheets)
    // Valid ZIP header signature "PK\x03\x04"
    assert.equal(bytes[0], 0x50)
    assert.equal(bytes[1], 0x4b)
    assert.equal(bytes[2], 0x03)
    assert.equal(bytes[3], 0x04)

    const zipText = new TextDecoder().decode(bytes)
    assert.ok(zipText.includes('[Content_Types].xml'))
    assert.ok(zipText.includes('xl/worksheets/sheet1.xml'))
    assert.ok(zipText.includes('xl/worksheets/sheet4.xml'))

    const bodyHtml = renderOfficerReportBodyHtml(preview, ['dashboard', 'sla'])
    const docHtml = buildPrintableReportHtml({
      title: 'รายงานทดสอบ',
      reportNo: 'EXP-2569-999',
      createdAt: '12/12/2569',
      creator: 'สมชาย ใจดี',
      conditions: '30 วันที่ผ่านมา',
      template: preview.template,
      bodyHtml
    })
    assert.ok(docHtml.includes('แดชบอร์ดภาระงาน'))
    assert.ok(docHtml.includes('วิเคราะห์ SLA'))

    const ics = buildFarmerIcsContent([{ summary: 'นัดตรวจแปลง', dtStart: '20261220T090000' }])
    assert.ok(ics.includes('BEGIN:VCALENDAR'))
    assert.ok(ics.includes('BEGIN:VEVENT'))
    assert.ok(ics.includes('END:VCALENDAR'))
  })
})
