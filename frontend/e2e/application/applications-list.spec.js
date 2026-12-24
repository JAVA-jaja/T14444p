import { test, expect, signIn } from '../fixtures/app.js'

test('ยังไม่เข้าสู่ระบบเข้า /application ต้องถูกส่งไป /login', async ({ page }) => {
  await page.goto('/application')
  await expect(page).toHaveURL(/\/login/)
})

test('บทบาท Public เข้า /application ต้องถูกส่งไป /403', async ({ page }) => {
  await signIn(page, 'public')
  await page.goto('/application')
  await expect(page).toHaveURL(/\/403/)
})

test('บทบาท Verifier ดูรายการได้แต่สร้างหรือแก้ไขคำขอไม่ได้', async ({ page }) => {
  await signIn(page, 'verifier')
  await page.goto('/application')
  await expect(page.getByRole('heading', { name: 'รายการคำขอรับรองและขึ้นทะเบียน' })).toBeVisible()
  await expect(page.getByRole('link', { name: 'ยื่นคำขอใหม่' })).toHaveCount(0)
  await expect(page.getByRole('link', { name: 'แก้ไข' })).toHaveCount(0)

  await page.goto('/application/new')
  await expect(page).toHaveURL(/\/403/)
})

test('แสดงรายการคำขอ การ์ดสรุป ค้นหา กรองประเภทและสถานะ และล้างตัวกรอง', async ({ page }) => {
  await signIn(page, 'farmer')
  await page.goto('/application')
  await expect(page.getByRole('heading', { name: 'รายการคำขอรับรองและขึ้นทะเบียน' })).toBeVisible()
  await expect(page.locator('.stat-card')).toHaveCount(4)
  await expect(page.locator('tbody tr')).toHaveCount(4)

  const search = page.getByLabel('ค้นหาคำขอ')
  await search.fill('ทุเรียนนนท์')
  await expect(page.locator('tbody tr')).toHaveCount(1)
  await expect(page.locator('tbody')).toContainText('PVP-2569-0002')

  await search.fill('ไม่มีคำขอนี้แน่นอน')
  await expect(page.getByText('ไม่พบคำขอที่ตรงกับเงื่อนไข')).toBeVisible()

  await page.getByRole('button', { name: 'ล้างตัวกรอง' }).first().click()
  await expect(page.locator('tbody tr')).toHaveCount(4)

  await page.getByLabel('ประเภทคำขอ').selectOption('ขึ้นทะเบียนพันธุ์พืชใหม่')
  await expect(page.locator('tbody tr')).toHaveCount(2)

  await page.locator('#app-status').selectOption('DRAFT')
  await expect(page.locator('tbody tr')).toHaveCount(1)
  await expect(page.locator('tbody')).toContainText('PVP-2569-0003')

  await page.getByRole('button', { name: 'ล้างตัวกรอง' }).click()
  await expect(page.locator('tbody tr')).toHaveCount(4)
})

test('เปิดดูรายละเอียดคำขอที่ไม่มีอยู่จริงต้องแสดง error state', async ({ page }) => {
  await signIn(page, 'farmer')
  await page.goto('/application/999999')
  await expect(page.getByText('ไม่พบข้อมูลคำขอ')).toBeVisible()
  await expect(page.getByText('ไม่พบคำขอที่ระบุ')).toBeVisible()
  await page.getByRole('link', { name: 'กลับหน้ารายการ' }).click()
  await expect(page).toHaveURL(/\/application$/)
})
