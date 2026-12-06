# Backend: ระบบคลังกฎหมายและมาตรฐาน (ระบบที่ 10)

Spring Boot + MongoDB · package `th.ac.ipm.auth.lawrepo` (อยู่ใต้ `th.ac.ipm.auth` เพื่อให้ `PlantRightsApplication`
ของทีมสแกนเจอโดยไม่ต้องแก้ไฟล์ของทีม) · ไม่ได้แก้ไฟล์อื่นของ backend

| โฟลเดอร์ | หน้าที่ |
|---|---|
| `model/` | `Law` (ข้อมูลหลัก + ทุกเวอร์ชันในเอกสารเดียว), `LawVersion`, `PlantLink`, `Topic`, `LawSummary`, `Verification`, `EditRecord`, `SearchLog` |
| `repository/` | Spring Data MongoDB |
| `service/LawRules` | ค่าที่เลือกได้ (ประเภท สถานะ ความสัมพันธ์กับพืช ผลการตรวจสอบ) และรูปแบบวันที่/ลิงก์ |
| `service/LawService` | 3.1 ข้อมูลหลัก · 3.2 เวอร์ชัน · 3.6 ผลการตรวจสอบ · 3.8 หัวข้อและการเชื่อมโยงพืช — ทุกการแก้ไขบันทึกประวัติ (`revision_history`) |
| `service/SearchService` | 3.3–3.4 ค้นหา (คำค้นในชื่อ/เนื้อหา/สรุป + ตัวกรอง) และบันทึกประวัติการค้นหาของผู้ใช้ |
| `service/LawImportService`, `ocs/` | นำเข้ากฎหมายจริงจากฐานข้อมูลกฎหมายของ**สำนักงานคณะกรรมการกฤษฎีกา** (ด้านล่าง) |
| `service/LawDemoDataSeeder` | ใส่ข้อมูลสาธิตเมื่อฐานข้อมูลว่าง ชุดเดียวกับหน้าเว็บ (ปิดด้วย `app.law-repository.seed-demo=false`) · ไม่ใส่ถ้าฐานข้อมูลมีเครื่องหมาย `app_settings/demo-data` ว่าลบข้อมูลสาธิตแล้ว · ปกติไม่ได้ใช้ เพราะ `../platform/SeedDataLoader` ใส่ข้อมูลจริงจาก `seed-data/law-repository/` ก่อน (ปิดด้วย `SEED_DATA=false`) |
| `web/LawRepositoryController` | ทุก endpoint (ด้านล่าง) |

ใช้ร่วมกับระบบตรวจสอบข้อกำหนดฯ ใน `../platform/`: `CurrentUser` (ผู้ใช้ชั่วคราวจาก header), `PlantDirectory`
(ทะเบียนพืชจำลอง), `Sequences` (เลข id ต่อเนื่องแบบ atomic), `ConflictHandler` (แก้ไขชนกัน → 409)

## Collections ใน MongoDB (ฐานข้อมูล `plant_rights_v2` บนเครื่องนี้)

ตามตารางในเอกสารรวม database (1 ตาราง = 1 collection, คลาสใน `db/`, อ่าน/เขียนผ่าน `store/`):
`laws` · `law_versions` · `law_topics` · `law_plants` · `topics` · `law_summaries` · `verification_history` · `revision_history` ·
`search_logs` · `app_sequences` (ใช้ร่วม) — รายละเอียดฟิลด์และฟิลด์ที่เพิ่ม: `DATABASE-MAPPING.md`

## API (ทุก path ขึ้นต้นด้วย `/api/law-repository`)

| สิทธิ์ | Method + Path |
|---|---|
| ผู้ที่เข้าสู่ระบบ | `GET /laws` · `GET /topics` · `GET /verifications` · `POST /laws/search` · `GET /search-logs/me` · ค้นหาโดยไม่มีเงื่อนไขเลย → 400 |
| Admin / Verifier / Farmer | `GET /summaries` (Public ได้รายการว่าง) |
| Admin | `GET /edits` (Role อื่นได้รายการว่าง) |
| Admin | `POST /laws` · `PUT /laws/{id}` · `PUT /laws/{id}/versions/{no}/content` · `PATCH /laws/{id}/versions/{no}` · `POST /laws/{id}/versions` |
| Admin | `PUT /laws/{id}/versions/{no}/summary` (body `{sections:[{title, body}]}` · สรุปกลับเป็น Pending) |
| Admin | `POST /topics` · `PUT /topics/{id}` · `POST/DELETE /laws/{lawId}/topics` · `POST/DELETE /laws/{lawId}/plants` |
| Admin / Verifier | `POST /verifications` |
| Admin | `GET /import/ocs/search?q=&page=` · `GET /import/ocs/document?id=` · `POST /import/ocs` (body `{timelineId, type, status, description, lawId, changeNote}` · `lawId` ว่าง = กฎหมายใหม่ · มี = เวอร์ชันใหม่ของกฎหมายนั้น) |

ข้อผิดพลาดตอบเป็น `{ "message": "ข้อความภาษาไทย" }` (400 ข้อมูลไม่ถูกต้อง · 401 ไม่ได้เข้าสู่ระบบ · 403 ไม่มีสิทธิ์ ·
404 ไม่พบ · 409 ซ้ำ/ถูกแก้ไขโดยผู้ใช้อื่น)

## นำเข้ากฎหมายจากสำนักงานคณะกรรมการกฤษฎีกา (OCS)

- ค้นหา: `POST https://www.ocs.go.th/searchlaw/indexs/list_table_search` (พระราชบัญญัติ/พระราชกำหนด ฉบับปัจจุบันและรอมีผล ค้นจากชื่อ · ผลค้นหาแต่ละรายการมี `childrens` = กฎกระทรวงที่ออกตามกฎหมายนั้น ส่งต่อเป็น `regulations` และเปิด/นำเข้าด้วย document เดียวกัน)
- เนื้อหา: `POST https://searchlaw.ocs.go.th/ocs-api/public/doc/getLawDoc` ได้ JSON แยกเป็นส่วน (มาตรา หมวด …) แต่ละส่วนเป็น HTML
  → `ocs/OcsParser` แปลงเป็นข้อความธรรมดา เรียงตาม `sectionSeq` แล้วต่อเชิงอรรถไว้ท้าย
- **สองที่อยู่นี้ไม่ใช่ API ที่เผยแพร่อย่างเป็นทางการ** เป็นที่อยู่ที่หน้าเว็บของ OCS เรียกเอง อาจเปลี่ยนได้ (เปลี่ยนที่อยู่ได้ด้วย
  `lawrepo.ocs.search-url`, `lawrepo.ocs.document-url`) · ดึงเฉพาะตอนที่ Admin กดค้นหา/ดูเนื้อหา/นำเข้า ไม่มีการดึงทั้งเว็บ
- ตอนนำเข้า backend ดึงเนื้อหาใหม่เอง (ไม่เชื่อข้อความที่หน้าเว็บส่งมา) · ชื่อซ้ำ → 409 · OCS ล่ม/ตอบผิดรูปแบบ → 502 · ไม่พบเอกสาร → 404
- กฎหมายที่นำเข้า: แหล่งที่มา “สำนักงานคณะกรรมการกฤษฎีกา (searchlaw.ocs.go.th)” · ลิงก์ไปหน้าเอกสาร · ฉบับที่ 1 = วันที่ประกาศ +
  วันที่ข้อความฉบับนั้นมีผล · ประวัติการแก้ไข 1 รายการ (“เพิ่มกฎหมาย”) · **ยังไม่ได้ตรวจสอบ** จนกว่า Verifier จะบันทึกผล ·
  หัวข้อ พืช และสรุป Admin เพิ่มเอง
- TLS: `www.ocs.go.th` ไม่ส่ง intermediate certificate “GlobalSign GCC R46 OV TLS CA 2025” มาด้วย (เบราว์เซอร์หาเองได้ Java หาไม่ได้)
  จึงแนบไฟล์ `resources/lawrepo/globalsign-gcc-r46-ov-tls-ca-2025.pem` (ใช้ได้ถึง 2029-06-23) และ `ocs/OcsTrust` ใช้ร่วมกับ root ของ JDK
  เฉพาะการเรียก OCS (ใส่เมื่อ root ของ JDK เซ็นรับรองจริงเท่านั้น · ยังตรวจใบรับรองตามปกติ) ถ้า OCS แก้ฝั่งเซิร์ฟเวอร์แล้วลบไฟล์นี้ได้
- ประเภทที่เสนอให้: ชื่อขึ้นต้นด้วย พระราชบัญญัติ / กฎกระทรวง / ประกาศ (อย่างอื่น Admin เลือกเอง)
- ไม่รองรับ: ประกาศกรม (อยู่ที่เว็บกรมวิชาการเกษตรเป็นไฟล์ PDF) · ราชกิจจานุเบกษาและ law.go.th (มี Cloudflare กันบอท) · มาตรฐาน มกษ. ของ มกอช.
  (robots.txt ห้ามดึงอัตโนมัติ) → ให้ Admin เพิ่มเองที่หน้า “จัดการข้อมูลกฎหมาย”

## ⚠️ ตัวตนผู้ใช้ (ชั่วคราว)

เหมือนระบบตรวจสอบข้อกำหนดฯ: หน้าเว็บส่ง `X-User-Name` (URL-encoded) และ `X-User-Role` — **ปลอมได้ ใช้ระหว่างพัฒนาเท่านั้น**
เมื่อระบบจัดการผู้ใช้งานและสิทธิ์เข้าถึงตรวจ token ได้ ให้แก้เฉพาะ `platform/CurrentUser.from()`

## วิธีรันและทดสอบ

ดู `../plantcheck/README.md` (backend ตัวเดียวกัน) · unit test: `mvn test` (`src/test/java/th/ac/ipm/auth/lawrepo/`)
