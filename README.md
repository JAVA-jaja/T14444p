# T14 — แพลตฟอร์มสารสนเทศสิทธิพันธุ์พืช

แพลตฟอร์มเดียวสำหรับระบบงาน 10 ระบบ แยก frontend และ backend สำหรับพัฒนาต่อ
หน้าเข้าสู่ระบบทำตามภาพอ้างอิง และมีโครงหน้ากลาง (Sidebar, Header, สิทธิ์ตาม Role, ดีไซน์กลาง) ให้ทุกทีมใช้ร่วมกัน

| ส่วน | เทคโนโลยี | เปิดที่ |
|---|---|---|
| `frontend/` | Vue 3.5 + Vite 6 + vue-router 4 + lucide-vue-next · ฟอนต์ Sarabun | `http://localhost:5173` |
| `backend/` | Java 17 + Spring Boot 3.4 REST API | `http://localhost:8080/api/auth/login` |
| ฐานข้อมูล | MongoDB 8 (Docker) | `localhost:27017` |

## งานที่ส่งใน branch นี้ (Sprint 1)

**ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม** (ระบบที่ 5) · เกษตรกรเลือกชนิดพืชและกิจกรรม แล้วระบบแสดงว่าต้องขออนุญาตหรือไม่
พร้อมเงื่อนไข เอกสารที่ต้องเตรียม และกฎหมายที่อ้างอิง · ผู้ดูแลระบบจัดการข้อกำหนด เวอร์ชัน และเผยแพร่ (Use Case U1–U13)

| ส่วน | ที่อยู่ |
|---|---|
| หน้าเว็บของระบบ | `frontend/src/subsystems/plant-activity/` — **README ของระบบ: วิธีรัน, Use Case ↔ หน้าเว็บ, API, การทดสอบ** |
| backend ของระบบ | `backend/src/main/java/th/ac/ipm/auth/plantcheck/` (มี README) |
| ตารางกลางและการใส่ข้อมูลเริ่มต้น | `backend/src/main/java/th/ac/ipm/auth/platform/` · ข้อมูลจริงสำหรับฐานข้อมูลใหม่ `backend/src/main/resources/seed-data/plant-check/` |
| ทดสอบ | `backend/unit test/` (unit test ครบทุก use case ของ 2 ระบบ) · `backend/src/test/java/` (`mvn test`) · เทสของระบบยื่นคำขอและตรวจคำขอต้องมี MongoDB ถ้าตั้งรหัสไว้ ให้ตั้ง `TEST_MONGODB_URI` ก่อน · `frontend/tests/` (`npm run test:unit`) |

**รันเร็ว (PowerShell, จากโฟลเดอร์บนสุด):** `docker compose -f backend/compose.yaml up -d` →
ใน `backend`: `$env:MONGODB_URI = "mongodb://T14DB:T14MongoDB@localhost:27017/plant_rights_v2?authSource=admin"; mvn spring-boot:run` →
ใน `frontend`: `Copy-Item .env.plant-check.example .env.local; npm install; npm run dev` → เปิด `http://localhost:5173/plant`
เข้าสู่ระบบด้วยบัญชีทดสอบในหัวข้อ “บัญชีทดสอบ” ด้านล่าง (แสดงในหน้าเข้าสู่ระบบด้วย) · รายละเอียดอยู่ใน README ของระบบ

ส่วนที่เหลือของไฟล์นี้อธิบายแพลตฟอร์มกลางของทีม (โครงหน้า, การเข้าสู่ระบบ, ดีไซน์กลาง)

## โครงสร้าง

```
frontend/                     Vue 3 + Vite (รายละเอียด: frontend/README.md)
  src/App.vue, main.js         โครงหน้า (Sidebar + Header) และเริ่มแอป
  src/router/                  รวม route ของทุกระบบ + route guard
  src/shared/                  ส่วนกลางที่ทุกทีมใช้ร่วมกัน
    views/LoginView.vue          หน้าเข้าสู่ระบบ (/login)
    layout/                      Sidebar, Header, Breadcrumb
    auth/                        session, role, สิทธิ์, route guard
    services/http.js             เรียก API + ส่ง token
    ui/                          ปุ่ม การ์ด ป้าย ตาราง ฯลฯ
  src/subsystems/              ระบบย่อยของแต่ละทีม (ลงทะเบียนใน subsystems/index.js)
  src/assets/styles/main.css   สีและตัวแปร CSS กลาง
backend/                      Java 17 + Spring Boot
  .../config                   CORS และ application configuration
  .../controller               HTTP endpoints และ error handling
  .../dto                      request/response models
  .../service                  authentication logic
  compose.yaml                 MongoDB สำหรับพัฒนาในเครื่อง
```

## สิ่งที่ต้องมีในเครื่อง

- Node.js 18 ขึ้นไป (frontend)
- Java 17 ขึ้นไป และ Maven (backend)
- Docker (ถ้าจะใช้ MongoDB)

## เริ่มระบบ

### 1. Frontend

```bash
cd frontend
npm install          # ต้องรันใหม่ทุกครั้งที่ package.json เปลี่ยน
npm run dev          # http://localhost:5173
npm run build        # ไฟล์สำหรับ deploy ใน frontend/dist/
```

ค่าเริ่มต้น หน้าเข้าสู่ระบบเรียก backend จริงที่ `http://localhost:8080/api/auth/login` จึงต้องเปิด backend ด้วย

**ดูหน้าเว็บโดยไม่ต้องมี backend (ผู้ใช้สาธิต):** สร้างไฟล์ `frontend/.env.local` ใส่

```
VITE_DEMO_LOGIN=true
```

แล้วรัน `npm run dev` ใหม่ · ชื่อผู้ใช้ `admin`, `verifier`, `farmer` หรือ `public` รหัสผ่านอะไรก็ได้ · ลบไฟล์นี้เมื่อจะกลับไปใช้ login จริง

### 2. Backend

`cd backend` แล้วรัน `mvn spring-boot:run` ได้เลย ไม่ต้องตั้งบัญชีเอง: backend มีบัญชีทดสอบ 4 บทบาทให้ (ดู “บัญชีทดสอบ”)

ตัวอย่างบน Windows PowerShell (เปิดที่พอร์ต 8090 แทน 8080):

```powershell
cd backend
$env:PORT="8090"; mvn spring-boot:run
```

| ตัวแปร | ค่าเริ่มต้น | ความหมาย |
|---|---|---|
| `AUTH_TEST_ACCOUNTS_ENABLED` | `true` | `false` ปิดบัญชีทดสอบ 4 บทบาท (ต้องปิดในระบบจริง) |
| `AUTH_USERNAME`, `AUTH_PASSWORD` | `admin` / `adminT14` | บัญชีสำรองอีก 1 บัญชี เข้าสู่ระบบเป็น Admin |
| `PORT` | `8080` | port ของ backend |
| `FRONTEND_ORIGIN` | `http://localhost:5173` | ที่อยู่ frontend ที่อนุญาต (CORS) ใช้เมื่อหน้าเว็บเรียก backend ตรง ๆ · ถ้าเรียกผ่าน proxy ของ Vite (`VITE_API_BASE_URL=/api`) ไม่ต้องตั้ง |
| `MONGODB_URI` | ดู `application.properties` | ที่อยู่ MongoDB |

### 3. MongoDB

ในโฟลเดอร์ `backend` รัน `docker compose up -d` (ใช้บัญชีตั้งต้น `T14DB` ซึ่งตรงกับ `application.properties`) · ถ้าจะเปลี่ยนรหัสผ่าน ให้คัดลอก `.env.example` เป็น `.env` ก่อนเปิดครั้งแรก แล้วตั้ง `MONGODB_URI` ให้ตรงกัน
ฐานข้อมูลจะเก็บข้อมูลไว้ใน Docker volume ชื่อ `mongodb_data` และ Spring Boot เชื่อมต่อผ่าน `MONGODB_URI`
(ค่าเริ่มต้นสำหรับ local development ตั้งไว้ใน `application.properties`) · บัญชีผู้ใช้เก็บใน `user_accounts` และการเข้าสู่ระบบเก็บใน `auth_sessions` ·
ฐานข้อมูลที่ยังว่างจะได้ข้อมูลเริ่มต้นของทีมอัตโนมัติ (ดู `backend/src/main/resources/seed-data/README.md`)

## ตั้งค่า frontend (`frontend/.env.local`, ดู `frontend/.env.example`)

| ตัวแปร | ค่าเริ่มต้น | ความหมาย |
|---|---|---|
| `VITE_DEMO_LOGIN` | `false` | `false` เข้าสู่ระบบผ่าน backend จริง · `true` ผู้ใช้สาธิต ไม่ต้องมี backend |
| `VITE_API_URL` | `http://localhost:8080` | ที่อยู่ backend (ระบบเติม `/api` ให้) |
| `VITE_USE_MOCK` | `true` | ข้อมูลของระบบย่อย: `true` ใช้ข้อมูลสาธิต · `false` เรียก API จริง |
| `VITE_PLANT_REGISTRY_USE_MOCK` | ตาม `VITE_USE_MOCK` | `false` พืช/พันธุ์ที่ระบบต่าง ๆ ใช้ อ่านจาก backend |
| `VITE_USERS_USE_MOCK` | ตาม `VITE_USE_MOCK` | `false` เรียก backend ของหน้าจัดการผู้ใช้/สิทธิ์/ประวัติ · ต้องตั้ง `VITE_API_BASE_URL=/api` เพื่อผ่าน Vite proxy |

## การเข้าสู่ระบบ

### บัญชีทดสอบ

ใช้ได้เมื่อรัน backend ในเครื่อง (`AUTH_TEST_ACCOUNTS_ENABLED=true` เป็นค่าตั้งต้น) และแสดงในหน้าเข้าสู่ระบบด้วย:

| บทบาท | ชื่อผู้ใช้ | รหัสผ่าน |
|---|---|---|
| ผู้ดูแลระบบ (Admin) | `admin@t14.test` | `AdminT14!2026` |
| ผู้ตรวจสอบข้อมูล (Verifier) | `verifier@t14.test` | `VerifierT14!2026` |
| เกษตรกร (Farmer) | `farmer@t14.test` | `FarmerT14!2026` |
| บุคคลทั่วไป (Public) | `public@t14.test` | `PublicT14!2026` |

ถ้าผู้ใช้เปลี่ยนรหัสผ่านในหน้าโปรไฟล์ รหัสผ่านใหม่จะใช้แทนรหัสผ่านในตาราง · บัญชีที่ถูกระงับเข้าสู่ระบบไม่ได้ ·
บัญชีและรหัสผ่านเหล่านี้ใช้ทดสอบในเครื่องเท่านั้น ห้ามใช้ในระบบจริง

### ขั้นตอน

1. หน้า `/login` ส่ง `POST /api/auth/login` พร้อม `{ username, password, remember }`
2. backend ตอบ `{ token, tokenType, message }` · frontend เก็บ token ที่ `sessionStorage 'plant-rights-token'`
3. ขึ้นข้อความ "เข้าสู่ระบบสำเร็จ" แล้วเข้าหน้าแพลตฟอร์ม (หรือหน้าที่ผู้ใช้ตั้งใจจะเปิด)
4. ทุก API หลังจากนั้นส่ง `Authorization: Bearer <token>` · ถ้า backend ตอบ 401 จะออกจากระบบอัตโนมัติ

**Role:** Admin (ผู้ดูแลระบบ) · Verifier (ผู้ตรวจสอบข้อมูล) · Farmer (เกษตรกร) · Public (บุคคลทั่วไป)
backend ตรวจบทบาทจาก token ที่ออกตอนเข้าสู่ระบบทุกครั้ง (เก็บใน `auth_sessions` อายุ 12 ชั่วโมง หรือ 7 วันเมื่อเลือกจดจำ) ไม่เชื่อบทบาทที่หน้าเว็บส่งมา; Google OAuth จะใช้ role จากบัญชีที่ผูกกับอีเมลนั้น หรือ `Public` สำหรับบัญชีใหม่

### Google OAuth (Spring Boot)

- ตั้ง environment ของ process ที่รัน backend: `GOOGLE_OAUTH_ENABLED=true`, `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, `FRONTEND_ORIGIN=http://localhost:5174`.
- ใน Google Cloud เพิ่ม Authorized redirect URI `http://localhost:8080/login/oauth2/code/google`.
- ปุ่ม Google เริ่มที่ `http://localhost:8080/oauth2/authorization/google`; หลังยืนยัน backend จะกลับมาที่หน้า callback ของ frontend และสร้าง/เชื่อมบัญชีด้วยอีเมลที่ Google ยืนยันแล้ว
- เก็บ client secret ใน environment เท่านั้น ห้ามใส่ใน `application.properties` หรือ commit ลง Git

## ดีไซน์กลาง

ฟอนต์ **Sarabun** ทั้งระบบ · สีหลัก: Cream `#FFF5D1` · Olive `#B4BD62` · Sage `#8EBD9D` · Navy `#0D3243` · พื้นหลัง `#F7F8F3`
ตัวอย่างสี ปุ่ม การ์ด ป้ายสถานะทั้งหมด: เปิดหน้า `/design-system` · ตัวแปร CSS อยู่ใน `frontend/src/assets/styles/main.css`

## ทีมที่จะเพิ่มระบบย่อย

ทำตาม `frontend/README.md` หัวข้อ “เพิ่มระบบย่อยของทีม” (4 ขั้น) — สร้างโฟลเดอร์ `frontend/src/subsystems/<ชื่อระบบ>/`
แล้วเพิ่ม 1 รายการใน `frontend/src/subsystems/index.js` · ไม่ต้องแก้ Sidebar, Header หรือ router กลาง

## ปัญหาที่พบบ่อย

| อาการ | วิธีแก้ |
|---|---|
| `Failed to resolve import "vue-router"` | รัน `npm install` ในโฟลเดอร์ `frontend` |
| "ไม่สามารถเชื่อมต่อระบบได้ กรุณาลองใหม่อีกครั้ง" | backend ยังไม่เปิด, port ไม่ตรง หรือ CORS ไม่ตรง — ตรวจ `VITE_API_URL` และ `FRONTEND_ORIGIN` |
| "ชื่อผู้ใช้หรือรหัสผ่านไม่ถูกต้อง" | ใช้ชื่อผู้ใช้แบบอีเมล เช่น `farmer@t14.test` และรหัสผ่านจาก “บัญชีทดสอบ” · ถ้าเคยเปลี่ยนรหัสผ่านในหน้าโปรไฟล์ ให้ใช้รหัสผ่านใหม่ |
| port 8080 ถูกโปรแกรมอื่นใช้ | รัน backend ด้วย `PORT=8081` และตั้ง `VITE_API_URL=http://localhost:8081` ใน `frontend/.env.local` |
| Vite เปิดที่ 5174 แทน 5173 | มี frontend อื่นเปิดค้างอยู่ — ปิดตัวเดิม หรือแก้ `FRONTEND_ORIGIN` ให้ตรง |
| login ได้แต่เข้าหน้าระบบย่อยไม่ได้ (403) | บัญชีนั้นไม่มีสิทธิ์ใช้หน้านี้ — เข้าด้วยบัญชีทดสอบของบทบาทที่ต้องการ |
| เข้าสู่ระบบแล้วเด้งกลับหน้า login | ใช้ login สาธิตกับ backend จริง — ตั้ง `VITE_DEMO_LOGIN=false` และ `VITE_USE_MOCK=false` |

## ประวัติการเปลี่ยนแปลง

- **2026-12-03** — เพิ่มโครงหน้ากลาง (Sidebar, Header, route guard, Role) และดีไซน์กลาง · ย้ายหน้า login ไป `frontend/src/shared/views/LoginView.vue`
  (ทำงานเหมือนเดิม) · เพิ่ม `vue-router` · รายละเอียดใน `frontend/README.md` หัวข้อ “สิ่งที่เปลี่ยนจาก main เดิม”

> ค่าบัญชี MongoDB เริ่มต้นมีไว้เพื่อพัฒนาในเครื่องเท่านั้น ห้ามใช้ค่าเหล่านี้ในระบบจริง ควรกำหนด `MONGO_ROOT_USERNAME`, `MONGO_ROOT_PASSWORD` และ `MONGODB_URI` ให้ตรงกันผ่าน environment ที่ปลอดภัย
>
> ก่อนนำขึ้นใช้งานจริง ต้องปิดบัญชีทดสอบ (`AUTH_TEST_ACCOUNTS_ENABLED=false`) และตั้ง `AUTH_USERNAME` / `AUTH_PASSWORD` ใหม่หรือเลิกใช้บัญชีสำรองนี้
> จุดเชื่อมต่อยืนยันตัวตนใน backend เป็นโครงเริ่มต้นและออก token ชั่วคราวเมื่อกำหนดบัญชีผ่าน environment variables แล้ว ควรเปลี่ยนเป็น identity store และ signed session token ก่อนนำขึ้นใช้งานจริง


## การตั้งค่าส่งอีเมลแจ้งเตือน (ระบบย่อยที่ 9)

### ทดสอบในเครื่อง (dev - Mailpit)
1. รัน Mailpit: `docker compose up -d mailpit`
2. เปิดดูอีเมลได้ที่ `http://localhost:8025`

### ใช้งานจริง (prod - SMTP เช่น Gmail App Password)
ตั้งค่า environment variables ก่อนรัน backend ด้วย profile `prod`:
```powershell
$env:SPRING_PROFILES_ACTIVE="prod"
$env:MAIL_HOST="smtp.gmail.com"
$env:MAIL_PORT="587"
$env:MAIL_USERNAME="your-email@gmail.com"
$env:MAIL_PASSWORD="your-16-char-app-password"
$env:MAIL_FROM="your-email@gmail.com"
$env:MAIL_SMTP_AUTH="true"
$env:MAIL_SMTP_STARTTLS="true"
mvn spring-boot:run
```
