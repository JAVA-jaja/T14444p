import { test, expect, signIn } from '../fixtures/app.js'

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
