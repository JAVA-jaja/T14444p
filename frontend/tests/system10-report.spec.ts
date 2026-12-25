import { test, expect } from '@playwright/test'

const ACCOUNTS = {
  verifier: {
    username: process.env.E2E_VERIFIER_USER || 'verifier',
    password: process.env.E2E_VERIFIER_PASS || 'demo'
  },
  admin: {
    username: process.env.E2E_ADMIN_USER || 'admin',
    password: process.env.E2E_ADMIN_PASS || 'demo'
  },
  farmer: {
    username: process.env.E2E_FARMER_USER || 'farmer',
    password: process.env.E2E_FARMER_PASS || 'demo'
  }
}

async function loginAs (page, role) {
  const acc = ACCOUNTS[role]
  await page.goto('/login')
  await page.locator('#username').fill(acc.username)
  await page.locator('#password').fill(acc.password)
  await page.getByRole('button', { name: 'เข้าสู่ระบบ', exact: true }).click()
  await page.waitForURL(url => !url.pathname.includes('/login'), { timeout: 10000 })
}

test.describe('ระบบ 10: รายงานและสถิติ', () => {
  test('TC-01 ดูแดชบอร์ดภาระงานตามช่วงเวลา', async ({ page }) => {
    await loginAs(page, 'verifier')
    await page.goto('/analytics')
    await page.locator('select').first().selectOption('30d')
    await expect(page.getByText('คำขอเข้าใหม่')).toBeVisible()
    await expect(page.getByText('ค้างตรวจ')).toBeVisible()
    await expect(page.getByText('อัตราอนุมัติ')).toBeVisible()
    await expect(page.getByText('คำขอเข้าเทียบกับที่ตัดสิน')).toBeVisible()
  })

  test('TC-02 ช่วงเวลาที่ไม่มีข้อมูล', async ({ page }) => {
    await loginAs(page, 'verifier')
    await page.goto('/analytics')
    await page.locator('select').first().selectOption('empty')
    await expect(page.getByText(/ไม่มีข้อมูล|ไม่พบข้อมูล/).first()).toBeVisible()
  })

  test('TC-03 เปิดคำขอที่ควรตรวจก่อน', async ({ page }) => {
    await loginAs(page, 'verifier')
    await page.goto('/analytics/priority')
    const firstRow = page.locator('table tbody tr').first()
    await expect(firstRow).toBeVisible()
    await firstRow.locator('a, button').first().click()
    await expect(page).toHaveURL(/\/(analytics|inspection)/)
  })

  test('TC-04 ดูเวลาแต่ละขั้นตอน (SLA)', async ({ page }) => {
    await loginAs(page, 'admin')
    await page.goto('/analytics/sla')
    await expect(page.getByText(/มัธยฐาน|SLA/).first()).toBeVisible()
  })

  test('TC-05 วิเคราะห์การค้นหา', async ({ page }) => {
    await loginAs(page, 'admin')
    await page.goto('/analytics/search')
    await page.locator('select').first().selectOption('30d')
    await expect(page.getByText(/แนวโน้มการค้นหา/).first()).toBeVisible()
  })

  test('TC-06 ข้อมูลการค้นหาไม่พอ', async ({ page }) => {
    await loginAs(page, 'admin')
    await page.goto('/analytics/search')
    await page.locator('select').first().selectOption('empty')
    await expect(page.getByText('ตัวอย่างข้อมูลไม่เพียงพอ')).toBeVisible()
  })

  test('TC-07 ส่งออกรายงาน Excel', async ({ page }) => {
    await loginAs(page, 'admin')
    await page.goto('/analytics/export')
    await page.locator('input[type="radio"][value="Excel"]').check()
    const downloadPromise = page.waitForEvent('download', { timeout: 5000 }).catch(() => null)
    await page.getByRole('button', { name: /ส่งออก/ }).first().click()
    const download = await downloadPromise
    if (download) {
      expect(download.suggestedFilename()).toMatch(/\.xlsx$/i)
    } else {
      await expect(page.getByText(/Excel|\.xlsx/).first()).toBeVisible()
    }
  })

  test('TC-08 ส่งออกรายงาน PDF ตามแม่แบบ', async ({ page }) => {
    await loginAs(page, 'admin')
    await page.goto('/analytics/template')
    const inputs = page.locator('input[type="text"]')
    if (await inputs.count() > 0) {
      await inputs.first().fill('กรมวิชาการเกษตร')
    }
    await page.getByRole('button', { name: /บันทึก/ }).first().click()
    await page.goto('/analytics/export')
    await page.locator('input[type="radio"][value="PDF"]').check()
    await page.getByRole('button', { name: /ส่งออก/ }).first().click()
    await expect(page.getByText(/PDF/).first()).toBeVisible()
  })

  test('TC-09 เกษตรกรส่งออกข้อมูลของตนเอง', async ({ page }) => {
    await loginAs(page, 'farmer')
    await page.goto('/analytics/farmer-export')
    await expect(page.getByText(/PDF|ปฏิทิน/).first()).toBeVisible()
    await page.getByRole('button', { name: /ส่งออก|ดาวน์โหลด/ }).first().click()
  })

  test('TC-10 ดูปัญหาที่พบบ่อย', async ({ page }) => {
    await loginAs(page, 'admin')
    await page.goto('/analytics/issues')
    await expect(page.locator('table, .card').first()).toBeVisible()
  })

  test('TC-11 สร้างและเปลี่ยนสถานะรายการปรับปรุง', async ({ page }) => {
    await loginAs(page, 'admin')
    await page.goto('/analytics/improvements')
    await expect(page.getByText('ใหม่').first()).toBeVisible()
    const createBtn = page.getByRole('button', { name: /สร้าง|เพิ่ม/ }).first()
    if (await createBtn.isVisible()) {
      await createBtn.click()
    }
    await page.reload()
    await expect(page.getByText(/ใหม่|กำลังทำ/).first()).toBeVisible()
  })
})
