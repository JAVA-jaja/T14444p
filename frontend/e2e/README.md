# E2E ด้วย Playwright

รันจากโฟลเดอร์ `frontend`:

```sh
npm ci
npx playwright install chromium
npm run test:e2e
```

เลือกไฟล์หรือเปิดหน้าต่าง Playwright:

```sh
npm run test:e2e -- users-management.spec.js
npm run test:e2e -- checklist.spec.js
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
| users management/users-management.spec.js | บัญชี โปรไฟล์ ประวัติ และรายการแจ้งปัญหา |
| checklist and document/checklist.spec.js | แม่แบบ เช็กลิสต์ และเอกสาร |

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
ชุดปกติจะข้ามกรณีที่ชื่อมี `RED ` ส่วนคำสั่ง RED จะเลือกเฉพาะกรณีเหล่านี้

หากใช้ Chrome ที่ติดตั้งในเครื่องแทน Chromium ของ Playwright ให้ตั้ง
`E2E_BROWSER_CHANNEL=chrome` ก่อนรัน

## รันครบทุกระบบย่อยในคำสั่งเดียว

```sh
npm run test:e2e:all
```

เปิด Docker Desktop ให้ container `plant-rights-mongodb` ทำงานก่อน ใช้ `playwright.all.config.js`

- `mock`: ระบบ 1-4, 7, 8 ใช้ข้อมูลสาธิต (พอร์ต 4175)
- `real`: ระบบ 5, 6, 9, 10 ใช้หน้าเว็บ (5174) backend (8091) และฐานข้อมูลทดสอบ `plant_rights_e2e` ที่ล้างใหม่ทุกครั้ง

ครั้งแรก หรือเมื่อโค้ด backend เปลี่ยน ให้สร้าง image ก่อน (ใช้ image อื่นได้โดยตั้ง `E2E_BACKEND_IMAGE`)

```sh
docker build -t t14-backend:e2e-all -f e2e/plant-law/server/backend.Dockerfile ../backend
```

เมื่อจบ Terminal แสดงเฉพาะตารางผลของทุกระบบ
ดูเหตุผลของข้อที่ไม่ผ่านและตารางครบทุกข้อของรอบล่าสุดโดยไม่ต้องรันใหม่: `npm run test:e2e:detail` หรือเฉพาะระบบ `npm run test:e2e:detail -- 8`

รันบางระบบ: `npm run test:e2e:all -- inspection` และดูวิดีโอด้วย `npx playwright show-report`
