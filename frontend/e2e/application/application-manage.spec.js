import { test, expect, signIn } from '../fixtures/app.js'

const REQ_DOCS = [
  'แบบคำขอรับรอง/ขึ้นทะเบียน (พ.พ. 1)',
  'สำเนาบัตรประจำตัวประชาชนผู้ยื่นคำขอ',
  'เอกสารแสดงลักษณะประจำพันธุ์ (DUS / ภาพถ่ายพันธุ์พืช)'
]

function fakePdf (name) {
  return { name, mimeType: 'application/pdf', buffer: Buffer.from(`%PDF-1.4 ${name}`) }
}

test('แก้ไขคำขอแบบร่าง (DRAFT) แล้วส่งคำขอเป็น SUBMITTED', async ({ page }) => {
  await signIn(page, 'farmer')
  await page.goto('/application/1003/edit')
  await expect(page.getByRole('heading', { name: /แก้ไขคำขอ PVP-2569-0003/ })).toBeVisible()

  await page.getByRole('button', { name: 'ขั้นตอนถัดไป' }).click()
  await page.locator('#pv-th').fill('ข้าวโพดหวานสีม่วง 69 (แก้ไขแล้ว)')
  await page.getByRole('button', { name: 'ขั้นตอนถัดไป' }).click()

  for (const [i, docType] of REQ_DOCS.entries()) {
    await page.locator('#doc-type').selectOption(docType)
    await page.locator('#doc-file').setInputFiles(fakePdf(`draft-doc-${i + 1}.pdf`))
    await expect(page.getByRole('table').getByText(`draft-doc-${i + 1}.pdf`)).toBeVisible()
  }

  await page.getByRole('button', { name: 'ขั้นตอนถัดไป' }).click()
  await page.getByRole('button', { name: 'ยื่นคำขอ', exact: true }).click()
  await page.getByRole('dialog').getByRole('button', { name: 'ยืนยันยื่นคำขอ' }).click()

  await expect(page).toHaveURL(/\/application\/1003$/)
  await expect(page.getByText('ข้าวโพดหวานสีม่วง 69 (แก้ไขแล้ว)').first()).toBeVisible()
  await expect(page.locator('.badge', { hasText: 'ยื่นคำขอแล้ว' }).first()).toBeVisible()

  await page.reload()
  await expect(page.locator('.badge', { hasText: 'ยื่นคำขอแล้ว' }).first()).toBeVisible()
})

test('แก้ไขคำขอที่ถูกส่งกลับ (NEED_REVISION) อัปโหลดไฟล์ทับ และส่งซ้ำเป็น RESUBMITTED', async ({ page }) => {
  await signIn(page, 'farmer')
  await page.goto('/application/1002/edit')
  await expect(page.getByText(/คำขอนี้ถูกส่งกลับเพื่อแก้ไข/)).toBeVisible()

  await page.getByRole('button', { name: 'ขั้นตอนถัดไป' }).click()
  await page.getByRole('button', { name: 'ขั้นตอนถัดไป' }).click()

  // หากยังมีไฟล์ REJECTED อยู่ ต้องไม่สามารถส่งคำขอซ้ำได้
  const rejectedRow = page.getByRole('row').filter({ hasText: 'ภาพถ่ายผลและใบ_ไม่ชัด.jpg' })
  await expect(rejectedRow).toBeVisible()
  await page.locator('#doc-type').selectOption('สำเนาบัตรประจำตัวประชาชนผู้ยื่นคำขอ')
  await page.locator('#doc-file').setInputFiles(fakePdf('id-card-fixed.pdf'))
  await expect(page.getByRole('table').getByText('id-card-fixed.pdf')).toBeVisible()

  await page.getByRole('button', { name: 'ขั้นตอนถัดไป' }).click()
  await page.getByRole('button', { name: 'ส่งคำขอแก้ไข', exact: true }).click()
  await expect(page.getByText(/ยังมีเอกสารที่ไม่ผ่านการตรวจสอบ/).first()).toBeVisible()

  // อัปโหลดไฟล์ใหม่ทับไฟล์ REJECTED เดิม
  await rejectedRow.getByRole('button', { name: 'อัปโหลดทับ' }).click()
  await page.getByTestId('replace-doc-file').setInputFiles(fakePdf('durian-hd-fixed.pdf'))
  await expect(page.getByRole('table').getByText('durian-hd-fixed.pdf')).toBeVisible()
  await expect(page.getByRole('table').getByText('ภาพถ่ายผลและใบ_ไม่ชัด.jpg')).toHaveCount(0)

  await page.getByRole('button', { name: 'ขั้นตอนถัดไป' }).click()
  await page.getByRole('button', { name: 'ส่งคำขอแก้ไข', exact: true }).click()
  await page.getByRole('dialog').getByRole('button', { name: 'ส่งคำขอแก้ไข' }).click()

  await expect(page).toHaveURL(/\/application\/1002$/)
  await expect(page.locator('.badge', { hasText: 'ยื่นแก้ไขแล้ว' }).first()).toBeVisible()

  await page.reload()
  await expect(page.locator('.badge', { hasText: 'ยื่นแก้ไขแล้ว' }).first()).toBeVisible()
  await expect(page.getByRole('table').getByText('durian-hd-fixed.pdf')).toBeVisible()
})

test('ป้องกันการแก้ไขคำขอที่อนุมัติแล้ว (/application/1004/edit)', async ({ page }) => {
  await signIn(page, 'farmer')
  await page.goto('/application/1004/edit')
  await expect(page.getByText('ไม่สามารถแก้ไขคำขอได้')).toBeVisible()
  await expect(page.getByText('คำขอนี้ไม่อยู่ในสถานะที่สามารถแก้ไขได้')).toBeVisible()
})

test('ยกเลิกคำขอพร้อมตรวจเหตุผลว่าง และแสดงสถานะ CANCELLED หลังโหลดหน้าใหม่', async ({ page }) => {
  await signIn(page, 'farmer')
  await page.goto('/application/1001')
  await expect(page.locator('.badge', { hasText: 'ยื่นคำขอแล้ว' }).first()).toBeVisible()

  await page.getByRole('button', { name: 'ยกเลิกคำขอ' }).click()
  const dialog = page.getByRole('dialog')
  await expect(dialog).toBeVisible()

  await dialog.getByRole('button', { name: 'ยืนยันยกเลิกคำขอ' }).click()
  await expect(dialog.getByText('กรุณาระบุเหตุผลการยกเลิกคำขอ')).toBeVisible()

  await dialog.locator('#cancel-reason').fill('ยื่นข้อมูลซ้ำซ้อน ขอยกเลิกเพื่อแก้ไขใหม่')
  await dialog.getByRole('button', { name: 'ยืนยันยกเลิกคำขอ' }).click()

  await expect(page.getByText('คำขอนี้ถูกยกเลิกแล้ว')).toBeVisible()
  await expect(page.getByText('ยื่นข้อมูลซ้ำซ้อน ขอยกเลิกเพื่อแก้ไขใหม่').first()).toBeVisible()

  await page.reload()
  await expect(page.getByText('คำขอนี้ถูกยกเลิกแล้ว')).toBeVisible()
  await expect(page.getByRole('button', { name: 'ยกเลิกคำขอ' })).toHaveCount(0)
})
