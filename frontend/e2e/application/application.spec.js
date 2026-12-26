import { test, expect, signIn } from '../fixtures/app.js'

const REQ_DOCS = [
  'แบบคำขอรับรอง/ขึ้นทะเบียน (พ.พ. 1)',
  'สำเนาบัตรประจำตัวประชาชนผู้ยื่นคำขอ',
  'เอกสารแสดงลักษณะประจำพันธุ์ (DUS / ภาพถ่ายพันธุ์พืช)'
]

async function fillStep1 (page, citizenId = '1100500987654') {
  await page.locator('#ap-name').fill('ประยูร ทำนาดี')
  await page.locator('#ap-cid').fill(citizenId)
  await page.locator('#ap-phone').fill('089-111-2233')
  await page.locator('#ap-addr').fill('12 หมู่ 3 ต.เมือง อ.เมือง จ.ขอนแก่น 40000')
}

async function fillStep2 (page, varietyTH = 'ข้าวหอมมะลิทดสอบ E2E') {
  await page.locator('#pv-crop').selectOption('ข้าว')
  await page.locator('#pv-th').fill(varietyTH)
  await page.locator('#pv-en').fill('Hom Mali E2E')
  await page.locator('#pv-loc').fill('แปลงทดลอง อ.เมือง จ.ขอนแก่น')
  await page.locator('#pv-origin').fill('คัดเลือกสายพันธุ์บริสุทธิ์เพื่อทดสอบ E2E')
  await page.locator('#pv-trait').fill('ทรงกอตั้งตรง ลำต้นสูง 105 ซม. อายุเก็บเกี่ยว 115 วัน')
}

function fakePdf (name) {
  return { name, mimeType: 'application/pdf', buffer: Buffer.from(`%PDF-1.4 ${name}`) }
}

test.describe('list', () => {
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
})

test.describe('submit', () => {
  test.beforeEach(async ({ page }) => {
    await signIn(page, 'farmer')
    await page.goto('/application/new')
    await expect(page.getByRole('heading', { name: 'ยื่นคำขอรับรองและขึ้นทะเบียนใหม่' })).toBeVisible()
  })

  test('ตรวจสอบข้อมูลไม่ครบในขั้นที่ 1 และเลขบัตรประชาชนไม่ครบ 13 หลัก', async ({ page }) => {
    await page.getByRole('button', { name: 'ขั้นตอนถัดไป' }).click()
    await expect(page.getByText('กรุณากรอกเลขบัตรประจำตัวประชาชน 13 หลัก').first()).toBeVisible()

    await page.getByRole('button', { name: 'บันทึกแบบร่าง' }).click()
    await expect(page.getByText('กรุณากรอกเลขบัตรประจำตัวประชาชน 13 หลัก').first()).toBeVisible()

    await fillStep1(page, '12345')
    await page.getByRole('button', { name: 'ขั้นตอนถัดไป' }).click()
    await expect(page.getByText('กรุณากรอกเลขบัตรประจำตัวประชาชน 13 หลัก').first()).toBeVisible()
    await expect(page.locator('#pv-crop')).toHaveCount(0)
  })

  test('ตรวจสอบข้อมูลไม่ครบในขั้นที่ 2 และย้อนกลับขั้นตอนได้', async ({ page }) => {
    await fillStep1(page)
    await page.getByRole('button', { name: 'ขั้นตอนถัดไป' }).click()
    await expect(page.locator('#pv-crop')).toBeVisible()

    await page.getByRole('button', { name: 'ขั้นตอนถัดไป' }).click()
    await expect(page.getByText('กรุณาเลือกชนิดพืช').first()).toBeVisible()
    await expect(page.locator('#doc-type')).toHaveCount(0)

    await page.getByRole('button', { name: 'ขั้นตอนก่อนหน้า' }).click()
    await expect(page.locator('#ap-cid')).toHaveValue('1100500987654')
  })

  test('บันทึกแบบร่าง (DRAFT) และคงอยู่หลังโหลดหน้าใหม่', async ({ page }) => {
    await fillStep1(page)
    await page.getByRole('button', { name: 'ขั้นตอนถัดไป' }).click()
    await fillStep2(page, 'ข้าวดราฟต์ทดสอบ 69')

    await page.getByRole('button', { name: 'บันทึกแบบร่าง' }).click()
    await expect(page).toHaveURL(/\/application\/\d+$/)
    await expect(page.getByText('ข้าวดราฟต์ทดสอบ 69').first()).toBeVisible()
    await expect(page.locator('.badge', { hasText: 'แบบร่าง' }).first()).toBeVisible()

    await page.reload()
    await expect(page.getByText('ข้าวดราฟต์ทดสอบ 69').first()).toBeVisible()
    await expect(page.locator('.badge', { hasText: 'แบบร่าง' }).first()).toBeVisible()
  })

  test('ไม่แนบเอกสารที่จำเป็นครบ 3 รายการต้องยื่นคำขอไม่ได้', async ({ page }) => {
    await fillStep1(page)
    await page.getByRole('button', { name: 'ขั้นตอนถัดไป' }).click()
    await fillStep2(page, 'ข้าวเอกสารไม่ครบ')
    await page.getByRole('button', { name: 'ขั้นตอนถัดไป' }).click()

    await page.locator('#doc-type').selectOption(REQ_DOCS[0])
    await page.locator('#doc-file').setInputFiles(fakePdf('form1.pdf'))
    await expect(page.getByRole('table').getByText('form1.pdf')).toBeVisible()

    await page.getByRole('button', { name: 'ขั้นตอนถัดไป' }).click()
    await page.getByRole('button', { name: 'ยื่นคำขอ', exact: true }).click()

    await expect(page.getByText(/กรุณาแนบเอกสารที่จำเป็นให้ครบถ้วน/)).toBeVisible()
    await expect(page.locator('#doc-type')).toBeVisible()
  })

  test('ยื่นคำขอ 4 ขั้นตอนครบถ้วนพร้อมแนบเอกสาร ลบไฟล์ และยืนยันส่ง (SUBMITTED)', async ({ page }) => {
    await fillStep1(page)
    await page.getByRole('button', { name: 'ขั้นตอนถัดไป' }).click()
    await fillStep2(page, 'ข้าวหอมมะลิสมบูรณ์ 69')
    await page.getByRole('button', { name: 'ขั้นตอนถัดไป' }).click()

    for (const [i, docType] of REQ_DOCS.entries()) {
      await page.locator('#doc-type').selectOption(docType)
      await page.locator('#doc-file').setInputFiles(fakePdf(`doc-${i + 1}.pdf`))
      await expect(page.getByRole('table').getByText(`doc-${i + 1}.pdf`)).toBeVisible()
    }

    await page.locator('#doc-type').selectOption('หนังสือรับรองแหล่งที่มา/หนังสือยินยอม (ถ้ามี)')
    await page.locator('#doc-file').setInputFiles(fakePdf('extra.pdf'))
    await expect(page.getByRole('table').getByText('extra.pdf')).toBeVisible()
    await page.getByRole('row').filter({ hasText: 'extra.pdf' }).getByRole('button', { name: 'ลบ' }).click()
    await expect(page.getByRole('table').getByText('extra.pdf')).toHaveCount(0)

    await page.getByRole('button', { name: 'ขั้นตอนถัดไป' }).click()
    await expect(page.getByText('ข้าวหอมมะลิสมบูรณ์ 69').first()).toBeVisible()
    await page.getByRole('button', { name: 'ยื่นคำขอ', exact: true }).click()

    const dialog = page.getByRole('dialog')
    await expect(dialog).toBeVisible()
    await dialog.getByRole('button', { name: 'ยืนยันยื่นคำขอ' }).click()

    await expect(page).toHaveURL(/\/application\/\d+$/)
    await expect(page.locator('.badge', { hasText: 'ยื่นคำขอแล้ว' }).first()).toBeVisible()
    await expect(page.getByRole('table').getByText('doc-1.pdf')).toBeVisible()

    await page.reload()
    await expect(page.getByText('ข้าวหอมมะลิสมบูรณ์ 69').first()).toBeVisible()
    await expect(page.locator('.badge', { hasText: 'ยื่นคำขอแล้ว' }).first()).toBeVisible()
  })
})

test.describe('manage', () => {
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

    const rejectedRow = page.getByRole('row').filter({ hasText: 'ภาพถ่ายผลและใบ_ไม่ชัด.jpg' })
    await expect(rejectedRow).toBeVisible()
    await page.locator('#doc-type').selectOption('สำเนาบัตรประจำตัวประชาชนผู้ยื่นคำขอ')
    await page.locator('#doc-file').setInputFiles(fakePdf('id-card-fixed.pdf'))
    await expect(page.getByRole('table').getByText('id-card-fixed.pdf')).toBeVisible()

    await page.getByRole('button', { name: 'ขั้นตอนถัดไป' }).click()
    await page.getByRole('button', { name: 'ส่งคำขอแก้ไข', exact: true }).click()
    await expect(page.getByText(/ยังมีเอกสารที่ไม่ผ่านการตรวจสอบ/).first()).toBeVisible()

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
})

test.describe('red', () => {
  test('RED หน้ารายการคำขอเริ่มต้นแสดง 99 รายการ', async ({ page }) => {
    await signIn(page, 'farmer')
    await page.goto('/application')
    await expect(page.getByRole('heading', { name: 'รายการคำขอรับรองและขึ้นทะเบียน' })).toBeVisible()
    // RED: deliberately expect 99 rows instead of the 4 seeded demo applications.
    // RED: Error: expect(locator).toHaveCount(expected) failed
    // RED: Locator:  locator('tbody tr')
    // RED: Expected: 99
    // RED: Received: 4
    // RED: Timeout:  2000ms
    await expect(page.locator('tbody tr')).toHaveCount(99, { timeout: 2000 })
  })
})
