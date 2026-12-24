# E2E ด้วย Playwright

รันจากโฟลเดอร์ `frontend`:

```sh
npm ci
npx playwright install chromium
npm run test:e2e
```

เลือกไฟล์หรือเปิดหน้าต่าง Playwright:

```sh
npm run test:e2e -- e2e/users
npm run test:e2e -- e2e/checklist
npm run test:e2e:ui
```

Playwright เปิด Vite ที่พอร์ต 4175 ให้อัตโนมัติ ต้องใช้พอร์ตนี้ได้
แต่ละกรณีมี browser context แยกกัน บัญชีใช้ข้อมูลสาธิตใน localStorage
ส่วน API เช็กลิสต์และรายการแจ้งปัญหาใช้ข้อมูลจำลองใน
`fixtures/app.js` ซึ่งคงอยู่ระหว่างการเปลี่ยนหน้าและโหลดใหม่ในกรณีเดียวกัน
จึงไม่ต้องเปิด backend หรือฐานข้อมูล

## ไฟล์ทดสอบ

| ไฟล์ | พฤติกรรม |
| --- | --- |
| users/accounts.spec.js | ค้นหา กรอง เพิ่ม แก้ไข ยกเลิก และเปลี่ยนสถานะบัญชี |
| users/profile.spec.js | แก้ไขข้อมูลส่วนตัวและโหลดข้อมูลกลับ |
| users/history.spec.js | ค้นหา กรอง ล้างตัวกรอง และส่งออก CSV |
| users/support.spec.js | ส่งรายงาน บันทึกผล ตรวจสอบ และส่งกลับคิว |
| checklist/templates.spec.js | สร้างและจัดรายการ สร้างฉบับใหม่ เปลี่ยนสถานะ จัดการไฟล์ตัวอย่าง และลองโหลดใหม่ |
| checklist/documents.spec.js | สร้างเช็กลิสต์ แนบ เปลี่ยน ดาวน์โหลด ลบไฟล์ ติ๊กความพร้อม และลองใหม่เมื่อ API ล้มเหลว |

ชุดนี้ตรวจพฤติกรรม UI กับข้อมูลจำลอง การบันทึกจริง การตรวจไฟล์ที่เซิร์ฟเวอร์
และบริการภายนอกต้องทดสอบกับ backend แยกต่างหาก
เมื่อทดสอบล้มเหลว ดู screenshot และ trace ใน `test-results/` ได้ด้วย
`npx playwright show-trace <path-to-trace.zip>`

## ตารางผลและการรัน RED

ชุดปกติสร้างรายงานสองไฟล์ใน `e2e/results/` ได้แก่
`e2e-ระบบจัดการผู้ใช้งาน.txt` และ `e2e-ระบบเช็กลิสต์และเอกสาร.txt`
แต่ละไฟล์มีตาราง TC, Test Case และ Result พร้อมยอด PASS, FAIL, SKIP และ TOTAL แยกตามไฟล์ทดสอบ

รันกรณีที่ตั้งใจให้ assertion ล้มเหลวด้วยคำสั่ง

```sh
npm run test:e2e:red
```

คำสั่งนี้คืน exit code 1 เมื่อ RED ล้มเหลวตามที่ออกแบบไว้
ผล RED จะเพิ่มท้ายรายงานของแต่ละระบบ หลักฐานอยู่ใน
`e2e/results/red-evidence/` แยกโฟลเดอร์ตามระบบ มีข้อความ assertion ภาพหน้าจอ และ trace
ชุดปกติจะไม่รวมไฟล์ `*.red.spec.js`

หากใช้ Chrome ที่ติดตั้งในเครื่องแทน Chromium ของ Playwright ให้ตั้ง
`E2E_BROWSER_CHANNEL=chrome` ก่อนรัน
