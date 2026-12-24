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
