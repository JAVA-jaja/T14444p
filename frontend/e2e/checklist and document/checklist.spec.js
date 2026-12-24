import { test, expect, signIn } from '../fixtures/app.js'

test.describe('documents', () => {
  async function createList(page) {
    await page.getByRole('button', { name: 'สร้างเช็กลิสต์' }).first().click()
    const form = page.locator('form.create-modal')
    await form.getByLabel('แม่แบบ').selectOption('template-1')
    await form.getByLabel('เลขที่คำขอ').fill('APP-001')
    await form.getByLabel('เลขที่ใบรับรอง').fill('CERT-001')
    await form.getByRole('button', { name: 'สร้างรายการ' }).click()
    await expect(page.getByRole('heading', { name: 'รายการเอกสาร', exact: true })).toBeVisible()
  }

  test.beforeEach(async ({ page, api }) => {
    await signIn(page, 'farmer')
    await page.goto('/checklists')
    await expect(page.getByRole('heading', { name: 'ระบบเช็กลิสต์และเอกสาร' })).toBeVisible()
  })

  test('เริ่มจากรายการว่าง ยกเลิก และสร้างเช็กลิสต์', async ({ page, api }) => {
    await expect(page.getByText('ยังไม่มีเช็กลิสต์')).toBeVisible()
    await page.getByRole('button', { name: 'สร้างเช็กลิสต์' }).first().click()
    await page.locator('form.create-modal').getByRole('button', { name: 'ยกเลิก' }).click()
    await expect(page.locator('form.create-modal')).toHaveCount(0)
    await createList(page)
    await expect(page.getByText(/คำขอ APP-001/)).toBeVisible()
    await expect(page.getByText('เตรียมแล้ว 0%')).toBeVisible()
    expect(api.lists).toHaveLength(1)
    await page.getByRole('link', { name: 'กลับรายการ' }).click()
    await expect(page.getByText('ชุดเอกสารตัวอย่าง')).toBeVisible()
    await page.getByRole('link', { name: 'เปิดรายการเอกสาร' }).click()
    await expect(page.getByText(/ใบรับรอง CERT-001/)).toBeVisible()
  })

  test('แนบ เปลี่ยน ดาวน์โหลด ลบไฟล์ และคำนวณความพร้อม', async ({ page }) => {
    await createList(page)
    const main = page.locator('article.item').filter({ hasText: 'เอกสารหลัก' })
    const optional = page.locator('article.item').filter({ hasText: 'หมายเหตุเพิ่มเติม' })
    await main.getByRole('checkbox').click()
    await expect(page.getByText(/กรุณาแนบไฟล์ก่อนติ๊กรายการนี้/)).toBeVisible()
    await expect(main.getByRole('checkbox')).not.toBeChecked()
    const file = { name: 'document.pdf', mimeType: 'application/pdf', buffer: Buffer.from('%PDF-1.4 test') }
    await main.locator('input[type=file]').setInputFiles(file)
    await expect(main.getByRole('checkbox')).toBeChecked()
    await expect(page.getByText('เตรียมแล้ว 50%')).toBeVisible()
    await expect(page.getByText('พร้อมดำเนินการ')).toBeVisible()
    await main.locator('input[type=file]').setInputFiles(file)
    const pending = page.waitForEvent('download')
    await main.getByRole('button', { name: 'document.pdf' }).click()
    expect((await pending).suggestedFilename()).toBe('document.pdf')
    await optional.getByRole('checkbox').check()
    await expect(page.getByText('เตรียมแล้ว 100%')).toBeVisible()
    await main.getByRole('button', { name: 'ลบไฟล์' }).click()
    await page.getByRole('dialog').getByRole('button', { name: 'ยกเลิก' }).click()
    await expect(main.getByRole('button', { name: 'document.pdf' })).toBeVisible()
    await main.getByRole('button', { name: 'ลบไฟล์' }).click()
    await page.getByRole('dialog').getByRole('button', { name: 'ลบไฟล์' }).click()
    await expect(main.getByRole('checkbox')).not.toBeChecked()
    await expect(page.getByText('เตรียมแล้ว 50%')).toBeVisible()
    await expect(page.getByText('กำลังเตรียมเอกสาร')).toBeVisible()
    await optional.getByRole('checkbox').uncheck()
    await expect(page.getByText('เตรียมแล้ว 0%')).toBeVisible()
  })

  test('ดาวน์โหลดไฟล์ตัวอย่างจากรายการเอกสาร', async ({ page }) => {
    await createList(page)
    const pending = page.waitForEvent('download')
    await page.getByRole('button', { name: 'ดาวน์โหลดตัวอย่าง' }).click()
    expect((await pending).suggestedFilename()).toBe('sample.pdf')
  })

  test('แสดงข้อผิดพลาดเมื่อสร้างและลองสร้างอีกครั้ง', async ({ page, api }) => {
    await page.route('**/api/checklists', route => {
      if (route.request().method() === 'POST') return route.fulfill({ status: 400, json: { message: 'สร้างไม่สำเร็จ' } })
      return route.fallback()
    }, { times: 1 })
    await page.getByRole('button', { name: 'สร้างเช็กลิสต์' }).first().click()
    const form = page.locator('form.create-modal')
    await form.getByLabel('แม่แบบ').selectOption('template-1')
    await form.getByRole('button', { name: 'สร้างรายการ' }).click()
    await expect(page.getByText('สร้างเช็กลิสต์ไม่สำเร็จ')).toBeVisible()
    await form.getByRole('button', { name: 'สร้างรายการ' }).click()
    await expect(page.getByRole('heading', { name: 'รายการเอกสาร', exact: true })).toBeVisible()
  })

  test('โหลดรายการไม่สำเร็จแล้วลองอีกครั้ง', async ({ page, api }) => {
    await createList(page)
    await page.route('**/api/checklists/list-*', route => route.fulfill({ status: 500, json: { message: 'โหลดไม่ได้' } }), { times: 1 })
    await page.reload()
    await expect(page.getByText('โหลดรายการไม่สำเร็จ')).toBeVisible()
    await page.getByRole('button', { name: 'ลองอีกครั้ง' }).click()
    await expect(page.getByRole('heading', { name: 'รายการเอกสาร', exact: true })).toBeVisible()
  })

  test('ไม่มีแม่แบบให้เลือกจึงยังสร้างเช็กลิสต์ไม่ได้', async ({ page, api }) => {
    api.templates.length = 0
    await page.reload()
    await expect(page.getByText('ยังไม่มีเช็กลิสต์')).toBeVisible()
    await expect(page.getByText('ยังไม่มีแม่แบบที่เปิดใช้งาน')).toBeVisible()
    await expect(page.getByRole('button', { name: 'สร้างเช็กลิสต์' })).toBeDisabled()
  })

  test('แนบไฟล์ไม่สำเร็จแล้วลองแนบอีกครั้ง', async ({ page, api }) => {
    await createList(page)
    await page.route('**/api/checklists/*/items/*/file', route => route.fulfill({
      status: 400, json: { message: 'ไฟล์เกินขนาดที่กำหนด' }
    }), { times: 1 })
    const main = page.locator('article.item').filter({ hasText: 'เอกสารหลัก' })
    const file = { name: 'document.pdf', mimeType: 'application/pdf', buffer: Buffer.from('%PDF-1.4 test') }
    await main.locator('input[type=file]').setInputFiles(file)
    await expect(page.getByText(/ไฟล์เกินขนาดที่กำหนด/)).toBeVisible()
    await expect(main.getByRole('checkbox')).not.toBeChecked()
    await main.locator('input[type=file]').setInputFiles(file)
    await expect(main.getByRole('checkbox')).toBeChecked()
  })
})

test.describe('templates', () => {
  test.beforeEach(async ({ page, api }) => {
    await signIn(page)
    await page.goto('/checklists')
    await expect(page.getByRole('heading', { name: 'แม่แบบเช็กลิสต์และเอกสาร' })).toBeVisible()
  })

  test('สร้างแม่แบบ เพิ่ม ย้าย และลบรายการเอกสาร', async ({ page, api }) => {
    await page.getByRole('link', { name: 'สร้างแม่แบบ' }).click()
    await page.getByLabel('ชื่อแม่แบบ').fill('แม่แบบทดสอบ')
    await page.getByLabel('ประเภทใบรับรอง').fill('ใบรับรองใหม่')
    const items = page.locator('.item-editor')
    await items.nth(0).getByLabel('ชื่อรายการ').fill('รายการแรก')
    await page.getByRole('button', { name: 'เพิ่มรายการ' }).click()
    await items.nth(1).getByLabel('ชื่อรายการ').fill('รายการสอง')
    await items.nth(1).getByRole('button', { name: 'ขึ้น' }).click()
    await expect(items.nth(0).getByLabel('ชื่อรายการ')).toHaveValue('รายการสอง')
    await items.nth(0).getByRole('button', { name: 'ลง' }).click()
    await items.nth(1).getByRole('button', { name: 'ลบ' }).click()
    await expect(items).toHaveCount(1)
    await page.getByRole('button', { name: 'บันทึกแม่แบบ' }).click()
    await expect(page.getByRole('heading', { name: 'แม่แบบทดสอบ' })).toBeVisible()
    expect(api.templates[0].items[0].name).toBe('รายการแรก')
    expect(api.templates[0].active).toBe(true)
  })

  test('ตรวจสอบชนิดไฟล์ที่จำเป็นและยกเลิกการสร้าง', async ({ page }) => {
    await page.getByRole('link', { name: 'สร้างแม่แบบ' }).click()
    await page.getByLabel('ชื่อแม่แบบ').fill('แม่แบบไม่ครบ')
    await page.getByLabel('ประเภทใบรับรอง').fill('ใบรับรอง')
    const item = page.locator('.item-editor')
    await item.getByLabel('ชื่อรายการ').fill('เอกสาร')
    for (const type of ['pdf', 'jpg', 'jpeg', 'png']) await item.getByLabel(type, { exact: true }).uncheck()
    await page.getByRole('button', { name: 'บันทึกแม่แบบ' }).click()
    await expect(page.getByText('กรุณาระบุรายการและชนิดไฟล์ให้ครบ')).toBeVisible()
    await page.getByRole('link', { name: 'ยกเลิก' }).click()
    await expect(page.getByRole('heading', { name: 'แม่แบบเช็กลิสต์และเอกสาร' })).toBeVisible()
  })

  test('สร้างฉบับใหม่และสลับสถานะแม่แบบ', async ({ page, api }) => {
    const card = page.locator('article').filter({ hasText: 'ชุดเอกสารตัวอย่าง' })
    await card.getByRole('link', { name: 'สร้างฉบับใหม่' }).click()
    await expect(page.getByLabel('ชื่อแม่แบบ')).toHaveValue('ชุดเอกสารตัวอย่าง')
    await page.getByLabel('ชื่อแม่แบบ').fill('ชุดเอกสารฉบับใหม่')
    await page.getByRole('button', { name: 'บันทึกแม่แบบ' }).click()
    const updated = page.locator('article').filter({ hasText: 'ชุดเอกสารฉบับใหม่' })
    await expect(updated).toContainText('ฉบับที่ 2')
    await updated.getByRole('button', { name: 'ปิดใช้งาน' }).click()
    await expect(updated).toContainText('ปิดใช้งาน')
    await updated.getByRole('button', { name: 'เปิดใช้งาน' }).click()
    await expect(updated).toContainText('เปิดใช้งาน')
    expect(api.templates).toHaveLength(2)
  })

  test('แนบและดาวน์โหลดไฟล์ตัวอย่าง', async ({ page }) => {
    const card = page.locator('article').filter({ hasText: 'ชุดเอกสารตัวอย่าง' })
    await card.locator('summary').click()
    const pending = page.waitForEvent('download')
    await card.getByRole('button', { name: /ดาวน์โหลดตัวอย่าง/ }).click()
    expect((await pending).suggestedFilename()).toBe('sample.pdf')
    await card.locator('input[type=file]').first().setInputFiles({
      name: 'sample-upload.pdf', mimeType: 'application/pdf', buffer: Buffer.from('%PDF-1.4 sample')
    })
    await expect(card.getByRole('button', { name: /sample-upload.pdf/ })).toBeVisible()
  })

  test('โหลดแม่แบบไม่สำเร็จและลองอีกครั้ง', async ({ page, api }) => {
    await page.route('**/api/checklists/templates', route => route.fulfill({ status: 500, json: { message: 'โหลดไม่ได้' } }), { times: 1 })
    await page.reload()
    await expect(page.getByText('โหลดแม่แบบไม่สำเร็จ')).toBeVisible()
    await page.getByRole('button', { name: 'ลองอีกครั้ง' }).click()
    await expect(page.getByRole('heading', { name: 'ชุดเอกสารตัวอย่าง' })).toBeVisible()
  })
})

test.describe('readiness', () => {
  test('RED เช็กลิสต์ที่เพิ่งสร้างมีความพร้อม 100%', async ({ page, api }) => {
    await signIn(page, 'farmer')
    await page.goto('/checklists')
    await page.getByRole('button', { name: 'สร้างเช็กลิสต์' }).first().click()
    const form = page.locator('form.create-modal')
    await form.getByLabel('แม่แบบ').selectOption('template-1')
    await form.getByLabel('เลขที่คำขอ').fill('APP-RED')
    await form.getByLabel('เลขที่ใบรับรอง').fill('CERT-RED')
    await form.getByRole('button', { name: 'สร้างรายการ' }).click()
    await expect(page.getByRole('heading', { name: 'รายการเอกสาร', exact: true })).toBeVisible()
    // RED: deliberately expect 100% before any documents have been prepared.
    await expect(page.getByText('เตรียมแล้ว 100%')).toBeVisible({ timeout: 2000 })
  })
})
