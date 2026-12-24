import { test, expect, signIn } from '../fixtures/app.js'

test('RED โปรไฟล์แสดงเบอร์เดิมหลังบันทึกเบอร์ใหม่', async ({ page }) => {
  await signIn(page)
  await page.goto('/users/profile')
  const phone = page.getByLabel('เบอร์โทรศัพท์')
  await expect(phone).toHaveValue('081-234-5678')
  await phone.fill('0899999999')
  await page.getByRole('button', { name: 'บันทึกข้อมูล' }).click()
  await expect(page.getByText('บันทึกโปรไฟล์แล้ว')).toBeVisible()
  await page.reload()
  // RED: deliberately expect the old value after saving the new one.
  await expect(phone).toHaveValue('081-234-5678', { timeout: 2000 })
})
