import { test, expect } from '@playwright/test';

const BASE_URL = process.env.BASE_URL || 'http://localhost:5173';

test.describe('System 4: Plant Variety Registry E2E', () => {
  test('Public can sign in, search, filter, and view plant variety details', async ({ page }) => {
    await page.goto(`${BASE_URL}/login`);
    await page.locator('input:not([type="checkbox"]):not([type="password"]):visible').first().fill('public@t14.test');
    await page.locator('input[type="password"]:visible').first().fill('PublicT14!2026');
    await page.getByRole('button', { name: 'เข้าสู่ระบบ', exact: true }).click();
    await page.waitForURL((url) => !url.pathname.includes('/login'), { timeout: 10000 });

    await page.goto(`${BASE_URL}/plants`, { waitUntil: 'domcontentloaded' });

    // ตรวจว่ามีรายการพันธุ์พืชแสดงผล
    await expect(page.getByText('ข้าวหอมมะลิ 105').first()).toBeVisible({ timeout: 10000 });

    // ค้นหาด้วยชื่อพันธุ์พืช
    const searchInput = page.locator('input[type="search"], input[placeholder*="ค้นหา"]').first();
    await searchInput.fill('ข้าวหอมมะลิ 105');
    await searchInput.press('Enter');

    await expect(page.getByText('ข้าวหอมมะลิ 105').first()).toBeVisible();

    // กดดูรายละเอียด
    await page.getByText('ดูรายละเอียด').first().click();
    await expect(page).toHaveURL(/\/plants\/.+/);
    await expect(page.getByText('ข้าวหอมมะลิ 105').first()).toBeVisible();
  });

  test('Verifier can sign in and access plant management page', async ({ page }) => {
    await page.goto(`${BASE_URL}/login`);

    await page.locator('input:not([type="checkbox"]):not([type="password"]):visible').first().fill('verifier@t14.test');
    await page.locator('input[type="password"]:visible').first().fill('VerifierT14!2026');
    await page.getByRole('button', { name: 'เข้าสู่ระบบ', exact: true }).click();

    await page.waitForURL((url) => !url.pathname.includes('/login'), { timeout: 10000 });

    await page.goto(`${BASE_URL}/admin/plants`, { waitUntil: 'domcontentloaded' });
    await expect(page.getByRole('button', { name: /เพิ่มพันธุ์พืชใหม่/i })).toBeVisible({ timeout: 10000 });
  });
});
