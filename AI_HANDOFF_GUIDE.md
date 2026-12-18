# AI Handoff & Context Guide: ระบบยื่นคำขอและระบบตรวจสอบอนุมัติสิทธิพันธุ์พืช

> เอกสารนี้สรุปบริบททั้งหมดของโปรเจกต์สำหรับใช้ส่งต่อให้ AI ใน **Antigravity IDE** เพื่อให้เข้าใจภาพรวม ขอบเขตงานที่ได้รับมอบหมาย สถาปัตยกรรมฐานข้อมูล/คลาส โค้ด Backend และโค้ด Frontend UI ที่ทำไว้แล้ว รวมถึงแนวทางพัฒนาต่อ

---

## 1. ภาพรวมโปรเจกต์ (Project Overview)

- **ชื่อแพลตฟอร์ม:** แพลตฟอร์มสารสนเทศสิทธิพันธุ์พืช (`แพลตฟอร์มสารสนเทศสิทธิพันธุ์พืช`)
- **วัตถุประสงค์:** ระบบตรวจสอบสถานะและข้อมูลสิทธิในพันธุ์พืชสำหรับเกษตรกร รวบรวมข้อกฎหมายและระยะเวลาคุ้มครอง รวมถึงการยื่นคำขอรับรอง/ขึ้นทะเบียน และการตรวจสอบอนุมัติคำขอ
- **โครงสร้างแพลตฟอร์ม:** ประกอบด้วย 10 ระบบย่อย (กำหนดไว้ใน `frontend/src/shared/config/platform.js`)
- **Git Branch ปัจจุบัน:** `B6711504`
- **ตำแหน่งโปรเจกต์:** `D:\Se\121126system\T14444p`

### ระบบย่อยที่ผู้พัฒนาได้รับมอบหมาย (2 ระบบหลัก)
1. **ระบบที่ 3: ระบบยื่นคำขอรับรองและขึ้นทะเบียน** (`Index 1` ใน `SUBSYSTEMS`, `APPLICATION_SUBSYSTEM = 1`)
   - **สถานะ:** พัฒนา **Frontend + Backend + MongoDB** ใช้งานได้จริงแล้ว
   - **ขอบเขต:** เกษตรกร/ผู้ยื่นคำขอ สร้างแบบร่าง (`DRAFT`), กรอกข้อมูลพันธุ์พืช (`PlantVarietyDetail`), แนบเอกสาร (`Documents`), ยื่นคำขอ (`SUBMITTED`), ติดตามสถานะและประวัติ (`StatusLogs`), แก้ไขคำขอที่ถูกส่งกลับ (`NEED_REVISION`), และยกเลิกคำขอ (`CANCELLED`)
2. **ระบบที่ 4: ระบบตรวจสอบและอนุมัติคำขอ** (`Index 6` ใน `SUBSYSTEMS`: `ระบบตรวจสอบและอนุมัติคำขอ`)
   - **สถานะ:** พัฒนา **Frontend + Backend + MongoDB** เชื่อมต่อกับระบบที่ 3 ใช้งานได้จริงแล้ว
   - **ขอบเขต:** เจ้าหน้าที่/ผู้ดูแลระบบ มอบหมายงานตรวจ (`TaskAssignment`), ตรวจสอบเอกสารและคุณสมบัติ (`InspectionRecord`), สั่งแก้ไข (`NEED_REVISION`), อนุมัติหรือปฏิเสธ (`ApprovalDecision` → `APPROVED` / `REJECTED`), และจัดประเภทเหตุผลปฏิเสธเอกสาร (`DocumentRejectType`)

### สรุป Use Cases ของทั้ง 2 ระบบ

#### ระบบที่ 3: ระบบยื่นคำขอรับรองและขึ้นทะเบียน *(Actor: เกษตรกร / ผู้ยื่นคำขอ)* — **พัฒนาแล้ว**
| รหัส | Use Case | รายละเอียดการทำงาน & Endpoint ที่เกี่ยวข้อง |
| :--- | :--- | :--- |
| **UC3.1** | บันทึกร่างคำขอ (Save Draft) | กรอกข้อมูลบางส่วนแล้วบันทึกเป็นสถานะ `DRAFT` ผ่าน `POST /api/applications` (`submitNow=false`) |
| **UC3.2** | ยื่นคำขอรับรองและขึ้นทะเบียน (Submit Application) | กรอกข้อมูล 4 ขั้นตอน (ประเภทคำขอ/ผู้ยื่น, ข้อมูลพันธุ์พืช, แนบไฟล์ผ่าน `POST /api/applications/files`, ตรวจสอบและส่ง) แล้วบันทึกเป็น `SUBMITTED` (`submitNow=true`) |
| **UC3.3** | ค้นหาและดูรายการคำขอ (List & Filter Applications) | แสดงรายการคำขอทั้งหมด พร้อมค้นหาและกรองตามประเภท/สถานะ (`GET /api/applications?q=&type=&status=`) |
| **UC3.4** | ดูรายละเอียดและติดตามสถานะ (View Application Detail) | ดูข้อมูลพันธุ์พืช เปิดดูไฟล์เอกสารแนบ และติดตามประวัติสถานะ `StatusLogs` (`GET /api/applications/{id}`) |
| **UC3.5** | แก้ไขคำขอ / ยื่นแก้ไขใหม่ (Edit & Resubmit) | แก้ไขคำขอในสถานะ `DRAFT` หรือ `NEED_REVISION` แล้วบันทึกหรือส่งใหม่ (`PUT /api/applications/{id}`) |
| **UC3.6** | ยกเลิกคำขอ (Cancel Application) | ยกเลิกคำขอพร้อมกรอกเหตุผล (`POST /api/applications/{id}/cancel` → สถานะ `CANCELLED`) |

#### ระบบที่ 4: ระบบตรวจสอบและอนุมัติคำขอ *(Actor: ผู้ดูแลระบบ / เจ้าหน้าที่ตรวจสอบ / ผู้อนุมัติ)* — **พัฒนาแล้ว**
| รหัส | Use Case | รายละเอียดการทำงาน & คลาสที่เกี่ยวข้อง |
| :--- | :--- | :--- |
| **UC4.1** | มอบหมายงานและรับเรื่องตรวจสอบ (Assign & Accept Task) | ผู้ดูแลระบบมอบหมายคำขอ `SUBMITTED` / `RESUBMITTED` ให้เจ้าหน้าที่ พร้อมระดับความสำคัญ (`TaskAssignment`) |
| **UC4.2** | ตรวจสอบเอกสารและคุณสมบัติ (Inspect Application) | เจ้าหน้าที่เปลี่ยนสถานะเป็น `UNDER_REVIEW` ตรวจความครบถ้วนของเอกสารรายไฟล์และคุณสมบัติพันธุ์พืช (`InspectionRecord`, `DocumentRejectType`) |
| **UC4.3** | ส่งกลับคำขอให้แก้ไข (Request Revision) | กรณีเอกสารไม่ครบ/ไม่ถูกต้อง ส่งกลับให้ผู้ยื่นแก้ไข (`NEED_REVISION`) พร้อมระบุหมายเหตุ |
| **UC4.4** | อนุมัติหรือปฏิเสธคำขอ (Approve / Reject Application) | พิจารณาตัดสินขั้นสุดท้าย (`ApprovalDecision` → `APPROVED` หรือ `REJECTED`) พร้อมเหตุผลและบันทึก `StatusLogs` |

---

## 2. Tech Stack & การรันระบบ

### Backend (`D:\Se\121126system\T14444p\backend`)
- **Framework:** Spring Boot `3.4.1` (Java `17`, Maven Wrapper `mvnw`)
- **Dependencies:** `spring-boot-starter-web`, `spring-boot-starter-validation`, `spring-boot-starter-data-mongodb`, `spring-boot-starter-test`
- **Database:** MongoDB (`plant_rights`)
- **Config (`backend/src/main/resources/application.properties`):**
  - Port: `8080` (`server.port=${PORT:8080}`)
  - CORS Origin: `http://localhost:5173` (`app.cors.allowed-origin`)
  - MongoDB URI: `mongodb://plantadmin:change-me-local-only@localhost:27017/plant_rights?authSource=admin` (`MONGODB_URI`)
  - Upload Limit: `10MB` ต่อไฟล์ / `25MB` ต่อ request (`app.upload.dir=./uploads`)

### Frontend (`D:\Se\121126system\T14444p\frontend`)
- **Framework:** Vue `3.5.13` + Vue Router `4.6.5` + Vite `6.0.7`
- **Icons:** `lucide-vue-next` `0.468.0`
- **โหมดการทำงาน:** สลับระหว่าง Mock (`VITE_USE_MOCK=true`) และ Backend REST API (`http://localhost:8080/api`) ผ่าน `frontend/src/shared/services/http` และ `frontend/src/subsystems/application/services/applicationApi.js`

---

## 3. โครงสร้างข้อมูลและ Class / Database Design

### 3.1 ตาราง/คลาสหลักของระบบที่ 3 (ใช้ MongoDB Collection `applications`)
Class หลักคือ `ApplicationEntity` (`th.ac.ipm.application.model.ApplicationEntity`) โดยฝัง Sub-documents ไว้ในเอกสารเดียวกัน:

1. **`ApplicationEntity` (`applications` collection)**
   - `Application_Id` (`Integer`, unique, auto-increment ผ่าน `database_sequences`)
   - `ApplicationNo` (`String`, unique, เช่น เลขที่คำขอ)
   - `Applicant_Id` (`Integer`)
   - `Applicant` (`ApplicantInfo`: `Applicant_Id`, `FullName`, `Citizen_Id`, `Phone`, `Address`)
   - `ApplicationType` (`String`)
   - `CurrentStatus` (`String` - ไม่ใช้ Enum แยกตามข้อตกลงการออกแบบ)
   - `CancelReason` (`String`)
   - `CreatedAt`, `SubmittedAt`, `CancelledAt`, `ApprovedAt`, `UpdatedAt` (`Instant`)
   - `PlantVarietyDetail` (`PlantVarietyDetail`: `Detail_Id`, `CropType`, `VarietyNameTH`, `VarietyNameEN`, `OriginHistory`, `MorphologyTrait`, `PlantingLocation`)
   - `Documents` (`List<ApplicationDocumentItem>`: `Document_Id`, `FileName`, `FileUrl`, `FileType`, `VerifyStatus`, `OfficerRemark`, `UploadedAt`)
   - `StatusLogs` (`List<ApplicationStatusLog>`: `Log_Id`, `FromStatus`, `ToStatus`, `ChangedByUser_Id`, `Remark`, `Timestamp`)

### 3.2 ตาราง/คลาสของระบบที่ 4 (เชื่อมกับระบบที่ 3)
ใช้ `Application`, `ApplicationDocument`, `ApplicationStatusLog` และ `User` ร่วมกับระบบที่ 3 และเพิ่มตารางเฉพาะของระบบที่ 4 ดังนี้:
- **`TaskAssignment`**: `Assignment_Id`, `Application_Id (FK)`, `AssignedOfficer_Id`, `AssignedByAdmin_Id`, `PriorityLevel`, `AssignmentStatus`, `AssignedAt`, `AcceptedAt`
- **`InspectionRecord`**: `Inspection_Id`, `Application_Id (FK)`, `Officer_Id`, `IsDocumentComplete`, `IsQualificationPassed`, `InspectionResult`, `AdditionalDocRequest`, `OfficerComment`, `InspectedAt`
- **`ApprovalDecision`**: `Approval_Id`, `Application_Id (FK)`, `Officer_Id`, `Decision`, `DecisionReason`, `DecidedAt`
- **`DocumentRejectType`**: `RejectionType_Id`, `ReasonCode`, `ReasonTitleTH`, `ReasonCategory`, `IsActive` (เชื่อมกับ `ApplicationDocument` ผ่าน `RejectionType_Id (FK)`)

### 3.3 สถานะคำขอ (Status Lifecycle)
- `DRAFT` → บันทึกแบบร่าง (แก้ไข/ยื่น/ยกเลิกได้)
- `SUBMITTED` → ยื่นคำขอแล้ว (รอเจ้าหน้าที่ตรวจสอบ)
- `UNDER_REVIEW` → กำลังตรวจสอบ (ระบบที่ 4)
- `NEED_REVISION` → ส่งกลับแก้ไข (ผู้ยื่นแก้ไขแล้วส่งใหม่ได้)
- `RESUBMITTED` → ยื่นแก้ไขกลับมาแล้ว
- `PENDING_APPROVAL` → รออนุมัติ (ระบบที่ 4)
- `APPROVED` → อนุมัติแล้ว
- `REJECTED` → ไม่อนุมัติ
- `CANCELLED` → ยกเลิกโดยผู้ยื่นคำขอ

---

## 4. โครงสร้างโค้ด Backend (`backend/src/main/java/th/ac/ipm/`)

### Package `th.ac.ipm.application` (ระบบที่ 3)
- `controller/ApplicationController.java` — Base path: `/api/applications`
  - `GET /api/applications?q=&type=&status=` → ดึงรายการคำขอทั้งหมด (รองรับค้นหาและกรอง)
  - `GET /api/applications/{id}` → ดึงรายละเอียดคำขอตาม `Application_Id`
  - `POST /api/applications` → สร้างคำขอใหม่ (`submitNow=false` → `DRAFT`, `submitNow=true` → `SUBMITTED`)
  - `PUT /api/applications/{id}` → แก้ไขคำขอ (`DRAFT` หรือ `NEED_REVISION`)
  - `POST /api/applications/{id}/cancel` → ยกเลิกคำขอ พร้อมบันทึก `CancelReason` และ `CancelledAt`
  - `POST /api/applications/files` → อัปโหลดไฟล์เอกสาร (`MultipartFile`) คืนค่า `UploadedFileResponse`
  - `GET /api/applications/files/{filename}` → เปิดดู/ดาวน์โหลดไฟล์ที่อัปโหลด (`inline`)
- `service/ApplicationService.java` — Business logic, validation (`validateType`, `validateCompleteness`), status transitions, status logging
- `service/FileStorageService.java` — จัดเก็บและโหลดไฟล์แนบใน `app.upload.dir`
- `service/SequenceGeneratorService.java` — สร้าง auto-increment ID สำหรับ `Application_Id`, `Detail_Id`, `Document_Id`, `Log_Id`
- `repository/ApplicationRepository.java` — Spring Data MongoDB repository
- `config/ApplicationDataSeeder.java` — Seed ข้อมูลตัวอย่างเริ่มต้นเมื่อ database ว่าง
- `dto/`: `ApplicationSaveRequest.java`, `CancelApplicationRequest.java`, `UploadedFileResponse.java`
- `model/`: `ApplicationEntity.java`, `ApplicantInfo.java`, `PlantVarietyDetail.java`, `ApplicationDocumentItem.java`, `ApplicationStatusLog.java`, `DatabaseSequence.java`

### Package `th.ac.ipm.auth`
- ระบบยืนยันตัวตน/สิทธิ์พื้นฐานของแพลตฟอร์มและ CORS configuration

---

## 5. โครงสร้างโค้ด Frontend UI (`frontend/src/`)

### 5.1 Shared Core (`frontend/src/shared/`)
- `config/platform.js` — รายชื่อ 10 ระบบย่อยของแพลตฟอร์ม (`SUBSYSTEMS`)
- `services/http` — HTTP client กลาง (จัดการ `USE_MOCK`, Bearer token, `ApiError`)
- `auth/session` — จัดการสถานะผู้ใช้และการล็อกอิน
- `ui/` — Component กลางของแพลตฟอร์ม เช่น `StateBlock.vue`, `StepIndicator.vue`, `ToastHost.vue`
- `views/` — หน้ากลางของระบบ: `LoginView.vue`, `PlatformHomeView.vue`, `DesignSystemView.vue`, `ForbiddenView.vue`, `SubsystemPlaceholderView.vue`

### 5.2 Subsystem 3: Application (`frontend/src/subsystems/application/`)
- **`routes.js` (`APPLICATION_SUBSYSTEM = 1`):**
  - `/application` (`application.list`) → `ApplicationListView.vue` (permission: `application.view`)
  - `/application/new` (`application.new`) → `ApplicationFormView.vue` (permission: `application.create`)
  - `/application/:id` (`application.detail`) → `ApplicationDetailView.vue` (permission: `application.view`)
  - `/application/:id/edit` (`application.edit`) → `ApplicationFormView.vue` (permission: `application.edit`)
- **`views/`:**
  - `ApplicationListView.vue` — ตารางรายการคำขอ ค้นหา กรองตามประเภท/สถานะ และปุ่มสร้างคำขอใหม่
  - `ApplicationFormView.vue` — ฟอร์มแบบ Multi-step (4 ขั้นตอน: 1. ประเภทคำขอและผู้ยื่น → 2. ข้อมูลพันธุ์พืช → 3. แนบเอกสารตามเช็กลิสต์ → 4. ตรวจสอบและส่งคำขอ) รองรับทั้งสร้างใหม่ บันทึกร่าง และแก้ไขคำขอ
  - `ApplicationDetailView.vue` — แสดงรายละเอียดคำขอ ข้อมูลพันธุ์พืช รายการเอกสารแนบ ประวัติสถานะ (`StatusLogs`) และปุ่มยกเลิกคำขอ
- **`components/`:**
  - `ApplicationStatusBadge.vue` — แสดงป้ายสถานะคำขอตามสี/ข้อความภาษาไทย
  - `CancelApplicationModal.vue` — Modal ยืนยันการยกเลิกคำขอพร้อมกรอกเหตุผล
- **`services/applicationApi.js`** — เชื่อมต่อ API ของ `/api/applications` และไฟล์แนบ รวมถึงโหมด Mock (`mocks/applications.js`)
- **`constants/applicationMeta.js`**, **`navigation.js`**, **`permissions.js`** — Metadata, เมนู Sidebar และสิทธิ์การใช้งาน

---

## 6. แนวทางสำหรับ AI เมื่อทำงานต่อใน Antigravity IDE

1. **รักษา Pattern เดิมของโปรเจกต์:**
   - ใช้ Shared UI (`src/shared/ui/*`), `DesignSystemView.vue` tokens, `http` service และรูปแบบ route/permission ของ `src/subsystems/application` เป็นต้นแบบ
   - JSON field names ใน Backend ใช้ PascalCase (`Application_Id`, `CurrentStatus`, `PlantVarietyDetail`, `Documents`, `StatusLogs`) ตาม `@JsonProperty` ใน `ApplicationEntity.java` เพื่อให้ตรงกับ Frontend และ Mock data
2. **หากต้องพัฒนา ระบบที่ 4 (ระบบตรวจสอบและอนุมัติคำขอ) ต่อ:**
   - **Backend:** สร้าง package `th.ac.ipm.inspection` (หรือ `review`) โดยใช้ `ApplicationRepository` / `ApplicationEntity` ร่วมกับระบบที่ 3 และเพิ่ม Entity/Collection หรือ Sub-document สำหรับ `TaskAssignment`, `InspectionRecord`, `ApprovalDecision`, และ `DocumentRejectType`
   - **Frontend:** สร้างโฟลเดอร์ใหม่ใน `frontend/src/subsystems/` (เช่น `inspection` หรือ `review`) ผูก `SUBSYSTEM` index `6` (`ระบบตรวจสอบและอนุมัติคำขอ`) และลงทะเบียนใน `frontend/src/subsystems/index.js`
3. **ไฟล์แผนภาพอ้างอิงเพิ่มเติมในเครื่องผู้ใช้ (Downloads):**
   - `C:\Users\aonza\Downloads\sequence_diagram_submit_application.drawio` (Sequence Diagram UML 2.5 ของ UC3.2 Submit Application แบบขาว-ดำ 4 Objects)
