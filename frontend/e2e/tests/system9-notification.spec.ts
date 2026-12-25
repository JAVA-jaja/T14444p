import { test, expect } from '@playwright/test'

const ACCOUNTS = {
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

test.describe('ระบบ 9: แจ้งเตือนและติดตามสถานะพันธุ์พืช', () => {
  test('TC-04 ตั้งค่าช่องทาง', async ({ page }) => {
    await loginAs(page, 'farmer')
    await page.goto('/notifications/settings')
    await expect(page.getByText('ตั้งค่าช่องทางแจ้งเตือน').first()).toBeVisible()
    const editableCheckbox = page.locator('table tbody tr').nth(3).locator('input[type="checkbox"]').nth(1)
    await expect(editableCheckbox).toBeEnabled()
    await editableCheckbox.click()
    await page.getByRole('button', { name: 'บันทึก' }).click()
    await page.reload()
    await expect(page.getByText('ตั้งค่าช่องทางแจ้งเตือน').first()).toBeVisible()
  })

  test('TC-05 ปิดประเภทสำคัญไม่ได้', async ({ page }) => {
    await loginAs(page, 'farmer')
    await page.goto('/notifications/settings')
    const criticalRow = page.locator('table tbody tr').first()
    await expect(criticalRow.getByText('ประเภทสำคัญปิดไม่ได้')).toBeVisible()
    await expect(criticalRow.locator('input[type="checkbox"]').first()).toBeDisabled()
    await expect(criticalRow.locator('input[type="checkbox"]').nth(1)).toBeDisabled()
  })

  test('TC-15 ตัวแปรเทมเพลตผิด', async ({ page }) => {
    await loginAs(page, 'admin')
    await page.goto('/notifications/templates')
    await expect(page.getByText('เทมเพลตอีเมล').first()).toBeVisible()
    const textarea = page.locator('textarea').first()
    await expect(textarea).toBeVisible()
    await textarea.fill('<p>ทดสอบ {{unknownVar}}</p>')
    await page.getByRole('button', { name: 'บันทึก' }).click()
    await expect(page.getByText(/ไม่รู้จัก|ไม่สำเร็จ/).first()).toBeVisible()
  })

  test('TC-16 ส่งซ้ำรายการล้มเหลว', async ({ page }) => {
    await loginAs(page, 'admin')
    await page.goto('/notifications/delivery-logs')
    await expect(page.getByText('สถานะการส่งอีเมล').first()).toBeVisible()
    const resendBtn = page.getByRole('button', { name: 'ส่งซ้ำ' }).first()
    await expect(resendBtn).toBeVisible()
    await resendBtn.click()
    const confirmBtn = page.getByRole('button', { name: 'ส่งซ้ำ' }).last()
    await confirmBtn.click()
  })
})
