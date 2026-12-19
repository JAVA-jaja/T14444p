# PROJECT SPEC: ระบบ 4 (ทะเบียนพันธุ์พืช) และระบบ 8 (ใบรับรองและต่ออายุ)

โปรเจกต์: T14444 แพลตฟอร์มสารสนเทศสิทธิพันธุ์พืช
ใช้ไฟล์นี้เป็นสเปกหลักสำหรับนักพัฒนาและ AI coding assistant

## 0. กติกาก่อนเขียนโค้ด

1. ต่อยอดจาก repo เดิม **ห้ามสร้างโปรเจกต์หรือ layout ใหม่**
2. อ่าน `README.md`, `frontend/README.md`, `frontend/src/subsystems/index.js`, `frontend/src/shared/` และ `backend/` ก่อน
3. ชื่อไฟล์ ฟังก์ชัน หรือ base package ที่สเปกนี้ไม่ได้ระบุ ให้ยึดตามโค้ดจริง ห้ามเดา
4. ลำดับความสำคัญเมื่อข้อมูลขัดกัน: user story (พฤติกรรม) > โค้ดและ README (โครงสร้างเทคนิค) > สเปกเดิม
5. ข้อความบนหน้าจอเป็นภาษาไทยทั้งหมด
6. ทำทีละ Phase ตามหัวข้อ 12 และให้ผ่านเกณฑ์ก่อนไปต่อ

### 0.1 สิ่งที่ปรับจากสเปกเดิม

| เรื่อง | สเปกเดิม | ใช้ตามนี้ |
|---|---|---|
| Frontend | Pinia, Tailwind, Axios, layout ใหม่ | โครงกลางเดิม: `shared/`, `main.css`, `services/http.js` |
| Auth | header `X-User-*` และ Role Switcher | `Authorization: Bearer <token>` (header เดิมปลอมได้) |
| Role | `OFFICER`, `GENERAL_PUBLIC` | `Verifier`, `Public` |
| Backend / DB | Spring Boot 3.2+, MongoDB 7 | Spring Boot 3.4, MongoDB 8 |
| พื้นหลังหน้า | `#FFF5D1` | `#F7F8F3` (`#FFF5D1` เป็นสี Cream สำหรับเน้น) |
| URL frontend | port 3000 | port 5173 ตอนพัฒนา |
| ไฟล์แนบและหลักฐาน | เปิดสาธารณะที่ `/uploads/**` | ต้องตรวจสิทธิ์ก่อนดาวน์โหลด |
| เพิกถอน | เสนอเพิกถอนเท่านั้น | เพิ่ม `REVOKE` ตาม story 8.4 |
| ต่ออายุ | จบที่ส่งคำร้อง | เพิ่มการพิจารณาและออกใบใหม่ |

## 1. ขอบเขตและ User Story

| ID | บทบาท | ความต้องการ | หน้าจอ | เกณฑ์ยอมรับ |
|---|---|---|---|---|
| 4.1 | Verifier | เพิ่มพันธุ์พืชพร้อมรูปและลักษณะประจำพันธุ์ | S3 | บันทึกแล้วค้นเจอในแคตตาล็อก รูปแสดงได้ ข้อมูลบังคับไม่ครบบันทึกไม่ได้ |
| 4.2 | Verifier | กำหนดสถานะพันธุ์ | S3 | เลือกได้ 3 สถานะ ผู้ใช้เห็นป้ายสถานะและข้อจำกัด |
| 4.3 | Farmer | ค้นหาพันธุ์และดูสถานะ | S1, S2 | ค้นด้วยชื่อหรือรหัส กรองสถานะได้ ไม่พบแสดง "ไม่พบข้อมูลที่ค้นหา" |
| 4.4 | Verifier | ดูประวัติการแก้ไข | S3 | เห็นผู้แก้ เวลา ค่าเดิม และค่าใหม่ |
| 8.1 | Farmer | รับใบรับรอง PDF + QR เมื่ออนุมัติ | S5 | อนุมัติแล้วใบปรากฏในคลังและดาวน์โหลดได้ ภาษาไทยถูกต้อง QR สแกนได้ |
| 8.2 | Public | ตรวจสอบด้วย QR หรือเลขที่ | S4 | ไม่ต้อง login เห็นสถานะปัจจุบัน ใบหมดอายุต้องไม่ขึ้นว่าใช้งานได้ |
| 8.3 | Farmer | ต่ออายุด้วยข้อมูลเดิม | S6 | ข้อมูลถูกกรอกให้ ส่งซ้ำขณะรอพิจารณาไม่ได้ อนุมัติแล้วช่วงรับรองต่อเนื่อง |
| 8.4 | Verifier | ระงับหรือเพิกถอนพร้อมเหตุผล | S7 | ต้องมีเหตุผลและหลักฐาน หน้าตรวจสอบสาธารณะเปลี่ยนสถานะทันที |
| 8.5 | Farmer | ดู ดาวน์โหลด และดูประวัติต่ออายุ | S5 | เห็นเฉพาะใบของตน เห็นสายใบเดิมถึงใบใหม่ |

## 2. สถาปัตยกรรม

| ส่วน | เทคโนโลยี | Local |
|---|---|---|
| Frontend | Vue 3.5, Vite 6, vue-router 4, lucide-vue-next, Sarabun | `http://localhost:5173` |
| Backend | Java 17, Spring Boot 3.4, Maven | `http://localhost:8080` |
| Database | MongoDB 8 (Docker) | `localhost:27017` |
| PDF / QR | OpenPDF, ZXing (`core`, `javase`) | |

```text
frontend/src/subsystems/
  index.js                 ลงทะเบียนระบบย่อย
  plant-registry/          views/ components/ service และ mock
  certificates/            views/ components/ service และ mock
backend/
  <base package เดิม>/     config, controller, dto, service, model, repository
  src/main/resources/fonts/Sarabun-Regular.ttf
```

- เพิ่มระบบย่อยตาม 4 ขั้นใน `frontend/README.md` ไม่แก้ Sidebar, Header หรือ router กลาง
- หน้า `/verify` ต้องเปิดได้โดยไม่ login และไม่มี Sidebar หากโครงกลางไม่รองรับ ให้แจ้งทีมกลางก่อนแก้
- `VITE_API_URL` ถูกเติม `/api` โดยระบบ ดังนั้นใน service น่าจะเรียก `/v1/...` (ตรวจใน `http.js`)
- ใช้ปุ่ม การ์ด ป้าย และตารางจาก `shared/ui` ดูตัวอย่างที่ `/design-system`
- สี: Cream `#FFF5D1`, Olive `#B4BD62`, Sage `#8EBD9D`, Navy `#0D3243` ส่วนสีเตือน `#F59E0B` และอันตราย `#DC2626` ให้เพิ่มเป็นตัวแปรใน `main.css` ถ้ายังไม่มี
- ป้ายสถานะต้องมีข้อความเสมอ ไม่ใช้สีอย่างเดียว

## 3. สิทธิ์และการยืนยันตัวตน

| ความสามารถ | Public | Farmer | Verifier | Admin |
|---|:-:|:-:|:-:|:-:|
| ค้นหาและดูพันธุ์พืช | ✓ | ✓ | ✓ | ✓ |
| เพิ่ม แก้ไข ดูประวัติพันธุ์ | | | ✓ | |
| ตรวจสอบใบรับรอง | ✓ | ✓ | ✓ | ✓ |
| ดูใบของตนและขอต่ออายุ | | ✓ | | |
| ดาวน์โหลด PDF | | เฉพาะของตน | ✓ | |
| จัดการใบรับรองและพิจารณาต่ออายุ | | | ✓ | |

Admin ไม่มีสิทธิ์เขียน เพราะ story 4.x และ 8.x ระบุเจ้าหน้าที่ (ดูหัวข้อ 13)

**สถานะปัจจุบันของระบบ:** backend ออก token ชั่วคราว มีบัญชีเดียวจาก environment และยังไม่ส่ง role ทำให้ผู้ใช้จริงทุกคนเป็น `Public`

**สิ่งที่ต้องมีก่อนต่อ API จริง** (ประสานกับระบบ 1):

1. backend ระบุ `userId`, `name`, `role` จาก token ได้ฝั่ง server
2. ผล login ส่ง `{ token, tokenType, message, role, name }`
3. มีบัญชีทดสอบอย่างน้อย Farmer 2 คน และ Verifier 1 คน (เฉพาะ profile พัฒนา)
4. ไม่มี token หรือ token ผิดตอบ `401` สิทธิ์ไม่พอตอบ `403`
5. ห้ามรับ `role`, `userId`, `farmerId` จาก client เพื่อใช้ตัดสินสิทธิ์

ระหว่างรอ ใช้ `VITE_DEMO_LOGIN=true` กับ `VITE_USE_MOCK=true` (ผู้ใช้สาธิต `verifier`, `farmer`, `public`, `admin`)

## 4. โมเดลข้อมูล

### 4.0 Class Diagram (เฉพาะระบบ 4 และ 8)

ถอดจาก diagram ของทีม คลาสที่มีป้าย `external` เป็นของระบบอื่น

```mermaid
classDiagram
    direction TB
    class PlantVariety {
        +string id PK
        +string name
        +string traits
        +string photoUrl
        +string status
        +timestamp updateAt
        +string plantId FK
    }
    class PlantVarietyHistory {
        +string id PK
        +string changeData
        +timestamp updateAt
        +string varietyId FK
        +string officerId FK
    }
    class Certificate {
        +string id PK
        +date issueDate
        +string revokeReason
        +string qrUrl
        +string pdfUrl
        +string status
        +date expiryDate
        +string applicationId FK
        +string previousCertificateId FK
        +string varietyId FK
        +string farmerId FK
    }
    class CertificateAuditLog {
        +string id PK
        +string action
        +string reason
        +string evidenceUrl
        +timestamp timestamp
        +string officerId FK
        +string certificateId FK
    }
    class User {
        <<external>>
    }
    class Application {
        <<external>>
    }

    PlantVariety "1" -- "0..*" Certificate
    PlantVariety "1" -- "0..*" PlantVarietyHistory
    Application "1" -- "0..1" Certificate
    Certificate "0..1" -- "0..1" Certificate : previous
    Certificate "1" -- "0..*" CertificateAuditLog
    User "1" -- "0..*" Certificate : farmer
    User "1" -- "0..*" PlantVarietyHistory : officer
    User "1" -- "0..*" CertificateAuditLog : officer
```

**การเชื่อมกับระบบอื่นที่เห็นใน diagram รวม** (อ่านจากเส้นในภาพ ให้เจ้าของระบบยืนยัน)

| คลาสภายนอก | เชื่อมกับ |
|---|---|
| `Plant` | `PlantVariety.plantId` |
| `PlantVarietyDetail`, `ProtectionRecord`, `Checklist_Template` | `PlantVariety` |
| `User_Checklist`, `CertificateExpiryReminder`, `ExpiryAlertSchedule`, `CalendarView` | `Certificate` |

**การใช้ diagram คู่กับตารางด้านล่าง**
- ความสัมพันธ์และชื่อคลาสยึดตาม diagram ชื่อ field ในโค้ดใช้ camelCase
- ตารางด้านล่างมี field และ collection ที่ diagram ยังไม่มี แต่จำเป็นต่อ user story เช่น `certificateNumber` (8.2) และ `renewal_requests` (8.3) ควรเพิ่มกลับเข้า diagram รวม
- `photoUrl` ใช้เป็น `photoUrls` เพื่อรองรับหลายรูป และ `changeData` ใช้เป็น object `changedData`
- `evidenceUrl` เก็บเป็น `evidenceFileId` เพราะต้องตรวจสิทธิ์ก่อนดาวน์โหลด
- `pdfUrl` คือ path ดาวน์โหลดที่ต้องตรวจสิทธิ์ ส่วน `qrUrl` คือ URL หน้าตรวจสอบที่ฝังใน QR
- ใบต่ออายุไม่มี `applicationId` และอ้าง `previousCertificateId` แทน ซึ่งต่างจาก diagram ที่กำหนดให้มีคำขอ 1 รายการ (ดูหัวข้อ 13)

### 4.1 `plant_varieties`

| Field | Type | หมายเหตุ |
|---|---|---|
| id | String | `@Id` |
| code | String | บังคับ, unique, เช่น `PV-001` |
| name, plantType, traits | String | บังคับ |
| origin, harvestPeriod, diseaseResistance, legalRestrictions | String | ไม่บังคับ |
| status | Enum | บังคับ: `NATIVE` พันธุ์พื้นเมือง, `NEW_REGISTERED` พันธุ์ใหม่ที่จดทะเบียน, `CONTROLLED` พันธุ์ควบคุม |
| plantId | String | อ้าง `Plant` (ว่างได้จนกว่าระบบเจ้าของข้อมูลจะพร้อม) |
| photoUrls | List&lt;String&gt; | เช่น `/uploads/plants/<uuid>.jpg` |
| createdAt, updatedAt | Instant | ระบบกำหนด |
| version | Long | `@Version` กันการบันทึกทับกัน |

### 4.2 `plant_variety_histories`

`id`, `varietyId` (index), `officerId`, `officerName`, `action` (`CREATE` / `UPDATE` / `STATUS_CHANGE`), `changedData` (`{ field: { old, new } }`), `updatedAt`

บันทึกการเปลี่ยนรูปด้วย และห้ามมี API แก้หรือลบประวัติ

### 4.3 `certificates`

| Field | Type | หมายเหตุ |
|---|---|---|
| id | String | `@Id` |
| certificateNumber | String | unique, `CERT-<ปี พ.ศ.>-<เลข 5 หลัก>` สร้างจาก counter แบบ atomic |
| certificateType | String | ประเภทใบรับรอง จากคำขอ (ระบบ 10 ใช้กรอง) |
| applicationId | String | คำขอต้นทาง, unique เมื่อมีค่า, ว่างสำหรับใบต่ออายุ |
| farmerId (index), farmerName | String | |
| varietyId, varietyName, plantingArea | String | เก็บค่า ณ วันออกใบ |
| status | Enum | เก็บเฉพาะ `ACTIVE`, `SUSPENDED`, `REVOCATION_PENDING`, `REVOKED` |
| issueDate, validFrom, expiryDate | LocalDate | |
| previousCertificateId | String | ใบก่อนต่ออายุ |
| revokeReason, evidenceFileId | String | เมื่อระงับหรือเพิกถอน |
| pdfUrl, qrUrl | String | ดูหัวข้อ 4.0 |
| updatedAt, version | | |

**สถานะที่แสดง (คำนวณตอนอ่าน ห้ามพึ่งค่าที่ค้างในฐานข้อมูล)** ใช้เขตเวลา `Asia/Bangkok` ตรวจตามลำดับ:

| เงื่อนไข | สถานะ | ข้อความ |
|---|---|---|
| status = `REVOKED` | `REVOKED` | ถูกเพิกถอน |
| status = `REVOCATION_PENDING` | `REVOCATION_PENDING` | รอพิจารณาเพิกถอน |
| status = `SUSPENDED` | `SUSPENDED` | ถูกระงับชั่วคราว |
| วันนี้ > expiryDate | `EXPIRED` | หมดอายุ |
| วันนี้ < validFrom | `NOT_YET_VALID` | ยังไม่ถึงวันเริ่มรับรอง |
| เหลือ ≤ 30 วัน | `EXPIRING_SOON` | ใกล้หมดอายุ |
| อื่นๆ | `ACTIVE` | ใช้งานได้ปกติ |

### 4.4 `renewal_requests`

`id`, `previousCertificateId`, `previousCertificateNumber`, `farmerId`, `farmerName`, `varietyId`, `varietyName`, `plantingArea`, `notes`, `attachmentFileIds`, `status` (`PENDING_REVIEW` / `APPROVED` / `REJECTED`), `submittedAt`, `reviewedBy`, `reviewedAt`, `reviewReason`, `newCertificateId`

หนึ่งใบมีคำร้อง `PENDING_REVIEW` ได้ครั้งละ 1 รายการ (บังคับด้วย partial unique index)

### 4.5 `certificate_audit_logs` และ `stored_files`

- audit: `id`, `certificateId`, `officerId`, `officerName`, `action` (`ISSUE`, `SUSPEND`, `PROPOSE_REVOKE`, `REVOKE`, `RENEW`), `reason`, `evidenceFileId`, `timestamp`
- stored_files: `id`, `ownerId`, `category`, `originalName`, `storedName`, `contentType`, `size`, `uploadedAt`

## 5. กฎธุรกิจ

### 5.1 พันธุ์พืช
- รูป: JPG/PNG ไม่เกิน 5MB ต่อไฟล์
- ตอนแก้ไข รูปที่อัปโหลดเป็นการเพิ่ม ลบได้โดยส่ง `removePhotoUrls`
- ไม่มีการลบพันธุ์พืช เพราะใบรับรองอ้างอิงอยู่
- ถ้าไม่มีค่าใดเปลี่ยน ไม่สร้างประวัติ

### 5.2 ออกใบรับรอง (รับจากระบบ 7)
- ระบบ 7 เรียก `CertificateIssuanceService.issue(applicationId, farmerId, farmerName, certificateType, varietyId, plantingArea, validFrom, expiryDate)` เมื่ออนุมัติ
- เรียกซ้ำด้วย `applicationId` เดิม ต้องคืนใบเดิม ไม่ออกใบใหม่
- ระยะเวลารับรองให้ผู้เรียกกำหนด ห้าม hardcode
- PDF สร้างเมื่อกดดาวน์โหลด จึงแสดงสถานะ ณ เวลาที่สร้าง

### 5.3 ต่ออายุ
- ขอได้เมื่อสถานะ `ACTIVE`, `EXPIRING_SOON` หรือ `EXPIRED` และยังไม่มีใบต่ออายุหรือคำร้องค้าง
- `SUSPENDED`, `REVOCATION_PENDING`, `REVOKED` ขอไม่ได้
- ผู้ใช้แก้ได้เฉพาะ `plantingArea`, `notes`, ไฟล์แนบ ข้อมูลอื่น server ดึงจากใบเดิม
- ไฟล์แนบ: PDF/JPG/PNG ไม่เกิน 10MB ต่อไฟล์
- ตอนอนุมัติ ตรวจสถานะใบเดิมอีกครั้ง ถ้าถูกระงับหรือเพิกถอนแล้วให้ปฏิเสธการอนุมัติ (`409`)
- อนุมัติแล้วสร้างใบใหม่ที่มี `previousCertificateId` โดย `validFrom` = วันถัดจากวันหมดอายุเดิม หรือวันอนุมัติถ้าหมดอายุไปแล้ว เจ้าหน้าที่ระบุ `expiryDate`
- ปฏิเสธต้องระบุเหตุผล

### 5.4 ระงับและเพิกถอน
- ทุก action ต้องมี `reason` และไฟล์ `evidence` (PDF/JPG/PNG ไม่เกิน 10MB)

| Action | จากสถานะที่เก็บ | เป็น |
|---|---|---|
| `SUSPEND` | `ACTIVE` | `SUSPENDED` |
| `PROPOSE_REVOKE` | `ACTIVE`, `SUSPENDED` | `REVOCATION_PENDING` |
| `REVOKE` | `ACTIVE`, `SUSPENDED`, `REVOCATION_PENDING` | `REVOKED` (ย้อนกลับไม่ได้ ต้องมีกล่องยืนยัน) |

การเปลี่ยนสถานะนอกตารางตอบ `409`

### 5.5 ความปลอดภัย
- รูปพันธุ์พืชเปิดสาธารณะได้ ส่วนไฟล์แนบและหลักฐาน**ห้าม**อยู่ใต้ static path
- ตั้งชื่อไฟล์ใหม่ด้วย UUID ตรวจชนิดจากเนื้อไฟล์ ไม่เชื่อนามสกุลอย่างเดียว
- ทุก endpoint ที่มี `{id}` ของ Farmer ต้องตรวจความเป็นเจ้าของ
- หน้าตรวจสอบสาธารณะคืนเฉพาะ field ในหัวข้อ 6.2 และควรจำกัดจำนวนครั้ง เพราะเลขที่ใบเรียงลำดับและเดาได้

## 6. REST API (prefix `/api/v1`)

### 6.1 ระบบ 4

| Method | Path | สิทธิ์ | รายละเอียด |
|---|---|---|---|
| GET | `/plant-varieties?search=&status=&plantType=` | Public | ค้นชื่อหรือรหัส ไม่สนตัวพิมพ์ ต้อง escape อักขระ regex |
| GET | `/plant-varieties/{id}` | Public | ไม่พบ `404` |
| POST | `/plant-varieties` | Verifier | multipart: `data` (JSON), `photos` → `201` |
| PUT | `/plant-varieties/{id}` | Verifier | multipart: `data` (รวม `version`, `removePhotoUrls`), `photos` |
| GET | `/plant-varieties/{id}/histories` | Verifier | ใหม่ไปเก่า |

### 6.2 ระบบ 8

| Method | Path | สิทธิ์ | รายละเอียด |
|---|---|---|---|
| GET | `/certificates/verify/{number}` | Public | `certificateNumber, farmerName, varietyName, issueDate, validFrom, expiryDate, status` |
| GET | `/certificates/my?statusGroup=` | Farmer | `ALL`, `ACTIVE`, `EXPIRING_SOON`, `INACTIVE` |
| GET | `/certificates/my/renewals` | Farmer | คำร้องของตน |
| GET | `/certificates/{id}/history` | Farmer (เจ้าของ), Verifier | สายใบรับรองเดิมและใหม่ |
| GET | `/certificates/{id}/pdf` | Farmer (เจ้าของ), Verifier | `application/pdf` แบบ attachment |
| GET | `/certificates/{id}/renewal-prefill` | Farmer (เจ้าของ) | ข้อมูลตั้งต้น |
| POST | `/certificates/{id}/renew` | Farmer (เจ้าของ) | multipart: `plantingArea`, `notes`, `attachments` → `201` |
| GET | `/certificates/admin?search=&status=` | Verifier | `{ kpi: { total, expiringOrPending, suspendedOrRevoked }, items }` |
| GET | `/certificates/renewals?status=` | Verifier | คิวคำร้องต่ออายุ |
| POST | `/certificates/renewals/{id}/decision` | Verifier | `{ decision: APPROVE\|REJECT, expiryDate, reason }` |
| POST | `/certificates/{id}/status-action` | Verifier | multipart: `action`, `reason`, `evidence` |
| GET | `/certificates/{id}/audit-logs` | Verifier | ใหม่ไปเก่า |
| GET | `/files/{fileId}` | เจ้าของ, Verifier | ดาวน์โหลดไฟล์แนบหรือหลักฐาน |

นิยาม KPI: `expiringOrPending` = จำนวนใบที่ใกล้หมดอายุหรือมีคำร้องรอพิจารณา (ไม่นับซ้ำ), `suspendedOrRevoked` = `SUSPENDED` + `REVOCATION_PENDING` + `REVOKED`

หน้ารายการให้รองรับ `page` และ `size` โดย response ของรายการคือ `{ items, page, size, total }`

### 6.3 รูปแบบ Error

```json
{ "timestamp": "2026-12-04T13:00:00+07:00", "status": 400,
  "message": "กรุณากรอกข้อมูลสำคัญให้ครบถ้วน", "errors": { "name": "ต้องระบุชื่อพันธุ์พืช" } }
```

| กรณี | HTTP | ข้อความ |
|---|---|---|
| ข้อมูลพันธุ์ไม่ครบ | 400 | กรุณากรอกข้อมูลสำคัญให้ครบถ้วน |
| รหัสพันธุ์ซ้ำ | 409 | รหัสพันธุ์พืชนี้มีอยู่แล้ว |
| บันทึกทับกัน | 409 | ข้อมูลถูกแก้ไขโดยผู้อื่น กรุณาโหลดใหม่ |
| รูปไม่ถูกต้อง | 400 | ไฟล์รูปภาพไม่รองรับหรือขนาดเกินกำหนด (รองรับ JPG/PNG ไม่เกิน 5MB) |
| ไฟล์แนบไม่ถูกต้อง | 400 | ไฟล์เอกสารแนบไม่ถูกต้อง กรุณาอัปโหลดไฟล์ PDF หรือ JPG/PNG ขนาดไม่เกิน 10MB |
| ไม่มีเหตุผลหรือหลักฐาน | 400 | กรุณาระบุเหตุผลและแนบหลักฐานประกอบให้ครบถ้วน |
| มีคำร้องค้าง | 409 | ใบรับรองนี้มีคำร้องต่ออายุที่รอพิจารณาแล้ว |
| สถานะไม่อนุญาต | 409 | สถานะปัจจุบันไม่สามารถดำเนินการนี้ได้ |
| ไม่พบพันธุ์ | 404 | ไม่พบข้อมูลพันธุ์พืช |
| ไม่พบใบรับรอง | 404 | ไม่พบข้อมูลใบรับรองนี้ |

ตั้ง `spring.servlet.multipart.max-file-size=10MB`, `max-request-size=20MB` และแปลง error ขนาดเกินเป็นข้อความข้างต้น

## 7. หน้าจอ

ทุกหน้าต้องมีสถานะ กำลังโหลด, ว่าง และผิดพลาด

| # | Route | สิทธิ์ | องค์ประกอบ |
|---|---|---|---|
| S1 | `/plants` | ทุกคน | ช่องค้นหา, ตัวกรอง ทั้งหมด/พื้นเมือง/จดทะเบียนใหม่/ควบคุม, การ์ดรูป ชื่อ ป้ายสถานะ |
| S2 | `/plants/:id` | ทุกคน | Breadcrumb, แกลเลอรี, รหัส ชนิด แหล่งกำเนิด ข้อจำกัด ลักษณะ การเก็บเกี่ยว ความต้านทานโรค |
| S3 | `/admin/plants` | Verifier | ตาราง, ปุ่ม "+ เพิ่มพันธุ์พืชใหม่", modal เพิ่ม/แก้ไข, แผงประวัติ (ว่าง: "ยังไม่มีการเปลี่ยนแปลงข้อมูล") |
| S4 | `/verify`, `/verify/:certNumber` | ทุกคน | ช่องกรอกเลขที่, ปุ่มสแกน QR, แถบสถานะ, ข้อมูลสาธารณะ |
| S5 | `/my-certificates` | Farmer | แท็บ ทั้งหมด/ใช้งานอยู่/ใกล้หมดอายุ/หมดอายุหรือถูกระงับ, ดาวน์โหลด, ขอต่ออายุ, ประวัติ (ว่าง: "คุณยังไม่มีใบรับรองในระบบ") |
| S6 | `/my-certificates/:id/renew` | Farmer | ข้อมูลเดิมแบบอ่านอย่างเดียว, พื้นที่ หมายเหตุ, ลากวางไฟล์, ยกเลิก/ยืนยัน |
| S7 | `/admin/certificates` | Verifier | KPI 3 ใบ, ค้นหาและกรอง, ระงับ/เสนอเพิกถอน/เพิกถอน, แท็บคำร้องต่ออายุ, ประวัติการดำเนินการ |

- ดาวน์โหลดไฟล์ต้องเรียกผ่านตัวเรียก API ที่ส่ง token แล้วบันทึกเป็น blob (ลิงก์ธรรมดาจะได้ `401`)
- การสแกนด้วยกล้องใช้ `html5-qrcode` ได้ และต้องกรอกเลขที่แทนได้เสมอ กล้องในเบราว์เซอร์ต้องใช้ HTTPS หรือ localhost
- ออกแบบ desktop เป็นหลัก แต่ S4 ต้องใช้บนมือถือได้ดี

## 8. PDF และ QR

- หัวเอกสาร: "ใบรับรองมาตรฐานพันธุ์พืช (ระบบเกษตรไทย)"
- ข้อมูล: เลขที่, ผู้ได้รับรอง, พันธุ์พืช, พื้นที่เพาะปลูก, วันออกใบ, วันเริ่มรับรอง, วันหมดอายุ, สถานะ, วันเวลาที่สร้างไฟล์
- วันที่แสดงเป็น พ.ศ. (เก็บในฐานข้อมูลเป็น ค.ศ.)
- ฝังฟอนต์ Sarabun ด้วย `BaseFont.IDENTITY_H`, `BaseFont.EMBEDDED`
- ทดสอบสระและวรรณยุกต์ซ้อน เช่น "ผู้ ที่ ปั้น ฟื้น" ด้วยตา การฝังฟอนต์อย่างเดียวอาจยังวางตำแหน่งไม่ถูก
- QR ขนาดอย่างน้อย 150×150 ชี้ไป `${FRONTEND_BASE_URL}/verify/{certificateNumber}` พร้อมคำอธิบาย "สแกน QR Code เพื่อตรวจสอบสถานะใบรับรอง"

## 9. จุดเชื่อมต่อกับระบบอื่น

| ระบบ | สิ่งที่แลกเปลี่ยน |
|---|---|
| 1 ผู้ใช้ | `userId`, `name`, `role` จาก token |
| 3, 5, 6 | อ้าง `varietyId` จากทะเบียนพันธุ์ |
| 7 อนุมัติคำขอ | เรียก `CertificateIssuanceService.issue(...)` |
| 9 แจ้งเตือน | event เมื่อออกใบ เปลี่ยนสถานะ ผลต่ออายุ และอ่าน `expiryDate` เพื่อเตือน 30, 14, 7 วัน |
| 10 รายงาน | อ่านข้อมูลใบรับรองตามช่วงเวลา พื้นที่ ประเภท (`plantingArea` เป็นข้อความอิสระ ต้องตกลงเรื่องจังหวัด/อำเภอ) |

ระหว่างระบบ 7 ยังไม่พร้อม ใช้ข้อมูล seed

## 10. ข้อมูลตั้งต้น (เฉพาะ profile พัฒนา เมื่อ collection ว่าง)

| รหัส | ชื่อ | ชนิด | สถานะสาธิต |
|---|---|---|---|
| PV-001 | ข้าวหอมมะลิ 105 | ข้าว | NATIVE |
| PV-002 | ข้าวโพดหวานไฮบริกซ์ 3 | ข้าวโพด | NEW_REGISTERED |
| PV-003 | มันสำปะหลัง เกษตรศาสตร์ 50 | มันสำปะหลัง | NATIVE |
| PV-004 | ทุเรียนหมอนทองคัดพิเศษ | ผลไม้ | CONTROLLED |
| PV-005 | กัญชงพันธุ์อาร์พีเอฟ 3 | พืชควบคุม | CONTROLLED |

สถานะและชนิดเป็นข้อมูลสมมติสำหรับทดสอบ ไม่ใช่ข้อมูลอ้างอิงทางกฎหมาย

- ประวัติตัวอย่างของ PV-004 และ PV-005
- `FARMER-001` นายสมชาย ใจดี: `CERT-2569-00124` (ใช้งานได้), `00125` (ใกล้หมดอายุ), `CERT-2568-00089` (หมดอายุ), `CERT-2569-00130` (ระงับ)
- `FARMER-002` นางมาลี รักษ์ดิน: `CERT-2569-00140`, `00141`
- กำหนดวันหมดอายุ**สัมพัทธ์กับวันที่ seed** เพื่อให้สถานะสาธิตไม่เพี้ยนตามเวลา
- ตั้ง counter ให้เริ่มหลังเลข seed

## 11. การรันและตั้งค่า

```bash
cd backend && docker compose up -d     # MongoDB (คัดลอก .env.example เป็น .env ก่อน)
mvn spring-boot:run                    # ต้องตั้ง AUTH_USERNAME, AUTH_PASSWORD
cd ../frontend && npm install && npm run dev
```

| ตัวแปร | ค่าพัฒนา |
|---|---|
| `MONGODB_URI` | ตาม `application.properties` |
| `PORT` | `8080` |
| `FRONTEND_ORIGIN` | `http://localhost:5173` |
| `UPLOAD_DIR` (ใหม่) | `./uploads` |
| `FRONTEND_BASE_URL` (ใหม่) | `http://localhost:5173` |
| `VITE_API_URL` | `http://localhost:8080` |
| `VITE_USE_MOCK` | `true` จนกว่า API พร้อม |
| `VITE_DEMO_LOGIN` | `false` เมื่อใช้ API จริง |

- ถ้าจะสแกน QR ด้วยมือถือ `localhost` ใช้ไม่ได้ ต้องตั้ง `FRONTEND_BASE_URL` เป็นที่อยู่ที่มือถือเข้าถึงได้
- `VITE_USE_MOCK` ใช้ร่วมหลายระบบ ตรวจผลกระทบกับทีมอื่นก่อนเปลี่ยน
- เพิ่ม `uploads/` ใน `.gitignore`

## 12. แผนงานและ Definition of Done

**Phase 0: เตรียม**
- [ ] อ่านโค้ดตามหัวข้อ 0 และรันโปรเจกต์เดิมได้
- [ ] ตกลงเรื่อง token/role กับระบบ 1

**Phase 1: ระบบ 4 (Sprint 1)**
- [ ] S1–S3 ทำงานด้วย mock
- [ ] API, validation, ประวัติ, อัปโหลดรูป, seed
- [ ] ต่อ API จริง ผ่านเกณฑ์ 4.1–4.4

**Phase 2: ระบบ 8 (Sprint 2)**
- [ ] ออกใบ, คำนวณสถานะ, ตรวจสอบสาธารณะ
- [ ] คลังใบ, PDF + QR
- [ ] ต่ออายุและพิจารณาคำร้อง
- [ ] ระงับ/เพิกถอน และ audit log
- [ ] ผ่านเกณฑ์ 8.1–8.5

**Phase 3: Deploy (ทำเมื่อทีมกลางต้องการ)**
- [ ] Dockerfile, Nginx (`try_files`, proxy `/api` และรูปสาธารณะ, `client_max_body_size 20M`), CI รัน `mvn test`, `npm ci`, `npm run build`

**การทดสอบขั้นต่ำ**
- [ ] สถานะใบ: วันหมดอายุพอดี, เหลือ 30 และ 31 วัน, เลยหนึ่งวัน
- [ ] Farmer A เข้าถึงใบและไฟล์ของ Farmer B ไม่ได้
- [ ] ไม่มี token ได้ `401`, role ผิดได้ `403`
- [ ] ออกใบซ้ำและส่งต่ออายุซ้ำไม่เกิดข้อมูลซ้ำ
- [ ] ไฟล์ผิดชนิดหรือเกินขนาดถูกปฏิเสธ
- [ ] `mvn test` และ `npm run build` ผ่าน

## 13. เรื่องที่ทีมต้องยืนยัน (มีค่าเริ่มต้นให้ทำต่อได้)

| คำถาม | ค่าเริ่มต้นในสเปกนี้ |
|---|---|
| ใบต่ออายุต้องมี `Application` ใหม่หรือไม่ | ไม่ต้อง |
| Admin แก้พันธุ์หรือจัดการใบได้หรือไม่ | ไม่ได้ |
| Verifier เพิกถอนเองได้ หรือต้องมีผู้อนุมัติอีกคน | เพิกถอนเองได้ |
| ยกเลิกการระงับอย่างไร (ไม่มีใน user story) | ยังไม่ทำ |
| การพิจารณาต่ออายุอยู่ระบบ 7 หรือ 8 | ระบบ 8 |
| "ใกล้หมดอายุ" กี่วัน | 30 วัน |
| หน้าสาธารณะแสดงชื่อเต็มเกษตรกรได้หรือไม่ | แสดงตามสเปกเดิม ควรตรวจกับข้อกำหนดคุ้มครองข้อมูลส่วนบุคคล |
