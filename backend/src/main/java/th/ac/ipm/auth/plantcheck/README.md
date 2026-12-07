# Backend: ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม (ระบบที่ 5)

Spring Boot + MongoDB · package `th.ac.ipm.auth.plantcheck` (อยู่ใต้ `th.ac.ipm.auth` เพื่อให้ `PlantRightsApplication`
ของทีมสแกนเจอโดยไม่ต้องแก้ไฟล์ของทีม) · ไม่ได้แก้ไฟล์อื่นของ backend

| โฟลเดอร์ | หน้าที่ |
|---|---|
| `model/` | `Requirement` (ข้อกำหนด + ทุกเวอร์ชันในเอกสารเดียว), `RequirementVersion`, `Applicability`, `RequiredDocument`, `LegalReference`, `SavedCheck` |
| `repository/` | Spring Data MongoDB |
| `service/RequirementRules` | กติกาเวอร์ชัน: ฉบับที่ใช้ตรวจสอบ, สถานะเวอร์ชัน/ข้อกำหนด, ตรวจก่อนเผยแพร่ |
| `service/CheckService` | ฝั่งเกษตรกร U2–U6: จับคู่ข้อกำหนด, สร้างผล, บันทึก snapshot, ประวัติของตนเอง |
| `service/AdminService` | ฝั่งผู้ดูแล U8–U13: ทุกการแก้ไขลงที่ **ร่าง** เท่านั้น เวอร์ชันที่เผยแพร่แล้วแก้ไม่ได้ |
| `../platform/PlantDirectory` | ชื่อพืช พันธุ์ (สถานะขึ้นทะเบียน/คุ้มครองจาก ProtectionRecord) และประเทศ — อ่านจากตารางกลาง Plant, PlantVariety, Country, ProtectionType, ProtectionRecord (`../platform/master/`; พืช พันธุ์ ทะเบียน = **ข้อมูลสาธิต** ชุดเดียวกับหน้าเว็บ จนกว่าเจ้าของตารางจะรับไป · Country = ข้อมูลจริง ISO 3166-1 248 ประเทศ ไม่รวมไทย จาก `CountryReference`) · แปลงรหัสประเทศ ↔ Country.CountryId (ใช้ร่วมกับระบบคลังกฎหมาย) |
| `../platform/CurrentUser` | ผู้ใช้และบทบาท — **ชั่วคราว** อ่านจาก header (ด้านล่าง) |
| `../platform/Sequences` | เลข id ต่อเนื่อง (R11, PR-011, REF-6 …) แบบ atomic ใน collection `app_sequences` — บันทึกพร้อมกันไม่ได้ id ซ้ำ |
| `../platform/ConflictHandler` | สองคนแก้ข้อกำหนดเดียวกันพร้อมกัน (`@Version rev`) → 409 “ข้อมูลนี้ถูกแก้ไขโดยผู้ใช้อื่นระหว่างนั้น …” |
| `service/DemoDataSeeder` | ใส่ข้อมูลสาธิตเมื่อฐานข้อมูลว่าง (ปิดด้วย `PLANT_CHECK_SEED_DEMO=false`) · ปกติไม่ได้ใช้ เพราะ `../platform/SeedDataLoader` ใส่ข้อมูลจริงจาก `seed-data/plant-check/` ก่อน (ปิดด้วย `SEED_DATA=false`) · ไม่ใส่ถ้าฐานข้อมูลมีเครื่องหมาย `app_settings/demo-data` (`platform/DemoDataMark`) ว่าลบข้อมูลสาธิตแล้ว |
| `web/` | `PlantCheckController` (Farmer) · `PlantAdminController` (Admin) |

## Collections ใน MongoDB (ฐานข้อมูล `plant_rights_v2` บนเครื่องนี้)

ตามตารางในเอกสารรวม database (1 ตาราง = 1 collection, คลาสใน `db/`, อ่าน/เขียนผ่าน `service/RuleStore` และ `service/CheckStore`):
`rules` · `rule_versions` · `rule_scopes` · `rule_documents` · `required_documents` · `legal_references` · `check_records` ·
`check_results` · `requirement_results` · `app_sequences` (ใช้ร่วม)

## API (ทุก path ขึ้นต้นด้วย `/api/plant-check`)

| สิทธิ์ | Method + Path | Use Case |
|---|---|---|
| ทุกคนที่เข้าสู่ระบบ | `GET /countries` → `[{code, name, nameEn}]` ตาราง Country เรียงตามชื่อไทย (ใช้ในหน้าตรวจสอบและหน้า Admin) | U3, U9 |
| Farmer | `GET /variety-dependence?plantId=&activity=` → `{needsVariety, varietyStatusMatters}` (ข้อกำหนดแยกตามพันธุ์ / ขึ้นกับสถานะคุ้มครองของพันธุ์ ทั้งสองกรณีหน้าตรวจสอบจะให้เลือกพันธุ์ กรณีหลังไม่บังคับ) · `POST /evaluate` (ส่งออก: `countryCode` ต้องอยู่ในตาราง Country ไม่งั้น 400) | U2–U4 |
| Farmer | `POST /checks` (server ตรวจซ้ำจาก input แล้วเก็บผลของ server) · `GET /checks/me` · `GET /checks/{id}` | U5–U7 |
| Admin | `GET /admin/summary` | หน้าหลัก |
| Admin | `GET/POST /requirements` · `GET /requirements/{id}` | U8 |
| Admin | `POST /requirements/{id}/versions` · `PUT/DELETE /requirements/{id}/versions/draft` | U12 |
| Admin | `PUT /requirements/{id}/versions/draft/applicability` · `/documents` · `/references` | U9–U11 |
| Admin | `GET /requirements/drafts` · `POST /requirements/{id}/versions/draft/review` (draft → reviewed) · `POST /requirements/{id}/versions/draft/publish` (reviewed → published, ไม่งั้น 409) | U13 |
| Admin | แจ้งเตือนกฎหมายเปลี่ยน: `lawAlerts` ในรายการ/รายละเอียด และ `lawChanged` ใน `GET /admin/summary` — กฎหมายที่ฉบับที่ใช้อยู่อ้างอิงมีฉบับใหม่ ถูกแก้ข้อมูล หรือถูกยกเลิกในคลังกฎหมายหลังเผยแพร่ (`LawChangeAlerts`) · `POST /requirements/{id}/law-alerts/reviewed` = ยืนยันว่าไม่กระทบ (409 ถ้าไม่มีอะไรต้องตรวจ) ถ้ากระทบให้สร้างร่างฉบับใหม่ | – |
| Admin | `GET/POST /legal-references` · `PUT /legal-references/{id}` | U11 |

ข้อผิดพลาดตอบเป็น `{ "message": "ข้อความภาษาไทย" }` ผ่าน `ApiExceptionHandler` ของทีม (400 ข้อมูลไม่ครบ ·
401 ไม่ได้เข้าสู่ระบบ · 403 ไม่มีสิทธิ์ · 404 ไม่พบ · 409 ขัดกับกติกาเวอร์ชัน หรือถูกแก้ไขโดยผู้ใช้อื่น)

## API เพิ่มเติมของหน้าจัดการผู้ใช้งานและทะเบียนพืช

Backend มี API รองรับหน้าจอ `frontend/src/subsystems/users/` และบริการอ้างอิงพืชที่ใช้ร่วมกัน:

| สิทธิ์ | Method + Path | การทำงาน |
|---|---|---|
| Admin | `GET/POST /api/users` · `PUT /api/users/{id}` | อ่าน/สร้าง/แก้บัญชี; email ไม่ซ้ำ |
| Admin | `PATCH /api/users/{id}/status` `{status, reason}` | `active`, `suspended`, `disabled` พร้อม audit log |
| Admin | `GET/PUT /api/users/roles` | อ่าน/บันทึกตารางระบบที่แต่ละบทบาทเข้าถึงได้ |
| Admin | `GET /api/users/audit` | audit log ล่าสุดไม่เกิน 1,000 รายการ |
| ผู้ใช้ที่เข้าสู่ระบบ | `GET/PUT /api/users/me` | อ่าน/แก้โปรไฟล์ตามชื่อที่ backend ระบุตัวตนได้ |
| ผู้ใช้ที่เข้าสู่ระบบ | `GET /api/plant-registry/plants`, `GET /api/plant-registry/plants/{id}` | อ่านทะเบียนพืช |
| ผู้ใช้ที่เข้าสู่ระบบ | `GET /api/plant-registry/plants/{id}/varieties`, `GET /api/plant-registry/varieties/{id}/status` | อ่านพันธุ์และสถานะขึ้นทะเบียน/คุ้มครอง |

ข้อมูลบัญชีตัวอย่าง 5 รายการถูกเพิ่มเฉพาะเมื่อ collection `user_accounts` ว่าง และเก็บแยกจาก credential login; audit เก็บใน `user_audit`, ตารางสิทธิ์เก็บใน `role_access`.
การยืนยันตัวตนของแอปยังใช้ header ชั่วคราว `X-User-Name`/`X-User-Role` ตามข้อจำกัดด้านล่าง; endpoint เหล่านี้จึงยังไม่ควรเปิดสู่ production จนกว่าจะเปลี่ยนเป็นการตรวจ token ฝั่ง server.

## ⚠️ ตัวตนผู้ใช้ (ชั่วคราว)

Login ของทีมยังไม่บอกว่าใครเป็นใครและมีบทบาทอะไร หน้าเว็บจึงส่ง header `X-User-Name` (URL-encoded) และ
`X-User-Role` (`Admin` / `Farmer`) มาด้วย — **ปลอมได้ ใช้ระหว่างพัฒนาเท่านั้น** เมื่อระบบจัดการผู้ใช้งานและสิทธิ์เข้าถึง
ตรวจ token ได้แล้ว ให้แก้เฉพาะ `platform/CurrentUser.from()` และลบ `getIdentity` ใน `frontend/src/shared/auth/session.js`

## วิธีรัน

```powershell
cd backend
docker compose up -d                       # MongoDB (ต้องเปิด Docker Desktop)
$env:MONGODB_URI = "mongodb://T14DB:T14MongoDB@localhost:27017/plant_rights_v2?authSource=admin"
mvn spring-boot:run                        # พอร์ต 8080 (เปลี่ยนด้วย $env:PORT = "8090" ถ้า 8080 ไม่ว่าง)
mvn test                                   # unit test ของทั้ง 2 ระบบ (ไม่ต้องใช้ MongoDB)
```

backend ตัวนี้มีทั้งระบบนี้และระบบคลังกฎหมายและมาตรฐาน (`../lawrepo/`) · ล้างกลับเป็นข้อมูลชุดเริ่มต้น: ใช้ฐานข้อมูลใหม่ที่ว่าง (ได้ข้อมูลจริงจาก `seed-data/` · ถ้าตั้ง `SEED_DATA=false` จะได้ข้อมูลสาธิต)
(เปลี่ยนชื่อฐานข้อมูลใน `MONGODB_URI`) หรือลบ collection ของ 2 ระบบแล้วเปิด backend ใหม่

หน้าเว็บ (`frontend/.env.local`):

```
VITE_PLANT_CHECK_USE_MOCK=false   # ระบบนี้ใช้ backend · ระบบอื่นยังใช้ข้อมูลสาธิต
VITE_LAW_USE_MOCK=false           # ระบบคลังกฎหมายใช้ backend
VITE_API_BASE_URL=/api            # ผ่าน proxy ของ Vite (ไม่ต้องแก้ CORS ของทีม)
VITE_API_PROXY_TARGET=http://localhost:8080
```
