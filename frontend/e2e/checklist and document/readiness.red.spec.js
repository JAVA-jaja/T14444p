import { test, expect, signIn } from '../fixtures/app.js'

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
