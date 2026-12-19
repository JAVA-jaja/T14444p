# ระบบคลังกฎหมายและมาตรฐาน (ระบบที่ 10)

URL ทั้งหมดอยู่ใต้ `/law` · ข้อมูลโหลดครั้งเดียวผ่าน `LawDataGate.vue` (และโหลดใหม่หลังบันทึกทุกครั้ง)

## วิธีรันระบบนี้ในเครื่อง

ทำตามขั้นตอนเดียวกับระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม (`../plant-activity/README.md` → “วิธีรันระบบนี้ในเครื่อง”) ·
ทั้งสองระบบใช้ backend และฐานข้อมูลเดียวกัน และไฟล์ `frontend/.env.plant-check.example` ตั้งค่าให้ทั้งสองระบบแล้ว (`VITE_LAW_USE_MOCK=false`) ·
ฐานข้อมูลว่างจะได้ข้อมูลจริงชุดเดียวกับของทีมอัตโนมัติ (กฎหมายที่นำเข้าจากกฤษฎีกา เวอร์ชัน สรุปภาษาง่าย หัวข้อ ผลการตรวจสอบ จาก `backend/src/main/resources/seed-data/law-repository/`; ตั้ง `$env:SEED_DATA = "false"` ถ้าต้องการข้อมูลสาธิตแบบเดิม) · เปิด `http://localhost:5173/law` แล้วเข้าสู่ระบบด้วยบัญชีทดสอบ `admin@t14.test`, `verifier@t14.test`, `farmer@t14.test` หรือ `public@t14.test` (รหัสผ่านแสดงในหน้าเข้าสู่ระบบ และใน README หลัก หัวข้อ “บัญชีทดสอบ”)

## ไฟล์ในโฟลเดอร์นี้

| ไฟล์ | หน้าที่ |
|---|---|
| `routes.js` | route ทุกหน้า (ลูกของ `LawDataGate`) + redirect จาก URL เดิมที่ไม่มี `/law` |
| `navigation.js` | เมนูตาม Role (Admin 14 · Verifier 6 · Farmer 5 · Public 4) และการ์ดทางลัดหน้าหลัก |
| `permissions.js` | สิทธิ์ `law.*` ตามตารางที่ตกลง (อ้างอิง FR/UC) |
| `services/lawRepositoryApi.js` | จุดเดียวที่เรียก API ของระบบนี้ (ทุก path ขึ้นต้นด้วย `/law-repository`) |
| `store/repository.js` | ข้อมูลกลางของระบบ + ฟังก์ชันอ่าน + actions |
| `mocks/` | ข้อมูลสาธิตและ mock server (ใช้เมื่อ `VITE_LAW_USE_MOCK=true`) |
| `components/LawDataNotice.vue` | ป้าย “ข้อมูลสาธิต” บนหน้าหลัก (ข้อความตามโหมดที่ใช้) |
| `views/`, `components/` | หน้าและ component เฉพาะระบบ |

## Backend (Spring Boot + MongoDB)

โค้ดอยู่ที่ `backend/src/main/java/th/ac/ipm/auth/lawrepo/` (มี README ของตัวเอง) · เลือกได้ใน `frontend/.env.local`:

```
VITE_LAW_USE_MOCK=false                     # false = ใช้ backend · true = ข้อมูลสาธิตในเบราว์เซอร์ (ไม่ตั้ง = ตาม VITE_USE_MOCK)
VITE_API_BASE_URL=/api                      # เรียกผ่าน proxy ของ Vite (proxy ตัด header Origin จึงไม่ติด CORS ของทีม)
VITE_API_PROXY_TARGET=http://localhost:8080 # พอร์ตของ backend
```

ฐานข้อมูลว่างจะได้ข้อมูลจริงของทีม (ตัวบทที่นำเข้าจากสำนักงานคณะกรรมการกฤษฎีกา) จาก `backend/src/main/resources/seed-data/law-repository/` ·
ข้อมูลสาธิตชุดเดียวกับ `mocks/seed.js` (ชื่อกฎหมายมี “(ตัวอย่าง)”) ใช้เฉพาะเมื่อตั้ง `SEED_DATA=false` · backend รู้ชื่อและบทบาทผู้ใช้จาก token ที่ได้ตอนเข้าสู่ระบบเท่านั้น
(ต้องใช้ `VITE_DEMO_LOGIN=false`)

## ยังไม่ได้เชื่อมต่อ

| ส่วน | สถานะ |
|---|---|
| ทะเบียนพืช | backend อ่านจากตารางกลาง Plant และพันธุ์ของระบบทะเบียนพันธุ์พืช · หน้าเว็บเรียก `/api/plant-registry` เมื่อ `VITE_PLANT_REGISTRY_USE_MOCK=false` ไม่เช่นนั้นใช้ `src/shared/mocks/plantRegistry.js` |

**จัดการสรุปกฎหมาย** (Admin, `admin/summaries`): เพิ่ม/แก้/ลบ/เรียงหัวข้อของสรุปแต่ละเวอร์ชัน · `PUT /law-repository/laws/{id}/versions/{no}/summary`
· บันทึกแล้วสรุปกลับเป็น “รอตรวจสอบ” และลงประวัติการแก้ไข (ประเภท “แก้ไขสรุป”) · ค้นหาโดยไม่มีเงื่อนไข backend ตอบ 400

**นำเข้ากฎหมายจากกฤษฎีกา** (Admin, `admin/import`, `views/admin/ImportOcsView.vue`): ค้นหาชื่อพระราชบัญญัติ/พระราชกำหนดที่
searchlaw.ocs.go.th (กฎกระทรวงที่ออกตามกฎหมายนั้นแสดงใต้ชื่อ กดดูเนื้อหาแล้วนำเข้าได้แบบเดียวกัน) → ดูเนื้อหาฉบับเต็ม → นำเข้าเป็นกฎหมายใหม่ (เลือกประเภท/สถานะ ระบบเสนอให้) หรือเป็นเวอร์ชันใหม่ของกฎหมายที่มีอยู่ ·
ใช้ได้เฉพาะเมื่อต่อ backend (mock ตอบข้อความแจ้ง) · กฎหมายที่นำเข้าเป็น**ข้อมูลจริง** ต้องผ่านการตรวจสอบก่อนใช้อ้างอิง ·
รายละเอียดและข้อจำกัด: README ของ backend หัวข้อ “นำเข้ากฎหมายจากสำนักงานคณะกรรมการกฤษฎีกา”

## ทดสอบ

`tests/smoke/law-repository.smoke.js` (เมนูและสิทธิ์ทั้ง 4 Role + ทุก flow) ใช้ได้ทั้งข้อมูลสาธิตและ backend ·
ข้อมูลสาธิตกลับเป็นค่าเริ่มต้นเมื่อรีเฟรชหน้า · กับ backend การทดสอบเขียนข้อมูลลงจริง ควรเริ่มจากฐานข้อมูลที่เพิ่งใส่ข้อมูลสาธิต
(ใช้ฐานข้อมูลใหม่ที่ว่าง หรือลบ collection ของระบบ แล้วเปิด backend ใหม่ — ดู `DATABASE-MAPPING.md`) · สวิตช์ “จำลองการบันทึก/ค้นหาล้มเหลว” ใช้ได้เฉพาะข้อมูลสาธิต
