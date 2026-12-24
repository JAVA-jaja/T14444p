import { test, expect, signIn } from '../fixtures/app.js'
import { readFile } from 'node:fs/promises'

test('ประวัติแสดงรายการเปลี่ยนแปลง ค้นหา และส่งออกผลที่กรอง', async ({ page }) => {
  await signIn(page)
  await page.goto('/users')
  await page.getByRole('button', { name: 'เพิ่มบัญชีผู้ใช้' }).click()
  const form = page.locator('form.user-modal')
  await form.getByLabel('ชื่อและนามสกุล').fill('บัญชีประวัติ')
  await form.getByLabel('อีเมล').fill('history@example.test')
  await form.getByRole('button', { name: 'บันทึกบัญชี' }).click()
  await expect(form).toHaveCount(0)
  await page.goto('/users/audit')
  await page.getByLabel('ค้นหาผู้ดำเนินการหรือบัญชี').fill('บัญชีประวัติ')
  await expect(page.locator('tbody tr')).toHaveCount(1)
  await expect(page.locator('tbody')).toContainText('สร้างบัญชี')
  const pending = page.waitForEvent('download')
  await page.getByRole('button', { name: 'ส่งออก CSV' }).click()
  const download = await pending
  expect(download.suggestedFilename()).toBe('user-audit.csv')
  const csv = await readFile(await download.path(), 'utf8')
  expect(csv).toContain('บัญชีประวัติ')
  expect(csv).not.toContain('มาลี เกษตรไทย')
  await page.getByRole('button', { name: 'ล้างตัวกรอง' }).click()
  await expect(page.locator('tbody tr')).not.toHaveCount(1)
  await page.getByLabel('ประเภทการกระทำ').selectOption('สร้างบัญชี')
  await expect(page.locator('tbody')).toContainText('สร้างบัญชี')
})
