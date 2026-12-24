import { test, expect, signIn } from '../fixtures/app.js'

test.beforeEach(async ({ page }) => {
  await signIn(page, 'admin')
  await page.goto('/inspection/1001')
  await expect(page.getByRole('heading', { name: /ตรวจสอบคำขอ PVP-2569-0001/ })).toBeVisible()
})

test('มอบหมายงาน (TaskAssignment) เปลี่ยนผู้รับผิดชอบ และรับเรื่องเป็น UNDER_REVIEW', async ({ page }) => {
  await page.locator('#assign-officer').selectOption('2001')
  await page.locator('#assign-priority').selectOption('HIGH')
  await page.getByRole('button', { name: 'มอบหมายงาน' }).click()
  await expect(page.getByText('ความด่วน: ด่วนมาก')).toBeVisible()
  await expect(page.getByText('มอบหมายแล้ว')).toBeVisible()

  await page.locator('#assign-officer').selectOption('2002')
  await page.getByRole('button', { name: 'เปลี่ยนผู้รับผิดชอบ' }).click()
  await expect(page.getByText('เปลี่ยนผู้รับผิดชอบ')).toBeVisible()

  await page.getByRole('button', { name: 'รับเรื่องเข้าสู่การตรวจสอบ' }).click()
  await expect(page.getByText('สถานะปัจจุบัน: กำลังตรวจสอบ')).toBeVisible()
  await expect(page.getByText('รับเรื่องตรวจแล้ว')).toBeVisible()
  await expect(page.getByRole('button', { name: 'รับเรื่องเข้าสู่การตรวจสอบ' })).toHaveCount(0)

  await page.reload()
  await expect(page.getByText('สถานะปัจจุบัน: กำลังตรวจสอบ')).toBeVisible()
  await expect(page.getByText('ความด่วน: ด่วนมาก')).toBeVisible()
  await expect(page.getByText('รับเรื่องตรวจแล้ว')).toBeVisible()
})

test('ตรวจเอกสารรายไฟล์ — ตรวจหมายเหตุว่าง ปฏิเสธพร้อมเหตุผล ผ่าน VERIFIED และคงอยู่หลังโหลดใหม่', async ({ page }) => {
  // เอกสารที่ seed เป็น VERIFIED (3002) ต้องแสดงใน dropdown ได้ถูกต้อง
  await expect(page.locator('#doc-status-3002')).toHaveValue('VERIFIED')

  const doc1Card = page.locator('.card.tight', { hasText: 'แบบคำขอ_พพ1_ข้าวหอมปทุมทอง69.pdf' })
  await page.locator('#doc-status-3001').selectOption('REJECTED')
  await doc1Card.getByRole('button', { name: 'บันทึกผลไฟล์' }).click()
  await expect(page.getByText('กรุณาระบุหมายเหตุ')).toBeVisible()

  await page.locator('#doc-reject-3001').selectOption('2')
  await page.locator('#doc-remark-3001').fill('ภาพสแกนไม่ชัด กรุณาอัปโหลดใหม่')
  await doc1Card.getByRole('button', { name: 'บันทึกผลไฟล์' }).click()
  await expect(page.getByText('บันทึกผลตรวจเอกสารแล้ว')).toBeVisible()

  const doc3Card = page.locator('.card.tight', { hasText: 'DUS_ข้าวหอมปทุมทอง69.pdf' })
  await page.locator('#doc-status-3003').selectOption('VERIFIED')
  await page.locator('#doc-remark-3003').fill('ตรวจสอบข้อมูล DUS ครบถ้วน')
  await doc3Card.getByRole('button', { name: 'บันทึกผลไฟล์' }).click()
  await expect(doc3Card.locator('.badge', { hasText: 'ตรวจสอบแล้ว' })).toBeVisible()

  await page.reload()
  await expect(page.locator('#doc-status-3001')).toHaveValue('REJECTED')
  await expect(page.locator('#doc-reject-3001')).toHaveValue('2')
  await expect(page.locator('#doc-remark-3001')).toHaveValue('ภาพสแกนไม่ชัด กรุณาอัปโหลดใหม่')
  await expect(page.locator('#doc-status-3003')).toHaveValue('VERIFIED')
  await expect(page.locator('#doc-remark-3003')).toHaveValue('ตรวจสอบข้อมูล DUS ครบถ้วน')
})

test('ส่งกลับแก้ไข (NEED_REVISION) พร้อมตรวจเหตุผลว่างและปิดฟอร์มแก้ไขหลังส่ง', async ({ page }) => {
  await page.getByRole('button', { name: 'ส่งกลับให้ผู้ยื่นแก้ไข (NEED_REVISION)' }).click()
  await expect(page.getByText('กรุณาระบุเหตุผล/หมายเหตุ')).toBeVisible()

  await page.locator('#insp-additional-doc').fill('ภาพถ่ายเมล็ดข้าวความละเอียดสูง')
  await page.locator('#insp-remark').fill('กรุณาแนบภาพถ่ายเพิ่มเติมและตรวจสอบข้อมูลแปลงปลูก')
  await page.getByRole('button', { name: 'ส่งกลับให้ผู้ยื่นแก้ไข (NEED_REVISION)' }).click()

  await expect(page.getByText('สถานะปัจจุบัน: ส่งกลับแก้ไข')).toBeVisible()
  await expect(page.getByText(/จึงปิดการแก้ไขผลการพิจารณาแล้ว/)).toBeVisible()

  await page.reload()
  await expect(page.getByText('สถานะปัจจุบัน: ส่งกลับแก้ไข')).toBeVisible()
  await expect(page.getByRole('button', { name: 'อนุมัติคำขอ (APPROVED)' })).toHaveCount(0)
})

test('ตรวจสอบความสมบูรณ์ของไอคอน SVG ในหน้าตรวจสอบและรายละเอียด', async ({ page }) => {
  const emptySvgCount = await page.locator('svg.i').evaluateAll(svgs =>
    svgs.filter(svg => svg.innerHTML.trim() === '').length
  )
  expect(emptySvgCount).toBe(0)
})
