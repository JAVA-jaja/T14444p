import { test, expect } from '@playwright/test';
import {
  addPlant,
  addRequirement,
  button,
  check,
  chooseRequirement,
  confirm,
  heading,
  loginAs,
  openMenu,
  pick,
  pickCountry,
  row,
  saveCheck,
  toast,
  unique,
  verdict,
} from './helpers';

// ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม · 1 ไฟล์ต่อ 1 ระบบย่อย แยก test.describe ตาม use case

test.describe('U1: เลือกชนิดพืชและกิจกรรมที่ต้องการตรวจสอบ', () => {
  // Scenario: เกษตรกรเลือกพืชและกิจกรรมที่จะตรวจสอบ
  // ขั้นตอน: เข้าสู่ระบบเป็นเกษตรกร → เปิดหน้าตรวจสอบข้อกำหนด → เลือกข้าวและส่งออก → กดถัดไป
  // ใช้ค่า: ข้าว, ส่งออก
  // ต้องเห็น: ขั้นระบุข้อมูลเพิ่มเติม แสดงพืช "ข้าว" ที่เลือก และช่องประเทศปลายทาง
  test('เลือกพืชและกิจกรรมแล้วไปขั้นตอนถัดไปได้', async ({ page }) => {
    await loginAs(page, 'Farmer', '/plant/check');
    await pick(page, 'ข้าว', 'ส่งออก');
    await expect(page.getByRole('combobox', { name: 'ประเทศปลายทาง' })).toBeVisible();
    // RED: Expected substring: "ชนิดพืชข้าว (ผิด)"  Received string: "ชนิดพืชข้าวกิจกรรมส่งออก"
    await expect(page.locator('dl.kv')).toContainText('ชนิดพืชข้าว');
  });

  // Scenario: เกษตรกรกดถัดไปโดยยังไม่เลือกอะไร
  // ขั้นตอน: เข้าสู่ระบบเป็นเกษตรกร → เปิดหน้าตรวจสอบข้อกำหนด → กดถัดไปทันที
  // ใช้ค่า: ไม่เลือกค่าใด
  // ต้องเห็น: ข้อความ "กรุณาเลือกชนิดพืช" และ "กรุณาเลือกกิจกรรม" และยังอยู่ขั้นตอนเดิม
  test('ไม่เลือกพืชและกิจกรรม ระบบแจ้งเตือน', async ({ page }) => {
    await loginAs(page, 'Farmer', '/plant/check');
    await button(page, 'ถัดไป').click();
    await expect(page.getByText('กรุณาเลือกชนิดพืช', { exact: true })).toBeVisible();
    await expect(page.getByText('กรุณาเลือกกิจกรรม', { exact: true })).toBeVisible();
  });
});

test.describe('U2: ระบุข้อมูลเพิ่มเติมสำหรับการตรวจสอบ', () => {
  // Scenario: เกษตรกรส่งออกทุเรียนและระบุประเทศปลายทาง
  // ขั้นตอน: เข้าสู่ระบบเป็นเกษตรกร → เลือกทุเรียนและส่งออก → กดถัดไป → เลือกประเทศจีน → กดตรวจสอบข้อกำหนด
  // ใช้ค่า: ทุเรียน, ส่งออก, จีน
  // ต้องเห็น: ผลการตรวจสอบแสดงประเทศปลายทาง "จีน"
  test('ระบุประเทศปลายทางเมื่อส่งออก', async ({ page }) => {
    await loginAs(page, 'Farmer', '/plant/check');
    await pick(page, 'ทุเรียน', 'ส่งออก');
    await pickCountry(page, 'จีน');
    await button(page, 'ตรวจสอบข้อกำหนด').click();
    // RED: Expected substring: "ประเทศปลายทางจีน (ผิด)"  Received string: "ข้อมูลที่ใช้ตรวจสอบชนิดพืชทุเรียน (PLT-000502)กิจกรรมส่งออกประเทศปลายทางจีนวันที่เรียกดูผล25 ธ.ค. 2569 02:11 น."
    await expect(page.getByRole('region', { name: 'ข้อมูลที่ใช้ตรวจสอบ' })).toContainText('ประเทศปลายทางจีน');
  });

  // Scenario: เกษตรกรส่งออกแต่ลืมระบุประเทศ
  // ขั้นตอน: เข้าสู่ระบบเป็นเกษตรกร → เลือกทุเรียนและส่งออก → กดถัดไป → กดตรวจสอบข้อกำหนดโดยไม่เลือกประเทศ
  // ใช้ค่า: ทุเรียน, ส่งออก, ไม่ระบุประเทศ
  // ต้องเห็น: ข้อความ "กรุณาระบุประเทศปลายทาง"
  test('ส่งออกแต่ไม่ระบุประเทศ ระบบแจ้งเตือน', async ({ page }) => {
    await loginAs(page, 'Farmer', '/plant/check');
    await pick(page, 'ทุเรียน', 'ส่งออก');
    await button(page, 'ตรวจสอบข้อกำหนด').click();
    await expect(page.getByText('กรุณาระบุประเทศปลายทาง')).toBeVisible();
  });
});

test.describe('U3: ตรวจสอบข้อกำหนดตามพืชและกิจกรรม', () => {
  // Scenario: เกษตรกรตรวจสอบการส่งออกกัญชง
  // ขั้นตอน: เข้าสู่ระบบเป็นเกษตรกร → เลือกกัญชงและส่งออก → เลือกประเทศญี่ปุ่น → กดตรวจสอบข้อกำหนด
  // ใช้ค่า: กัญชง, ส่งออก, ญี่ปุ่น
  // ต้องเห็น: ผลรวม "ต้องขออนุญาตก่อนดำเนินกิจกรรม"
  test('ส่งออกเมล็ดพันธุ์กัญชงต้องขออนุญาต', async ({ page }) => {
    await loginAs(page, 'Farmer', '/plant/check');
    await pick(page, 'กัญชง', 'ส่งออก');
    await pickCountry(page, 'ญี่ปุ่น');
    await button(page, 'ตรวจสอบข้อกำหนด').click();
    // RED: Expected: "ต้องขออนุญาตก่อนดำเนินกิจกรรม (ผิด)"  Received: "ต้องขออนุญาตก่อนดำเนินกิจกรรม"
    await expect(verdict(page)).toHaveText('ต้องขออนุญาตก่อนดำเนินกิจกรรม');
  });

  // Scenario: เกษตรกรส่งออกไปประเทศที่ระบบยังไม่มีข้อกำหนด
  // ขั้นตอน: เข้าสู่ระบบเป็นเกษตรกร → เลือกข้าวและส่งออก → เลือกประเทศเวียดนาม → กดตรวจสอบข้อกำหนด
  // ใช้ค่า: ข้าว, ส่งออก, เวียดนาม
  // ต้องเห็น: คำเตือนว่ายังไม่มีข้อมูลข้อกำหนดของประเทศปลายทาง (เวียดนาม)
  test('ประเทศปลายทางที่ยังไม่มีข้อกำหนด ระบบแจ้งว่าข้อมูลไม่เพียงพอ', async ({ page }) => {
    await loginAs(page, 'Farmer', '/plant/check');
    await pick(page, 'ข้าว', 'ส่งออก');
    await pickCountry(page, 'เวียดนาม');
    await button(page, 'ตรวจสอบข้อกำหนด').click();
    await expect(page.getByText('ระบบยังไม่มีข้อมูลข้อกำหนดของประเทศปลายทาง (เวียดนาม)')).toBeVisible();
  });
});

test.describe('U4: แสดงผลการตรวจสอบข้อกำหนด', () => {
  // Scenario: เกษตรกรอ่านผลของการขายเมล็ดพันธุ์กัญชง
  // ขั้นตอน: เข้าสู่ระบบเป็นเกษตรกร → เลือกกัญชงและขาย → กดถัดไป → กด "ที่มาและรายละเอียดตามกฎหมาย"
  // ใช้ค่า: กัญชง, ขาย
  // ต้องเห็น: ผล "ขึ้นกับเงื่อนไข", เอกสาร "ใบอนุญาตขายเมล็ดพันธุ์ควบคุม" และหน้าต่างแสดง พ.ร.บ.พันธุ์พืช พ.ศ. 2518
  test('ผลการตรวจสอบแสดงเงื่อนไข เอกสาร และแหล่งอ้างอิง', async ({ page }) => {
    await loginAs(page, 'Farmer', '/plant/check');
    await pick(page, 'กัญชง', 'ขาย');
    await expect(verdict(page)).toHaveText('ขึ้นกับเงื่อนไข');
    // RED: Expected substring: "ใบอนุญาตขายเมล็ดพันธุ์ควบคุม (ผิด)"  Received string: "สรุปเอกสารที่ต้องเตรียมทั้งหมดใบอนุญาตขายเมล็ดพันธุ์ควบคุม · ออกโดย กรมวิชาการเกษตร · แบบฟอร์ม (doa.go.th) ตา…"
    await expect(page.getByRole('region', { name: 'สรุปเอกสารที่ต้องเตรียมทั้งหมด' })).toContainText('ใบอนุญาตขายเมล็ดพันธุ์ควบคุม');
    await button(page, 'ที่มาและรายละเอียดตามกฎหมาย').click();
    await expect(page.getByRole('dialog').getByRole('link', { name: /^พระราชบัญญัติพันธุ์พืช พ.ศ. 2518/ })).toBeVisible();
  });
});

test.describe('U5: บันทึกผลการตรวจสอบ', () => {
  // Scenario: เกษตรกรบันทึกผลไว้ดูภายหลัง
  // ขั้นตอน: เข้าสู่ระบบเป็นเกษตรกร → เลือกข้าวโพดและเก็บเมล็ดไว้ใช้เอง → กดถัดไป → กดบันทึกผลการตรวจสอบ
  // ใช้ค่า: ข้าวโพด, เก็บเมล็ดไว้ใช้เอง
  // ต้องเห็น: ข้อความ "บันทึกผลการตรวจสอบแล้ว" และปุ่มเปลี่ยนเป็น "บันทึกแล้ว · ดูในประวัติ"
  test('บันทึกผลการตรวจสอบสำเร็จ', async ({ page }) => {
    await loginAs(page, 'Farmer', '/plant/check');
    await saveCheck(page, 'ข้าวโพด', 'เก็บเมล็ดไว้ใช้เอง');
    // RED: Expected substring: "บันทึกผลการตรวจสอบแล้ว (ผิด)"  Error: element(s) not found
    await expect(toast(page)).toContainText('บันทึกผลการตรวจสอบแล้ว');
    await expect(page.getByRole('link', { name: 'บันทึกแล้ว · ดูในประวัติ' })).toBeVisible();
  });

  // Scenario: เกษตรกรกดบันทึกขณะอินเทอร์เน็ตหลุด
  // ขั้นตอน: เข้าสู่ระบบเป็นเกษตรกร → ตรวจสอบข้าวโพดและเก็บเมล็ดไว้ใช้เอง → ตัดการเชื่อมต่อ → กดบันทึกผลการตรวจสอบ
  // ใช้ค่า: ข้าวโพด, เก็บเมล็ดไว้ใช้เอง, ไม่มีการเชื่อมต่อ
  // ต้องเห็น: ข้อความ "บันทึกไม่สำเร็จ" และปุ่มบันทึกยังอยู่ให้ลองใหม่
  test('บันทึกไม่สำเร็จเมื่อเชื่อมต่อระบบไม่ได้', async ({ page }) => {
    await loginAs(page, 'Farmer', '/plant/check');
    await check(page, 'ข้าวโพด', 'เก็บเมล็ดไว้ใช้เอง');
    await page.context().setOffline(true);
    await button(page, 'บันทึกผลการตรวจสอบ').click();
    await expect(toast(page)).toContainText('บันทึกไม่สำเร็จ');
    await expect(button(page, 'บันทึกผลการตรวจสอบ')).toBeVisible();
  });
});

test.describe('U6: เรียกดูประวัติการตรวจสอบ', () => {
  // Scenario: เกษตรกรกลับมาดูผลที่บันทึกไว้
  // ขั้นตอน: เข้าสู่ระบบเป็นเกษตรกร → ตรวจสอบกัญชงและแลกเปลี่ยน แล้วบันทึก → เปิดเมนูประวัติการตรวจสอบ → กดดูรายละเอียดรายการล่าสุด
  // ใช้ค่า: กัญชง, แลกเปลี่ยน
  // ต้องเห็น: หน้าต่างรายละเอียดแสดงกัญชง แลกเปลี่ยน และผล "ขึ้นกับเงื่อนไข"
  test('เปิดรายละเอียดผลที่บันทึกไว้ในประวัติ', async ({ page }) => {
    await loginAs(page, 'Farmer', '/plant/check');
    await saveCheck(page, 'กัญชง', 'แลกเปลี่ยน');
    await openMenu(page, 'ประวัติการตรวจสอบ');
    await row(page, 'กัญชง').first().getByRole('link', { name: 'ดูรายละเอียด' }).click();
    const detail = page.getByRole('dialog', { name: 'รายละเอียดผลการตรวจสอบ' });
    await expect(detail.getByRole('region', { name: 'ข้อมูลที่ใช้ตรวจสอบ' })).toContainText('กิจกรรมแลกเปลี่ยน');
    // RED: Expected: "ขึ้นกับเงื่อนไข (ผิด)"  Received: "ขึ้นกับเงื่อนไข"
    await expect(detail.locator('#h-verdict')).toHaveText('ขึ้นกับเงื่อนไข');
  });

  // Scenario: เกษตรกรเปิดลิงก์ของรายการที่ไม่ใช่ของตน
  // ขั้นตอน: เข้าสู่ระบบเป็นเกษตรกร → เปิดลิงก์ประวัติที่ไม่มีอยู่
  // ใช้ค่า: รหัสรายการ not-mine
  // ต้องเห็น: ข้อความ "ไม่พบผลการตรวจสอบที่เลือก"
  test('เปิดรายการที่ไม่มีในประวัติของตนเอง ระบบแจ้งว่าไม่พบ', async ({ page }) => {
    await loginAs(page, 'Farmer', '/plant/history/not-mine');
    await expect(heading(page, 'ไม่พบผลการตรวจสอบที่เลือก')).toBeVisible();
  });
});

test.describe('U7: พิมพ์ผลการตรวจสอบ', () => {
  // Scenario: เกษตรกรพิมพ์ผลที่บันทึกไว้
  // ขั้นตอน: เข้าสู่ระบบเป็นเกษตรกร → ตรวจสอบมันสำปะหลังและขาย แล้วบันทึก → เปิดประวัติการตรวจสอบ → กดพิมพ์ → กดสั่งพิมพ์
  // ใช้ค่า: มันสำปะหลัง, ขาย
  // ต้องเห็น: หน้า "พิมพ์ผลการตรวจสอบ" ที่มีสรุปเอกสาร และหน้าต่างพิมพ์ถูกเรียก 1 ครั้ง
  test('เปิดหน้าพิมพ์จากประวัติและสั่งพิมพ์', async ({ page }) => {
    // แทนหน้าต่างพิมพ์ของเบราว์เซอร์ด้วยตัวนับ เพื่อตรวจว่าระบบสั่งพิมพ์จริง
    await page.addInitScript(() => { window.print = () => { document.title = 'สั่งพิมพ์แล้ว'; }; });
    await loginAs(page, 'Farmer', '/plant/check');
    await saveCheck(page, 'มันสำปะหลัง', 'ขาย');
    await openMenu(page, 'ประวัติการตรวจสอบ');
    await row(page, 'มันสำปะหลัง').first().getByRole('link', { name: 'พิมพ์' }).click();
    await expect(heading(page, 'สรุปเอกสารที่ต้องเตรียมทั้งหมด')).toBeVisible();
    await button(page, 'สั่งพิมพ์').click();
    // RED: Expected: "สั่งพิมพ์แล้ว (ผิด)"  Received: "สั่งพิมพ์แล้ว"
    await expect(page).toHaveTitle('สั่งพิมพ์แล้ว');
  });
});

test.describe('U8: เพิ่มและแก้ไขข้อมูลข้อกำหนด', () => {
  // Scenario: ผู้ดูแลระบบเพิ่มข้อกำหนดใหม่
  // ขั้นตอน: เข้าสู่ระบบเป็นผู้ดูแลระบบ → เปิดจัดการข้อกำหนด → กดเพิ่มข้อกำหนด → กรอกชื่อ ผลการขออนุญาต และเงื่อนไข → กดเพิ่มข้อกำหนด → กลับไปที่รายการ
  // ใช้ค่า: ชื่อ "ทดสอบเพิ่มข้อกำหนด" ตามด้วยเวลา, ต้องขออนุญาต
  // ต้องเห็น: แถวใหม่ในรายการ สถานะ "ยังไม่เคยเผยแพร่"
  test('เพิ่มข้อกำหนดใหม่แล้วเห็นในรายการ', async ({ page }) => {
    const title = unique('ทดสอบเพิ่มข้อกำหนด');
    await loginAs(page, 'Admin', '/plant/admin/requirements');
    await addRequirement(page, title);
    await openMenu(page, 'จัดการข้อกำหนด');
    // RED: Expected substring: "ยังไม่เคยเผยแพร่ (ผิด)"  Received string: "PR-015 · ทดสอบเพิ่มข้อกำหนด 1798139520850กฎหมายไทยยังไม่ได้กำหนดต้องขออนุญาตยังไม่เคยเผยแพร่มีร่างฉบับที่ 1ไม…"
    await expect(row(page, title)).toContainText('ยังไม่เคยเผยแพร่');
  });

  // Scenario: ผู้ดูแลระบบกดบันทึกโดยไม่กรอกข้อมูล
  // ขั้นตอน: เข้าสู่ระบบเป็นผู้ดูแลระบบ → เปิดหน้าเพิ่มข้อกำหนด → กดเพิ่มข้อกำหนดทันที
  // ใช้ค่า: ไม่กรอกค่าใด
  // ต้องเห็น: ข้อความ "กรุณาแก้ไขข้อมูล 3 ช่อง" และ "กรุณากรอกชื่อข้อกำหนด"
  test('กรอกข้อมูลไม่ครบ ระบบแจ้งช่องที่ต้องแก้', async ({ page }) => {
    await loginAs(page, 'Admin', '/plant/admin/requirements/form');
    await button(page, 'เพิ่มข้อกำหนด').click();
    await expect(page.getByText('กรุณาแก้ไขข้อมูล 3 ช่อง')).toBeVisible();
    await expect(page.getByText('กรุณากรอกชื่อข้อกำหนด')).toBeVisible();
  });
});

test.describe('U9: กำหนดความสัมพันธ์ระหว่างข้อกำหนด พืช และกิจกรรม', () => {
  // Scenario: ผู้ดูแลระบบกำหนดว่าข้อกำหนดใช้กับพืชใด
  // ขั้นตอน: เข้าสู่ระบบเป็นผู้ดูแลระบบ → เพิ่มข้อกำหนดใหม่ → เปิดเมนูจัดการความสัมพันธ์พืชและกิจกรรม → เลือกข้อกำหนด → เพิ่มมันสำปะหลังและขาย → กดบันทึกความสัมพันธ์
  // ใช้ค่า: มันสำปะหลัง, ขาย
  // ต้องเห็น: ข้อความ "บันทึกความสัมพันธ์ในร่างฉบับที่ 1 แล้ว"
  test('กำหนดพืชและกิจกรรมให้ข้อกำหนด', async ({ page }) => {
    const title = unique('ทดสอบความสัมพันธ์');
    await loginAs(page, 'Admin', '/plant/admin/requirements');
    await addRequirement(page, title);
    await openMenu(page, 'จัดการความสัมพันธ์พืชและกิจกรรม');
    await chooseRequirement(page, title);
    await addPlant(page, 'มันสำปะหลัง (PLT-000450)', 'ขาย');
    // RED: Expected substring: "บันทึกความสัมพันธ์ในร่างฉบับที่ 1 แล้ว (ผิด)"  Error: element(s) not found
    await expect(toast(page)).toContainText('บันทึกความสัมพันธ์ในร่างฉบับที่ 1 แล้ว');
  });

  // Scenario: ผู้ดูแลระบบกดบันทึกโดยยังไม่เลือกพืช
  // ขั้นตอน: เข้าสู่ระบบเป็นผู้ดูแลระบบ → เพิ่มข้อกำหนดใหม่ → เปิดเมนูจัดการความสัมพันธ์พืชและกิจกรรม → เลือกข้อกำหนด → กดเพิ่มชนิดพืช → กดบันทึกความสัมพันธ์
  // ใช้ค่า: ไม่เลือกพืชและกิจกรรม
  // ต้องเห็น: ข้อความ "กรุณาเลือกชนิดพืช · เลือกกิจกรรมอย่างน้อย 1 กิจกรรม"
  test('ไม่เลือกพืชและกิจกรรม ระบบแจ้งเตือน', async ({ page }) => {
    const title = unique('ทดสอบความสัมพันธ์ว่าง');
    await loginAs(page, 'Admin', '/plant/admin/requirements');
    await addRequirement(page, title);
    await openMenu(page, 'จัดการความสัมพันธ์พืชและกิจกรรม');
    await chooseRequirement(page, title);
    await button(page, 'เพิ่มชนิดพืช').click();
    await button(page, 'บันทึกความสัมพันธ์').click();
    await expect(page.getByRole('alert').filter({ hasText: 'เลือกชนิดพืช' })).toContainText('เลือกกิจกรรมอย่างน้อย 1 กิจกรรม');
  });
});

test.describe('U10: กำหนดเอกสารที่จำเป็นตามข้อกำหนด', () => {
  // Scenario: ผู้ดูแลระบบเพิ่มเอกสารให้ข้อกำหนด
  // ขั้นตอน: เข้าสู่ระบบเป็นผู้ดูแลระบบ → เพิ่มข้อกำหนดใหม่ → เปิดเมนูจัดการเอกสารที่จำเป็น → เลือกข้อกำหนด → กดเพิ่มเอกสาร → กรอกชื่อ → กดบันทึกรายการเอกสาร
  // ใช้ค่า: หนังสือรับรองแปลง (ทดสอบ)
  // ต้องเห็น: ข้อความ "บันทึกรายการเอกสารในร่างฉบับที่ 1 แล้ว"
  test('เพิ่มเอกสารที่เกษตรกรต้องเตรียม', async ({ page }) => {
    const title = unique('ทดสอบเอกสาร');
    await loginAs(page, 'Admin', '/plant/admin/requirements');
    await addRequirement(page, title);
    await openMenu(page, 'จัดการเอกสารที่จำเป็น');
    await chooseRequirement(page, title);
    await button(page, 'เพิ่มเอกสาร').click();
    await page.getByRole('textbox', { name: 'ชื่อเอกสาร' }).fill('หนังสือรับรองแปลง (ทดสอบ)');
    await button(page, 'บันทึกรายการเอกสาร').click();
    // RED: Expected substring: "บันทึกรายการเอกสารในร่างฉบับที่ 1 แล้ว (ผิด)"  Error: element(s) not found
    await expect(toast(page)).toContainText('บันทึกรายการเอกสารในร่างฉบับที่ 1 แล้ว');
  });

  // Scenario: ผู้ดูแลระบบบันทึกเอกสารที่ไม่มีชื่อ
  // ขั้นตอน: เข้าสู่ระบบเป็นผู้ดูแลระบบ → เพิ่มข้อกำหนดใหม่ → เปิดเมนูจัดการเอกสารที่จำเป็น → เลือกข้อกำหนด → กดเพิ่มเอกสาร → กดบันทึกรายการเอกสาร
  // ใช้ค่า: ไม่กรอกชื่อเอกสาร
  // ต้องเห็น: ข้อความ "กรุณาระบุชื่อเอกสาร หรือลบรายการนี้"
  test('ไม่กรอกชื่อเอกสาร ระบบแจ้งเตือน', async ({ page }) => {
    const title = unique('ทดสอบเอกสารว่าง');
    await loginAs(page, 'Admin', '/plant/admin/requirements');
    await addRequirement(page, title);
    await openMenu(page, 'จัดการเอกสารที่จำเป็น');
    await chooseRequirement(page, title);
    await button(page, 'เพิ่มเอกสาร').click();
    await button(page, 'บันทึกรายการเอกสาร').click();
    await expect(page.getByText('กรุณาระบุชื่อเอกสาร หรือลบรายการนี้')).toBeVisible();
  });
});

test.describe('U11: เพิ่มและแก้ไขแหล่งอ้างอิงกฎหมาย', () => {
  // Scenario: ผู้ดูแลระบบเพิ่มแหล่งอ้างอิง
  // ขั้นตอน: เข้าสู่ระบบเป็นผู้ดูแลระบบ → เปิดจัดการแหล่งอ้างอิงกฎหมาย → กดเพิ่มแหล่งอ้างอิง → เลือกแหล่งภายนอก → กรอกชื่อและลิงก์ → กดบันทึก
  // ใช้ค่า: ชื่อ "ประกาศทดสอบ" ตามด้วยเวลา, https://example.org/test
  // ต้องเห็น: แถวใหม่ในรายการ ประเภท "ลิงก์ภายนอก"
  test('เพิ่มแหล่งอ้างอิงภายนอกแล้วเห็นในรายการ', async ({ page }) => {
    const title = unique('ประกาศทดสอบ');
    await loginAs(page, 'Admin', '/plant/admin/references');
    await button(page, 'เพิ่มแหล่งอ้างอิง').click();
    await button(page, 'แหล่งภายนอก (ชื่อ + ลิงก์)').click();
    await page.getByRole('textbox', { name: 'ชื่อที่แสดงในผลการตรวจสอบ' }).fill(title);
    await page.getByRole('textbox', { name: 'ลิงก์' }).fill('https://example.org/test');
    await button(page, 'บันทึก').click();
    // RED: Expected substring: "ลิงก์ภายนอก (ผิด)"  Received string: "ประกาศทดสอบ 1798139535101ลิงก์ภายนอกhttps://example.org/test ไม่มีแก้ไข"
    await expect(row(page, title)).toContainText('ลิงก์ภายนอก');
  });

  // Scenario: ผู้ดูแลระบบกรอกลิงก์ผิดรูปแบบ
  // ขั้นตอน: เข้าสู่ระบบเป็นผู้ดูแลระบบ → เปิดจัดการแหล่งอ้างอิงกฎหมาย → กดเพิ่มแหล่งอ้างอิง → เลือกแหล่งภายนอก → กรอกชื่อและลิงก์ผิดรูปแบบ → กดบันทึก
  // ใช้ค่า: ลิงก์ "ไม่ใช่ลิงก์"
  // ต้องเห็น: ข้อความ "กรุณาระบุลิงก์ที่ขึ้นต้นด้วย http:// หรือ https://"
  test('ลิงก์ไม่ถูกต้อง ระบบแจ้งเตือน', async ({ page }) => {
    await loginAs(page, 'Admin', '/plant/admin/references');
    await button(page, 'เพิ่มแหล่งอ้างอิง').click();
    await button(page, 'แหล่งภายนอก (ชื่อ + ลิงก์)').click();
    await page.getByRole('textbox', { name: 'ชื่อที่แสดงในผลการตรวจสอบ' }).fill('ประกาศทดสอบ');
    await page.getByRole('textbox', { name: 'ลิงก์' }).fill('ไม่ใช่ลิงก์');
    await button(page, 'บันทึก').click();
    await expect(page.getByText('กรุณาระบุลิงก์ที่ขึ้นต้นด้วย http:// หรือ https://')).toBeVisible();
  });
});

test.describe('U12: จัดการเวอร์ชันและวันที่มีผลบังคับใช้ของข้อกำหนด', () => {
  // Scenario: ผู้ดูแลระบบกำหนดวันที่มีผลบังคับใช้
  // ขั้นตอน: เข้าสู่ระบบเป็นผู้ดูแลระบบ → เพิ่มข้อกำหนดใหม่ → เปิดเมนูจัดการเวอร์ชันและวันที่มีผลบังคับใช้ → เลือกข้อกำหนด → กรอกวันที่ → กดบันทึกวันที่มีผล
  // ใช้ค่า: 1 ก.พ. 2570
  // ต้องเห็น: ประวัติเวอร์ชันแสดง "มีผล 1 ก.พ. 2570"
  test('กำหนดวันที่มีผลของร่างข้อกำหนด', async ({ page }) => {
    const title = unique('ทดสอบเวอร์ชัน');
    await loginAs(page, 'Admin', '/plant/admin/requirements');
    const code = await addRequirement(page, title);
    await openMenu(page, 'จัดการเวอร์ชันและวันที่มีผลบังคับใช้');
    await chooseRequirement(page, title);
    await page.getByRole('textbox', { name: 'วันที่มีผลบังคับใช้' }).fill('2027-02-01');
    await button(page, 'บันทึกวันที่มีผล').click();
    // RED: Expected substring: "มีผล 1 ก.พ. 2570 (ผิด)"  Received string: "ประวัติเวอร์ชันของ PR-018ฉบับที่ 1ร่างทดสอบเวอร์ชัน 1798139538633มีผล 1 ก.พ. 2570 · สร้างเมื่อ 25 ธ.ค. 2569 0…"
    await expect(page.getByRole('region', { name: `ประวัติเวอร์ชันของ ${code}` })).toContainText('มีผล 1 ก.พ. 2570');
  });

  // Scenario: ผู้ดูแลระบบกดบันทึกโดยไม่กรอกวันที่
  // ขั้นตอน: เข้าสู่ระบบเป็นผู้ดูแลระบบ → เพิ่มข้อกำหนดใหม่ → เปิดเมนูจัดการเวอร์ชันและวันที่มีผลบังคับใช้ → เลือกข้อกำหนด → กดบันทึกวันที่มีผล
  // ใช้ค่า: ไม่กรอกวันที่
  // ต้องเห็น: ข้อความ "กรุณากำหนดวันที่มีผลบังคับใช้"
  test('ไม่กำหนดวันที่มีผล ระบบแจ้งเตือน', async ({ page }) => {
    const title = unique('ทดสอบวันที่ว่าง');
    await loginAs(page, 'Admin', '/plant/admin/requirements');
    await addRequirement(page, title);
    await openMenu(page, 'จัดการเวอร์ชันและวันที่มีผลบังคับใช้');
    await chooseRequirement(page, title);
    await button(page, 'บันทึกวันที่มีผล').click();
    await expect(page.getByText('กรุณากำหนดวันที่มีผลบังคับใช้')).toBeVisible();
  });
});

test.describe('U13: เผยแพร่ข้อกำหนดเวอร์ชันใหม่', () => {
  // Scenario: ผู้ดูแลระบบเผยแพร่ข้อกำหนดที่กรอกครบแล้ว
  // ขั้นตอน: เข้าสู่ระบบเป็นผู้ดูแลระบบ → เพิ่มข้อกำหนดใหม่พร้อมวันที่มีผล → กำหนดพืชและกิจกรรม → เปิดเมนูเผยแพร่ข้อกำหนดเวอร์ชันใหม่ → กดตรวจสอบก่อนเผยแพร่ → ยืนยันการตรวจทาน → กดเผยแพร่
  // ใช้ค่า: มันสำปะหลัง, แลกเปลี่ยน, มีผล 1 ก.พ. 2570
  // ต้องเห็น: ข้อความ "เผยแพร่ ... ฉบับที่ 1 แล้ว"
  test('ตรวจทานและเผยแพร่ข้อกำหนด', async ({ page }) => {
    const title = unique('ทดสอบเผยแพร่');
    await loginAs(page, 'Admin', '/plant/admin/requirements');
    const code = await addRequirement(page, title, '2027-02-01');
    await openMenu(page, 'จัดการความสัมพันธ์พืชและกิจกรรม');
    await chooseRequirement(page, title);
    await addPlant(page, 'มันสำปะหลัง (PLT-000450)', 'แลกเปลี่ยน');
    await expect(toast(page)).toContainText('บันทึกความสัมพันธ์');
    await openMenu(page, 'เผยแพร่ข้อกำหนดเวอร์ชันใหม่');
    await row(page, title).getByRole('button', { name: 'ตรวจสอบก่อนเผยแพร่' }).click();
    await button(page, 'ยืนยันการตรวจทานฉบับที่ 1').click();
    await confirm(page, 'ยืนยันการตรวจทาน');
    await button(page, 'เผยแพร่ฉบับที่ 1').click();
    await confirm(page, 'เผยแพร่');
    // RED: Locator: getByRole('main').getByText('เผยแพร่ PR-019 ฉบับที่ 1 แล้ว (ผิด)') Expected: visible  Error: element(s) not found
    await expect(page.getByRole('main').getByText(`เผยแพร่ ${code} ฉบับที่ 1 แล้ว`)).toBeVisible();
  });

  // Scenario: ผู้ดูแลระบบจะเผยแพร่ร่างที่ยังไม่กำหนดพืช
  // ขั้นตอน: เข้าสู่ระบบเป็นผู้ดูแลระบบ → เพิ่มข้อกำหนดใหม่ → เปิดเมนูเผยแพร่ข้อกำหนดเวอร์ชันใหม่ → กดตรวจสอบก่อนเผยแพร่
  // ใช้ค่า: ร่างที่ยังไม่มีพืช กิจกรรม และวันที่มีผล
  // ต้องเห็น: ข้อความ "ยังเผยแพร่ไม่ได้ กรุณาแก้ไขข้อมูลต่อไปนี้" และกดยืนยันการตรวจทานไม่ได้
  test('ข้อมูลไม่ครบเผยแพร่ไม่ได้', async ({ page }) => {
    const title = unique('ทดสอบข้อมูลไม่ครบ');
    await loginAs(page, 'Admin', '/plant/admin/requirements');
    await addRequirement(page, title);
    await openMenu(page, 'เผยแพร่ข้อกำหนดเวอร์ชันใหม่');
    await row(page, title).getByRole('button', { name: 'ตรวจสอบก่อนเผยแพร่' }).click();
    await expect(page.getByText('ยังเผยแพร่ไม่ได้ กรุณาแก้ไขข้อมูลต่อไปนี้')).toBeVisible();
    await expect(button(page, 'ยืนยันการตรวจทานฉบับที่ 1')).toBeDisabled();
  });
});
