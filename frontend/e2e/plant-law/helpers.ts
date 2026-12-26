import { expect, type Page } from '@playwright/test';

export type Role = 'Admin' | 'Verifier' | 'Farmer' | 'Public';

/** เปิดหน้า path แล้วเข้าสู่ระบบด้วยบัญชีทดสอบ โดยกดปุ่มบัญชีทดสอบบนหน้า login (ไม่มีรหัสผ่านในไฟล์ test) */
export async function loginAs(page: Page, role: Role, path: string) {
  await page.goto(path);
  const account = { Admin: '(Administrator)', Verifier: '(Verifier)', Farmer: '(Farmer)', Public: '(General Public)' }[role];
  await page.getByRole('group', { name: 'บัญชีทดสอบ 4 บทบาท' }).getByRole('button', { name: account }).click();
  await page.getByRole('button', { name: 'เข้าสู่ระบบ', exact: true }).click();
  await expect(page.getByRole('button', { name: /^เมนูผู้ใช้/ })).toBeVisible();
}

/** กดเมนูด้านซ้ายของระบบที่เปิดอยู่ */
export async function openMenu(page: Page, label: string) {
  const link = page.locator('#sidebar .subnav.is-current').getByRole('link', { name: label, exact: true });
  await link.click();
  await expect(link).toHaveAttribute('aria-current', 'page');
}

export const button = (page: Page, name: string) => page.getByRole('main').getByRole('button', { name, exact: true });
export const heading = (page: Page, name: string) => page.getByRole('main').getByRole('heading', { name, exact: true });
export const row = (page: Page, text: string) => page.getByRole('main').getByRole('row').filter({ hasText: text });
/** ข้อความแจ้งผลล่าสุดที่มุมจอ */
export const toast = (page: Page) => page.locator('.toast').last();
/** ชื่อที่ไม่ซ้ำกับรอบก่อน */
export const unique = (name: string) => `${name} ${Date.now()}`;

/** กดปุ่มยืนยันในกล่องยืนยัน */
export async function confirm(page: Page, okLabel: string) {
  await page.getByRole('dialog').getByRole('button', { name: okLabel, exact: true }).click();
}

/* ---------- ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม ---------- */
export const verdict = (page: Page) => page.locator('#h-verdict');

export async function pick(page: Page, plant: string, activity: string) {
  await page.getByRole('radio', { name: plant, exact: true }).check();
  await page.getByRole('radio', { name: activity, exact: true }).check();
  await button(page, 'ถัดไป').click();
}
export async function pickCountry(page: Page, name: string) {
  await page.getByRole('combobox', { name: 'ประเทศปลายทาง' }).fill(name);
  await page.getByRole('option', { name }).first().click();
}
/** ตรวจสอบจนเห็นผล (ถ้าระบบถามพันธุ์พืช ให้ตรวจต่อโดยไม่ระบุพันธุ์) */
export async function check(page: Page, plant: string, activity: string) {
  await pick(page, plant, activity);
  const next = button(page, 'ตรวจสอบข้อกำหนด');
  await expect(next.or(verdict(page))).toBeVisible();
  if (await next.isVisible()) await next.click();
  await expect(verdict(page)).toBeVisible();
}
export async function saveCheck(page: Page, plant: string, activity: string) {
  await check(page, plant, activity);
  await button(page, 'บันทึกผลการตรวจสอบ').click();
  await expect(page.getByRole('link', { name: 'บันทึกแล้ว · ดูในประวัติ' })).toBeVisible();
}

/** เพิ่มข้อกำหนดใหม่ (ร่างฉบับที่ 1) จากหน้าจัดการข้อกำหนด แล้วคืนรหัส เช่น PR-015 */
export async function addRequirement(page: Page, title: string, effectiveFrom = '') {
  await page.getByRole('main').getByRole('link', { name: 'เพิ่มข้อกำหนด' }).click();
  await expect(heading(page, 'เพิ่มข้อกำหนด')).toBeVisible();
  await page.getByRole('textbox', { name: 'ชื่อข้อกำหนด' }).fill(title);
  await page.getByRole('combobox', { name: 'ผลด้านการขออนุญาต' }).selectOption({ label: 'ต้องขออนุญาต' });
  await page.getByRole('textbox', { name: 'รายละเอียดเงื่อนไข' }).fill('ต้องขออนุญาตก่อนดำเนินการ (ทดสอบ)');
  if (effectiveFrom) await page.getByRole('textbox', { name: 'วันที่มีผลบังคับใช้' }).fill(effectiveFrom);
  await button(page, 'เพิ่มข้อกำหนด').click();
  // ระบบพาไปหน้ากำหนดพืชและกิจกรรม โดยเลือกข้อกำหนดที่เพิ่งเพิ่มไว้ให้
  const selected = page.getByRole('combobox', { name: 'ข้อกำหนด' }).locator('option:checked');
  await expect(selected).toContainText(title);
  return (await selected.innerText()).match(/PR-\d+/)![0];
}
export async function chooseRequirement(page: Page, title: string) {
  const list = page.getByRole('combobox', { name: 'ข้อกำหนด' });
  const option = list.locator('option', { hasText: title });
  await expect(option).toHaveCount(1);
  await list.selectOption(await option.getAttribute('value'));
}

/** เพิ่มพืชและกิจกรรม 1 รายการแล้วบันทึก */
export async function addPlant(page: Page, plant: string, activity: string) {
  await button(page, 'เพิ่มชนิดพืช').click();
  await page.getByRole('combobox', { name: 'ชนิดพืช' }).selectOption({ label: plant });
  await page.getByRole('checkbox', { name: activity }).check();
  await button(page, 'บันทึกความสัมพันธ์').click();
}

/* ---------- ระบบคลังกฎหมายและมาตรฐาน ---------- */
export const chooseLaw = (page: Page, field: string, label: string) =>
  page.getByRole('main').getByRole('combobox', { name: field }).selectOption({ label });

/** เพิ่มกฎหมายใหม่จากหน้าจัดการข้อมูลกฎหมาย */
export async function addLaw(page: Page, name: string) {
  await page.getByRole('link', { name: 'เพิ่มกฎหมายใหม่' }).click();
  await expect(heading(page, 'เพิ่มกฎหมายใหม่')).toBeVisible(); // รอฟอร์มเปิดก่อน เพราะหน้ารายการมีช่องชื่อกฎหมายเหมือนกัน
  await page.getByRole('textbox', { name: 'ชื่อกฎหมาย' }).fill(name);
  await page.getByRole('combobox', { name: 'ประเภทกฎหมาย' }).selectOption('ประกาศ');
  await page.getByRole('combobox', { name: 'สถานะทางกฎหมาย' }).selectOption('ใช้บังคับ');
  await page.getByRole('textbox', { name: 'แหล่งที่มา' }).fill('ราชกิจจานุเบกษา (ทดสอบ)');
  await button(page, 'เพิ่มกฎหมาย').click();
  await expect(toast(page)).toContainText('เพิ่มกฎหมายแล้ว');
}

/** ใส่วันที่และเนื้อหาให้ฉบับที่ 1 ของกฎหมาย */
export async function fillContent(page: Page, law: string) {
  await openMenu(page, 'จัดการเนื้อหากฎหมาย');
  await chooseLaw(page, 'เลือกกฎหมาย', law);
  await page.getByRole('textbox', { name: 'วันที่ประกาศ' }).fill('2026-11-01');
  await page.getByRole('textbox', { name: 'วันที่มีผลใช้บังคับ' }).fill('2026-12-01');
  await page.getByRole('textbox', { name: 'ข้อความกฎหมาย' }).fill('มาตรา 1 ชื่อประกาศฉบับทดสอบ\n\nมาตรา 2 วันใช้บังคับของประกาศฉบับทดสอบ');
  await button(page, 'บันทึกเนื้อหา').click();
  await confirm(page, 'ยืนยันและบันทึก');
}
