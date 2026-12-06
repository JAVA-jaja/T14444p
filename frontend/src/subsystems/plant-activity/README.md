# ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม (ระบบที่ 5)

URL ทั้งหมดอยู่ใต้ `/plant` · ใช้ได้เฉพาะ Role **Farmer** และ **Admin** (Verifier / Public ได้หน้า 403)

## วิธีรันระบบนี้ในเครื่อง

ต้องมี: Docker Desktop · Java 17 + Maven · Node.js 18 ขึ้นไป · คำสั่งด้านล่างเป็น PowerShell เริ่มจากโฟลเดอร์บนสุดของ repo

**1. เปิด MongoDB** (ครั้งแรกจะดาวน์โหลด image `mongo:8.0`)

```powershell
docker compose -f backend/compose.yaml up -d
```

**2. เปิด backend** (พอร์ต 8080 · ปล่อยหน้าต่างนี้ไว้)

```powershell
cd backend
$env:MONGODB_URI = "mongodb://T14DB:T14MongoDB@localhost:27017/plant_rights_v2?authSource=admin"
mvn spring-boot:run
```

ถ้าฐานข้อมูลยังว่าง backend จะใส่ข้อมูลสาธิตให้เอง (ข้อกำหนดตัวอย่าง ชนิดพืช รายชื่อประเทศ) จึงใช้ได้ทันที ·
ถ้าพอร์ต 8080 ไม่ว่าง ให้ตั้ง `$env:PORT = "8090"` ก่อน `mvn` แล้วแก้ `VITE_API_PROXY_TARGET` ในข้อ 3 ให้ตรงกัน ·
ชื่อผู้ใช้/รหัสผ่านใน `MONGODB_URI` คือค่าตั้งต้นของ `backend/compose.yaml` (ใช้ในเครื่องเท่านั้น)

**3. ตั้งค่าและเปิด frontend** (หน้าต่างใหม่)

```powershell
cd frontend
Copy-Item .env.plant-check.example .env.local
npm install
npm run dev
```

ถ้ามี `.env.local` อยู่แล้ว ให้เปิด `.env.plant-check.example` แล้วคัดลอกบรรทัดในนั้นไปใส่แทน (อย่าเขียนทับค่าของระบบอื่น) ·
เปิด `http://localhost:5173/plant` → เข้าสู่ระบบด้วยชื่อผู้ใช้สาธิต `farmer` หรือ `admin` (รหัสผ่านใดก็ได้) · เปลี่ยนบทบาทภายหลังได้ที่ช่องบทบาทในเมนูด้านซ้าย: **Farmer** = ตรวจสอบ/บันทึก/ประวัติ · **Admin** = จัดการข้อกำหนดและเผยแพร่ ·
ข้อมูลสาธิตชุดตั้งต้นมีคำว่า “(ตัวอย่าง)” ต่อท้ายชื่อข้อกำหนด

**4. (ไม่บังคับ) ใช้ข้อมูลชุดเดียวกับเจ้าของระบบ**

ข้อมูลสาธิตในข้อ 2 เป็นชุดตั้งต้น ไม่มีสิ่งที่แก้ในเครื่องของเจ้าของระบบ (เช่น สรุปแบบเข้าใจง่ายที่เผยแพร่แล้ว ลิงก์แบบฟอร์มทางราชการ ผลการตรวจสอบที่บันทึกไว้) ·
ถ้าต้องการชุดเดียวกัน ขอไฟล์ `plant_rights_v2-<วันที่>.archive.gz` และ `import-demo-data.ps1` จากเจ้าของระบบ (ไม่ได้เก็บใน git) แล้วรัน:

```powershell
powershell -ExecutionPolicy Bypass -File .\import-demo-data.ps1 -Archive .\plant_rights_v2-<วันที่>.archive.gz
```

คำสั่งนี้ **แทนที่** ข้อมูลในฐานข้อมูล `plant_rights_v2` ทั้งหมด (จะถามยืนยันก่อน) · ทำหลังข้อ 1 แล้วเปิด backend ใหม่

## ไฟล์ในโฟลเดอร์นี้

| ไฟล์ | หน้าที่ |
|---|---|
| `routes.js`, `navigation.js`, `permissions.js` | route, เมนู (Farmer 3 · Admin 7) และสิทธิ์ `plant.*` |
| `config/lookups.js` | กิจกรรม 4 แบบ (ค่าคงที่), ผลการขออนุญาต, สถานะเวอร์ชัน/ข้อกำหนด, ข้อความคำเตือน |
| `services/plantCheckApi.js` | จุดเดียวที่เรียก API ของระบบนี้: `plantCheckApi` (Farmer) และ `plantAdminApi` (Admin) |
| `services/lawCatalog.js` | อ่านรายชื่อกฎหมายจากระบบคลังกฎหมาย (อ่านอย่างเดียว) ถ้าไม่มีระบบนั้นในแอป จะใช้ได้เฉพาะลิงก์ภายนอก |
| `mocks/` | ข้อกำหนดสาธิต (ทุกชื่อมี “(ตัวอย่าง)”), `mockServer.js` (ฝั่ง Farmer), `adminMockServer.js` (ฝั่ง Admin) |
| `views/` | Farmer: หน้าหลัก, ตรวจสอบ 3 ขั้นตอน, ประวัติ, รายละเอียด, พิมพ์ |
| `views/admin/` | Admin: หน้าหลัก (Dashboard) + 8 หน้าจัดการ (ตารางด้านล่าง) |
| `components/` | `CheckResultPanel`, `PermitBadge`, `StateBadge`, `RequirementPicker`, `DraftGate`, `VersionContent` |

## หน้าของ Admin (U8–U13)

| หน้า | Use Case | สิ่งที่ทำได้ |
|---|---|---|
| หน้าหลัก | – | จำนวนข้อกำหนดตามสถานะ · ข้อกำหนดที่ยังไม่มีเอกสาร/แหล่งอ้างอิง · เวอร์ชันที่เผยแพร่ล่าสุดพร้อมวันที่มีผล |
| จัดการข้อกำหนด (+ เพิ่ม/แก้ไข, รายละเอียด) | U8 | รายการ + ค้นหา/กรอง · เพิ่ม (ได้ร่างฉบับที่ 1) · แก้ไขร่าง · ดูทุกเวอร์ชันย้อนหลัง |
| จัดการความสัมพันธ์พืชและกิจกรรม | U9 | พืช (plantId จากทะเบียน) · ทุกพันธุ์หรือเฉพาะพันธุ์ · กิจกรรม 4 แบบ · ประเทศปลายทาง (ข้อกำหนดของประเทศปลายทาง, เลือกหลายประเทศด้วยช่องค้นหา `CountryPicker`) |
| จัดการเอกสารที่จำเป็น | U10 | เพิ่ม/แก้/ลบ/เรียงลำดับเอกสาร · ถามยืนยันถ้าบันทึกโดยไม่มีเอกสาร |
| จัดการแหล่งอ้างอิงกฎหมาย | U11 | แท็บรายการ: เพิ่ม/แก้ (กฎหมายจากระบบคลังกฎหมาย หรือชื่อ + ลิงก์) · แท็บกำหนดให้ข้อกำหนด |
| จัดการเวอร์ชันและวันที่มีผลบังคับใช้ | U12 | timeline เวอร์ชัน · สร้างร่างจากฉบับล่าสุด · ตั้งวันที่มีผล + หมายเหตุ · ยกเลิกร่าง |
| เผยแพร่ข้อกำหนดเวอร์ชันใหม่ | U13 | รายการร่าง → ตรวจก่อนเผยแพร่ (ข้อผิดพลาดห้ามเผยแพร่ · คำเตือนเผยแพร่ได้ · ส่วนที่เปลี่ยน) → ยืนยันการตรวจทาน → เผยแพร่ |

**กติกาเวอร์ชัน (ตกลงใน Phase 3):** ทุกเวอร์ชันเก็บทุกอย่างที่ใช้ตรวจสอบ · เวอร์ชันที่เผยแพร่แล้วแก้ไม่ได้ ·
แก้ไขผ่าน **ร่าง** ได้ครั้งละ 1 ฉบับต่อข้อกำหนด (`DraftGate`) · ใช้ตรวจสอบเฉพาะฉบับที่เผยแพร่แล้วและถึงวันมีผลล่าสุด ·
เผยแพร่ได้เมื่อมีชื่อ เงื่อนไข พืช/กิจกรรม และวันที่มีผลครบ · สถานะเวอร์ชัน (RuleVersion.status) draft → reviewed → published:
ผู้ดูแลยืนยันการตรวจทานก่อนจึงเผยแพร่ได้ · แก้ร่างที่ตรวจทานแล้ว ร่างกลับเป็น draft และต้องตรวจทานใหม่

## กติกาฝั่ง Farmer

ผลรวม “เข้มที่สุดชนะ” · ไม่พบข้อกำหนด → “ไม่พบข้อกำหนดที่เกี่ยวข้อง” (ไม่ใช่ “ไม่ต้องขออนุญาต”) ·
บันทึกผลเป็น snapshot (รวมสำเนาแหล่งอ้างอิง) · เกษตรกรเห็นเฉพาะประวัติของตนเอง · Admin ไม่มีหน้าดูประวัติของเกษตรกร

## Backend (Spring Boot + MongoDB)

โค้ดอยู่ที่ `backend/src/main/java/th/ac/ipm/auth/plantcheck/` (มี README ของตัวเอง) · เลือกได้ใน `frontend/.env.local`:

```
VITE_PLANT_CHECK_USE_MOCK=false             # false = ใช้ backend · true = ข้อมูลสาธิตในเบราว์เซอร์ (ไม่ตั้ง = ตาม VITE_USE_MOCK)
VITE_API_BASE_URL=/api                      # เรียกผ่าน proxy ของ Vite (proxy ตัด header Origin จึงไม่ติด CORS ของทีม)
VITE_API_PROXY_TARGET=http://localhost:8080 # พอร์ตของ backend
```

ทะเบียนพันธุ์พืชยังใช้ข้อมูลสาธิต · รายชื่อประเทศเป็นข้อมูลจริง (ISO 3166-1, 248 ประเทศ ไม่รวมไทย) จาก `GET /api/plant-check/countries`
หรือ `src/shared/data/countries.js` เมื่อไม่ใช้ backend — เลือกด้วย `components/CountryPicker.vue` (ค้นหาชื่อไทย/อังกฤษ/รหัส) · ระบบคลังกฎหมายเลือกแยกด้วย `VITE_LAW_USE_MOCK` · ตัวตนผู้ใช้ส่งเป็น header ชั่วคราว
(`X-User-Name`, `X-User-Role`) จาก `src/shared/services/http.js` จนกว่าระบบจัดการผู้ใช้งานจะตรวจ token ได้

## API (ทุก endpoint ของ Admin ตรวจสิทธิ์ `plant.manage` = Admin · ของ Farmer ตรวจ `plant.check` = Farmer)

| ด้าน | Endpoint |
|---|---|
| Dashboard | `GET /plant-check/admin/summary` |
| ข้อกำหนด (U8) | `GET/POST /plant-check/requirements` · `GET /plant-check/requirements/{id}` |
| ร่าง (U12) | `POST …/{id}/versions` (สร้างร่าง) · `PUT …/{id}/versions/draft` · `DELETE …/{id}/versions/draft` |
| ความสัมพันธ์ / เอกสาร / อ้างอิง (U9–U11) | `PUT …/{id}/versions/draft/applicability` · `…/documents` · `…/references` |
| เผยแพร่ (U13) | `GET /plant-check/requirements/drafts` · `POST …/{id}/versions/draft/review` · `POST …/{id}/versions/draft/publish` (409 ถ้ายังไม่ตรวจทาน) |
| กฎหมายที่อ้างอิงเปลี่ยน | `lawAlerts` ในรายการ/รายละเอียด, `lawChanged` ในภาพรวม (แสดงบนหน้าหลัก, ป้ายในรายการ, กล่องแจ้งเตือนในหน้ารายละเอียด) · `POST …/{id}/law-alerts/reviewed` = ตรวจแล้ว ไม่กระทบ · โหมดข้อมูลจำลองไม่มีประวัติกฎหมาย จึงไม่มีแจ้งเตือน |
| รายการแหล่งอ้างอิง (U11) | `GET/POST /plant-check/legal-references` · `PUT /plant-check/legal-references/{id}` |
| Farmer (U2–U6) | `GET /plant-check/variety-dependence` (`needsVariety` = ข้อกำหนดแยกตามพันธุ์, `varietyStatusMatters` = ขึ้นกับสถานะขึ้นทะเบียน/คุ้มครองของพันธุ์ → ช่องพันธุ์แบบไม่บังคับ) · `POST /plant-check/evaluate` · `POST /plant-check/checks` · `GET /plant-check/checks/me` · `GET /plant-check/checks/{id}` |

## ทดสอบ

`tests/smoke/plant-farmer.smoke.js` (Farmer) และ `tests/smoke/plant-admin.smoke.js` (Admin: เพิ่ม → กำหนดพืช/กิจกรรม →
เอกสาร → แหล่งอ้างอิง → วันที่มีผล → เผยแพร่ → เกษตรกรเห็นผล · แก้ข้อกำหนดที่เผยแพร่แล้วผ่านร่าง · ยกเลิกร่าง)
ต้องเปิด `VITE_DEMO_LOGIN=true` ใน `frontend/.env.local` · ใช้ได้ทั้งข้อมูลสาธิตและ backend (ทดสอบกับ backend ควรเริ่มจากฐานข้อมูลที่เพิ่งใส่ข้อมูลสาธิต
เพราะการทดสอบจะเขียนข้อมูลลงจริง · ล้างได้โดยใช้ฐานข้อมูลใหม่ที่ว่าง หรือลบ collection ของระบบ แล้วเปิด backend ใหม่ — ดู `DATABASE-MAPPING.md`)
