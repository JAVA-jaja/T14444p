import { test, expect, signIn } from '../fixtures/app.js'

test('RED คำขอสถานะยื่นคำขอแล้วแสดงป้ายอนุมัติแล้ว', async ({ page }) => {
  await signIn(page, 'admin')
  await page.goto('/inspection/1001')
  await expect(page.getByRole('heading', { name: /ตรวจสอบคำขอ PVP-2569-0001/ })).toBeVisible()
  // RED: deliberately expect "อนุมัติแล้ว" instead of "ยื่นคำขอแล้ว" on PVP-2569-0001.
  // RED: Error: expect(locator).toBeVisible() failed
  // RED: Locator: getByText('สถานะปัจจุบัน: อนุมัติแล้ว')
  // RED: Expected: visible
  // RED: Timeout: 2000ms
  // RED: Error: element(s) not found
  await expect(page.getByText('สถานะปัจจุบัน: อนุมัติแล้ว')).toBeVisible({ timeout: 2000 })
})
