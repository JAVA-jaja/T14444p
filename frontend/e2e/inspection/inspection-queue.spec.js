import { test, expect, signIn } from '../fixtures/app.js'

test('ยังไม่เข้าสู่ระบบเข้า /inspection ต้องถูกส่งไป /login', async ({ page }) => {
  await page.goto('/inspection')
  await expect(page).toHaveURL(/\/login/)
})

async function switchUser (page, role) {
  await page.evaluate(() => {
    localStorage.removeItem('plant-rights-session')
    sessionStorage.removeItem('plant-rights-session')
    sessionStorage.removeItem('plant-rights-token')
  })
  await signIn(page, role)
}

test('บทบาท Public และ Farmer เข้า /inspection ต้องถูกส่งไป /403', async ({ page }) => {
  await signIn(page, 'public')
  await page.goto('/inspection')
  await expect(page).toHaveURL(/\/403/)

  await switchUser(page, 'farmer')
  await page.goto('/inspection')
  await expect(page).toHaveURL(/\/403/)
})

test('บทบาท Verifier เข้าคิวและรายละเอียดได้แต่ไม่เห็นส่วนมอบหมายงาน', async ({ page }) => {
  await signIn(page, 'verifier')
  await page.goto('/inspection')
  await expect(page.getByRole('heading', { name: 'คิวคำขอรอตรวจสอบและอนุมัติ' })).toBeVisible()
  await page.goto('/inspection/1001')
  await expect(page.getByRole('heading', { name: /ตรวจสอบคำขอ PVP-2569-0001/ })).toBeVisible()
  await expect(page.locator('#assign-officer')).toHaveCount(0)
  await expect(page.getByRole('button', { name: 'รับเรื่องเข้าสู่การตรวจสอบ' })).toBeVisible()
  await expect(page.getByRole('button', { name: 'อนุมัติคำขอ (APPROVED)' })).toBeVisible()
})

test('Admin ดูคิวงาน สลับแท็บ 4 สถานะ และเปิดหน้าประวัติ /inspection/history', async ({ page }) => {
  await signIn(page, 'admin')
  await page.goto('/inspection')
  await expect(page.getByRole('heading', { name: 'คิวคำขอรอตรวจสอบและอนุมัติ' })).toBeVisible()
  // ค่าเริ่มต้นเป็นแท็บ WAITING (เฉพาะ 1001; ไม่รวม DRAFT 1003)
  await expect(page.locator('tbody tr')).toHaveCount(1)
  await expect(page.locator('tbody')).toContainText('PVP-2569-0001')

  await page.getByRole('button', { name: /คำขอในระบบทั้งหมด/ }).click()
  await expect(page.locator('tbody tr')).toHaveCount(3)
  await expect(page.locator('tbody')).not.toContainText('PVP-2569-0003')

  await page.getByRole('button', { name: /ดำเนินการแล้ว/ }).click()
  await expect(page.locator('tbody tr')).toHaveCount(2)
  await expect(page.locator('tbody')).toContainText('PVP-2569-0002')
  await expect(page.locator('tbody')).toContainText('PVP-2569-0004')

  await page.getByRole('button', { name: /กำลังตรวจ \/ รออนุมัติ/ }).click()
  await expect(page.getByText('ไม่พบคำขอที่ตรงกับเงื่อนไข')).toBeVisible()

  await page.goto('/inspection/history')
  await expect(page.getByRole('heading', { name: 'ประวัติการตรวจสอบและพิจารณาคำขอ' })).toBeVisible()
  await expect(page.locator('tbody tr')).toHaveCount(2)
})

test('ค้นหา กรองประเภท สถานะ ความเร่งด่วน ล้างตัวกรอง และเปิดดูคำขอที่ไม่พบ', async ({ page }) => {
  await signIn(page, 'admin')
  await page.goto('/inspection')
  await page.getByRole('button', { name: /คำขอในระบบทั้งหมด/ }).click()
  await expect(page.locator('tbody tr')).toHaveCount(3)

  await page.locator('#insp-search').fill('มันสำปะหลัง')
  await expect(page.locator('tbody tr')).toHaveCount(1)
  await expect(page.locator('tbody')).toContainText('PVP-2569-0004')

  await page.getByRole('button', { name: 'ล้างตัวกรอง' }).first().click()
  await expect(page.locator('tbody tr')).toHaveCount(3)

  await page.locator('#insp-type').selectOption('ขึ้นทะเบียนพันธุ์พืชใหม่')
  await expect(page.locator('tbody tr')).toHaveCount(1)
  await expect(page.locator('tbody')).toContainText('PVP-2569-0001')

  await page.locator('#insp-status').selectOption('APPROVED')
  await expect(page.getByText('ไม่พบคำขอที่ตรงกับเงื่อนไข')).toBeVisible()

  await page.getByRole('button', { name: 'ล้างตัวกรอง' }).first().click()
  await page.locator('#insp-priority').selectOption('HIGH')
  await expect(page.getByText('ไม่พบคำขอที่ตรงกับเงื่อนไข')).toBeVisible()

  await page.goto('/inspection/999999')
  await expect(page.getByText('ไม่พบข้อมูลคำขอ')).toBeVisible()
  await page.getByRole('link', { name: 'กลับไปคิวงาน' }).first().click()
  await expect(page).toHaveURL(/\/inspection$/)
})
