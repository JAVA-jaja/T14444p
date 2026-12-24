import { test, expect, signIn } from '../fixtures/app.js'

test('RED คำขอใหม่ที่บันทึกเป็นแบบร่างแสดงสถานะอนุมัติแล้ว', async ({ page }) => {
  await signIn(page, 'farmer')
  await page.goto('/application/new')
  await page.locator('#ap-name').fill('ประยูร ทำนาดี')
  await page.locator('#ap-cid').fill('1100500987654')
  await page.locator('#ap-phone').fill('089-111-2233')
  await page.locator('#ap-addr').fill('12 หมู่ 3 ต.เมือง อ.เมือง จ.ขอนแก่น 40000')
  await page.getByRole('button', { name: 'บันทึกแบบร่าง' }).click()
  await expect(page).toHaveURL(/\/application\/\d+$/)
  // RED: deliberately expect "อนุมัติแล้ว" instead of "แบบร่าง" on a newly saved draft.
  // RED: Error: expect(locator).toBeVisible() failed
  // RED: Locator: locator('.badge').filter({ hasText: 'อนุมัติแล้ว' }).first()
  // RED: Expected: visible
  // RED: Timeout: 2000ms
  // RED: Error: element(s) not found
  await expect(page.locator('.badge', { hasText: 'อนุมัติแล้ว' }).first()).toBeVisible({ timeout: 2000 })
})
