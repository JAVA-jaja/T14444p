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

test.describe('queue', () => {
  test('ยังไม่เข้าสู่ระบบเข้า /inspection ต้องถูกส่งไป /login', async ({ page }) => {
    await page.goto('/inspection')
    await expect(page).toHaveURL(/\/login/)
  })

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
})

test.describe('review', () => {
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
})

test.describe('decision', () => {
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
})

test.describe('red', () => {
  test('RED คิวงานเริ่มต้น (WAITING) แสดงคำขอฉบับร่าง PVP-2569-0003', async ({ page }) => {
    await signIn(page, 'admin')
    await page.goto('/inspection')
    await expect(page.getByRole('heading', { name: 'คิวคำขอรอตรวจสอบและอนุมัติ' })).toBeVisible()
    // RED: deliberately expect DRAFT application PVP-2569-0003 to appear in WAITING queue.
    // RED: Error: expect(locator).toContainText(expected) failed
    // RED: Locator: locator('tbody')
    // RED: Expected substring: "PVP-2569-0003"
    // RED: Received string:    "PVP-2569-0001ข้าว ข้าวหอมปทุมทอง 69ขึ้นทะเบียนพันธุ์พืชใหม่สมชาย ใจดียังไม่มอบหมาย ยื่นคำขอแล้ว21 พ.ย. 2569 16:15 น.ตรวจสอบ / พิจารณา"
    // RED: Timeout: 2000ms
    await expect(page.locator('tbody')).toContainText('PVP-2569-0003', { timeout: 2000 })
  })
})
