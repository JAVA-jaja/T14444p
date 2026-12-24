import { test, expect, signIn } from '../fixtures/app.js'

const REQ_DOCS = [
  'แบบคำขอรับรอง/ขึ้นทะเบียน (พ.พ. 1)',
  'สำเนาบัตรประจำตัวประชาชนผู้ยื่นคำขอ',
  'เอกสารแสดงลักษณะประจำพันธุ์ (DUS / ภาพถ่ายพันธุ์พืช)'
]

async function switchUser (page, role) {
  await page.evaluate(() => {
    localStorage.removeItem('plant-rights-session')
    sessionStorage.removeItem('plant-rights-session')
    sessionStorage.removeItem('plant-rights-token')
  })
  await signIn(page, role)
}

function fakePdf (name) {
  return { name, mimeType: 'application/pdf', buffer: Buffer.from(`%PDF-1.4 ${name}`) }
}

test('ส่งต่อรออนุมัติ (PENDING_APPROVAL) และอนุมัติคำขอ (APPROVED) พร้อมคงอยู่หลังโหลดใหม่', async ({ page }) => {
  await signIn(page, 'admin')
  await page.goto('/inspection/1001')
  await page.locator('#insp-remark').fill('ตรวจเอกสารและคุณสมบัติผ่านเกณฑ์ ส่งต่อหัวหน้าอนุมัติ')
  await page.getByRole('button', { name: 'ส่งต่อรออนุมัติ (PENDING_APPROVAL)' }).click()

  await expect(page.getByText('สถานะปัจจุบัน: รออนุมัติ')).toBeVisible()
  await expect(page.getByRole('button', { name: 'ส่งต่อรออนุมัติ (PENDING_APPROVAL)' })).toHaveCount(0)

  await page.locator('#insp-remark').fill('อนุมัติขึ้นทะเบียนพันธุ์พืชเรียบร้อยแล้ว')
  await page.getByRole('button', { name: 'อนุมัติคำขอ (APPROVED)' }).click()

  await expect(page.getByText('สถานะปัจจุบัน: อนุมัติแล้ว')).toBeVisible()
  await expect(page.getByText(/จึงปิดการแก้ไขผลการพิจารณาแล้ว/)).toBeVisible()

  await page.reload()
  await expect(page.getByText('สถานะปัจจุบัน: อนุมัติแล้ว')).toBeVisible()
  await expect(page.getByText('อนุมัติขึ้นทะเบียนพันธุ์พืชเรียบร้อยแล้ว').first()).toBeVisible()
})

test('ไม่อนุมัติคำขอ (REJECTED) พร้อมตรวจเหตุผลว่างและปิดการแก้ไขหลังตัดสิน', async ({ page }) => {
  await signIn(page, 'admin')
  await page.goto('/inspection/1001')

  await page.getByRole('button', { name: 'ไม่อนุมัติคำขอ (REJECTED)' }).click()
  await expect(page.getByText('กรุณาระบุเหตุผล/หมายเหตุ')).toBeVisible()

  await page.locator('#insp-remark').fill('ไม่ผ่านหลักเกณฑ์ DUS ตามข้อกำหนด')
  await page.getByRole('button', { name: 'ไม่อนุมัติคำขอ (REJECTED)' }).click()

  await expect(page.getByText('สถานะปัจจุบัน: ไม่อนุมัติ')).toBeVisible()
  await expect(page.getByText(/จึงปิดการแก้ไขผลการพิจารณาแล้ว/)).toBeVisible()

  await page.reload()
  await expect(page.getByText('สถานะปัจจุบัน: ไม่อนุมัติ')).toBeVisible()
  await expect(page.getByRole('button', { name: 'อนุมัติคำขอ (APPROVED)' })).toHaveCount(0)
})

test('วงจรชีวิตข้ามระบบ: ยื่นคำขอ → รับเรื่อง → ส่งแก้ไข → ส่งซ้ำ → อนุมัติ และกรณียกเลิก', async ({ page }) => {
  // 1) Farmer สร้างและยื่นคำขอใหม่
  await signIn(page, 'farmer')
  await page.goto('/application/new')
  await page.locator('#ap-name').fill('ประยูร ทำนาดี')
  await page.locator('#ap-cid').fill('1100500987654')
  await page.locator('#ap-phone').fill('089-111-2233')
  await page.locator('#ap-addr').fill('12 หมู่ 3 ต.เมือง อ.เมือง จ.ขอนแก่น')
  await page.getByRole('button', { name: 'ขั้นตอนถัดไป' }).click()

  await page.locator('#pv-crop').selectOption('ข้าว')
  await page.locator('#pv-th').fill('ข้าวข้ามระบบทดสอบ 69')
  await page.locator('#pv-loc').fill('แปลงทดลอง จ.ขอนแก่น')
  await page.locator('#pv-origin').fill('ทดสอบวงจรชีวิตข้ามระบบ')
  await page.locator('#pv-trait').fill('ลำต้นแข็งแรง เมล็ดหอม')
  await page.getByRole('button', { name: 'ขั้นตอนถัดไป' }).click()

  for (const [i, docType] of REQ_DOCS.entries()) {
    await page.locator('#doc-type').selectOption(docType)
    await page.locator('#doc-file').setInputFiles(fakePdf(`cross-${i + 1}.pdf`))
    await expect(page.getByRole('table').getByText(`cross-${i + 1}.pdf`)).toBeVisible()
  }
  await page.getByRole('button', { name: 'ขั้นตอนถัดไป' }).click()
  await page.getByRole('button', { name: 'ยื่นคำขอ', exact: true }).click()
  await page.getByRole('dialog').getByRole('button', { name: 'ยืนยันยื่นคำขอ' }).click()
  await expect(page).toHaveURL(/\/application\/(\d+)$/)
  const appId = page.url().match(/\/application\/(\d+)$/)[1]

  // 2) Admin รับเรื่องตรวจสอบและส่งกลับแก้ไข
  await switchUser(page, 'admin')
  await page.goto(`/inspection/${appId}`)
  await page.getByRole('button', { name: 'รับเรื่องเข้าสู่การตรวจสอบ' }).click()
  await expect(page.getByText('สถานะปัจจุบัน: กำลังตรวจสอบ')).toBeVisible()

  await page.locator('#insp-remark').fill('ขอแก้ไขชื่อพันธุ์ภาษาอังกฤษเพิ่มเติม')
  await page.getByRole('button', { name: 'ส่งกลับให้ผู้ยื่นแก้ไข (NEED_REVISION)' }).click()
  await expect(page.getByText('สถานะปัจจุบัน: ส่งกลับแก้ไข')).toBeVisible()

  // 3) Farmer แก้ไขและส่งคำขอซ้ำ (RESUBMITTED)
  await switchUser(page, 'farmer')
  await page.goto(`/application/${appId}/edit`)
  await expect(page.getByText(/คำขอนี้ถูกส่งกลับเพื่อแก้ไข/)).toBeVisible()
  await page.getByRole('button', { name: 'ขั้นตอนถัดไป' }).click()
  await page.locator('#pv-en').fill('Cross System Rice 69')
  await page.getByRole('button', { name: 'ขั้นตอนถัดไป' }).click()
  await page.getByRole('button', { name: 'ขั้นตอนถัดไป' }).click()
  await page.getByRole('button', { name: 'ส่งคำขอแก้ไข', exact: true }).click()
  await page.getByRole('dialog').getByRole('button', { name: 'ส่งคำขอแก้ไข' }).click()
  await expect(page.locator('.badge', { hasText: 'ยื่นแก้ไขแล้ว' }).first()).toBeVisible()

  // 4) Admin อนุมัติคำขอที่ส่งซ้ำ
  await switchUser(page, 'admin')
  await page.goto(`/inspection/${appId}`)
  await expect(page.getByText('สถานะปัจจุบัน: ยื่นแก้ไขแล้ว')).toBeVisible()
  await page.locator('#insp-remark').fill('แก้ไขครบถ้วน อนุมัติคำขอ')
  await page.getByRole('button', { name: 'อนุมัติคำขอ (APPROVED)' }).click()
  await expect(page.getByText('สถานะปัจจุบัน: อนุมัติแล้ว')).toBeVisible()

  // 5) Farmer เห็นสถานะอนุมัติแล้วในระบบยื่นคำขอ
  await switchUser(page, 'farmer')
  await page.goto(`/application/${appId}`)
  await expect(page.getByText('คำขอได้รับการอนุมัติแล้ว')).toBeVisible()

  // 6) กรณียกเลิกคำขอ: 1001 ถูกยกเลิกแล้วต้องหายจากคิวตรวจสอบ
  await page.goto('/application/1001')
  await page.getByRole('button', { name: 'ยกเลิกคำขอ' }).click()
  await page.getByRole('dialog').locator('#cancel-reason').fill('ยกเลิกเพื่อทดสอบข้ามระบบ')
  await page.getByRole('dialog').getByRole('button', { name: 'ยืนยันยกเลิกคำขอ' }).click()
  await expect(page.getByText('คำขอนี้ถูกยกเลิกแล้ว')).toBeVisible()

  await switchUser(page, 'admin')
  await page.goto('/inspection')
  await page.getByRole('button', { name: /คำขอในระบบทั้งหมด/ }).click()
  await expect(page.locator('tbody')).not.toContainText('PVP-2569-0001')
})
