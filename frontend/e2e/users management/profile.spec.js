import { test, expect, signIn } from '../fixtures/app.js'

test('แก้ไขข้อมูลส่วนตัวและเปิดโปรไฟล์อีกครั้ง', async ({ page }) => {
  await signIn(page)
  await page.goto('/users/profile')
  const phone = page.getByLabel('เบอร์โทรศัพท์')
  await expect(phone).toHaveValue('081-234-5678')
  await phone.fill('0899999999')
  await page.getByLabel('จังหวัด/ที่อยู่').fill('ลำพูน')
  await page.getByRole('button', { name: 'บันทึกข้อมูล' }).click()
  await expect(page.getByText('บันทึกโปรไฟล์แล้ว')).toBeVisible()
  await page.reload()
  await expect(phone).toHaveValue('0899999999')
  await expect(page.getByLabel('จังหวัด/ที่อยู่')).toHaveValue('ลำพูน')
})
