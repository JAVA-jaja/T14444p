import { test, expect } from '@playwright/test';

const BASE_URL = process.env.BASE_URL || 'http://localhost:5173';

test.describe('System 8: Certificate and Renewal E2E', () => {
  test('TC-01 ตรวจสอบสถานะใบรับรองสาธารณะทั้งเลขที่ถูกต้องและไม่พบในระบบ', async ({ page }) => {
    await page.goto(`${BASE_URL}/verify`);

    const input = page.locator('input[placeholder*="CERT"], input[type="search"], input[type="text"]').first();
    await input.fill('CERT-2569-00124');
    await page.getByRole('button', { name: 'ตรวจสอบ', exact: true }).click();

    await expect(page.getByText('CERT-555555555555').first()).toBeVisible({ timeout: 10000 });
    await expect(page.getByText(/ใช้งานได้ปกติ/).first()).toBeVisible();

    // ทดสอบเลขที่ไม่มีในระบบ
    await input.fill('CERT-9999-99999');
    await page.getByRole('button', { name: 'ตรวจสอบ', exact: true }).click();
    await expect(page.getByText(/ไม่พบข้อมูลใบรับรอง/)).toBeVisible({ timeout: 10000 });
  });

  test('TC-02 เกษตรกรเข้าสู่ระบบและดูคลังใบรับรองของฉัน', async ({ page }) => {
    await page.goto(`${BASE_URL}/login`);

    await page.locator('input:not([type="checkbox"]):not([type="password"]):visible').first().fill('farmer@t14.test');
    await page.locator('input[type="password"]:visible').first().fill('FarmerT14!2026');
    await page.getByRole('button', { name: 'เข้าสู่ระบบ', exact: true }).click();

    await page.waitForURL((url) => !url.pathname.includes('/login'), { timeout: 10000 });

    await page.goto(`${BASE_URL}/my-certificates`);
    await expect(page.getByText('คลังใบรับรองของฉัน').first()).toBeVisible({ timeout: 10000 });
    await expect(page.getByText('CERT-2569-00124').first()).toBeVisible();
  });
});
