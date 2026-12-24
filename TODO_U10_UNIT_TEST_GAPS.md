# แผนพัฒนาและแก้ไข Unit Test ระบบ U10 (Dashboard ภาระงานคำขอ)

ไฟล์ Unit Test อยู่ที่: `backend/unit_test/dashboard_u10.test.mjs`  
คำสั่งรัน: `node --test backend/unit_test/dashboard_u10.test.mjs`

---

## 1. Test Cases ที่ทดสอบผ่านระบบ API / Mock DB จริงแล้ว (8 เคส)
- **TC-11 (`showsAllOfficersToAdmin`)** — ดึงข้อมูลจาก `fetchDashboard()` จริงและตรวจว่าผู้ดูแลระบบเห็นเจ้าหน้าที่ครบ
- **TC-13 (`fallsBackToFirstWorkloadRow`)** — ดึงข้อมูลจาก `fetchDashboard()` จริงและตรวจ fallback 1 แถวเมื่อชื่อไม่อยู่ในรายการ
- **TC-15 (`reloadsWhenFilterChanges`)** — เปลี่ยนตัวกรองพื้นที่ (`all` -> `north`) แล้วตัวเลขจาก `fetchDashboard()` เปลี่ยนจริง
- **TC-16 (`showsEmptyStateWhenNoData`)** — ส่ง `period: 'empty'` แล้ว `fetchDashboard()` คืน `null` จริง
- **TC-17 (`showsLoadingWhileFetching`)** — ตรวจว่า `fetchDashboard()` คืนค่าเป็น `Promise` (รองรับสถานะกำลังโหลด)
- **TC-19 (`claimsPoolTask`)** — เรียก `claimPoolTask()` บันทึกลง `mockDb` และดึงกลับมาตรวจชื่อผู้รับงานได้จริง
- **TC-20 (`sendsHelpRequest`)** — เรียก `createHelpRequest()` บันทึกลง `mockDb` และได้สถานะ `"รอตอบรับ"` จริง
- **TC-22 (`respondsToHelpRequest`)** — เรียก `respondHelpRequest()` เปลี่ยนสถานะเป็น `"ยินยอม"` และ `"ปฏิเสธ"` ใน `mockDb` ได้จริง

---

## 2. Test Cases ที่ยังเป็นเพียงการจำลอง/คำนวณในฟังก์ชัน (รอพัฒนาต่อในอนาคต)

| รหัส | ชื่อ Test Case | สิ่งที่ยังขาด / ต้องทำเพิ่มในอนาคต |
|---|---|---|
| **TC-01, TC-02, TC-03** | `calculatesSummaryCards`, `calculatesApprovalRate`, `showsDashWhenNoDecidedRequests` | ตอนนี้ตัวเลข `incoming / approved / decided / pending` ยังเป็นข้อมูลจำลองแบบคงที่ ยังไม่สามารถสร้าง/ส่งคำขอจริงจากระบบยื่นคำขอมาคำนวณสดจาก PostgreSQL ได้ |
| **TC-04, TC-05, TC-06, TC-07** | `comparesWithPreviousPeriod`, `comparesApprovalRateWithPreviousPeriod`, `showsDashWhenPreviousPeriodIsZero`, `treatsFewerPendingAsGood` | ยังไม่มีข้อมูลย้อนหลังจริงจากฐานข้อมูล (เช่น ค่าช่วงก่อนหน้าเป็น `0` หรือเปลี่ยนตามช่วงเวลาจริง) ต้องต่อ Query จาก PostgreSQL |
| **TC-08, TC-09, TC-10** | `scalesWeeklyBarsByLargestValue`, `handlesAllZeroChartData`, `scalesPendingAgeBars` | ยังไม่มีชุดข้อมูลที่เป็น `0` ทั้งหมดจาก API จริง และยังไม่ได้ทดสอบความกว้าง CSS (`style.width`) บน DOM ของ Vue Component โดยตรง |
| **TC-12** | `showsOnlyOwnWorkloadToOfficer` | ยังต้องจำลองรายชื่อเจ้าหน้าที่ในเทส เพราะชื่อ `"สมชาย ใจดี"` ยังไม่ได้ผูกกับตารางเจ้าหน้าที่จริงในฐานข้อมูล |
| **TC-14** | `showsTopFivePriorityQueue` | คิวเร่งด่วนใน `PRIORITY_QUEUE_MOCK` ปัจจุบันมี 4 รายการ (ยังไม่ถึง 7 รายการ) และยังไม่ได้คำนวณคะแนนจากฐานข้อมูลคำขอจริง |
| **TC-18** | `showsErrorAndRetry` | `fetchDashboard()` แบบ Mock ยังไม่มีโหมดจำลอง Network Timeout / 500 Error เพื่อทดสอบปุ่ม `"ลองใหม่"` บนหน้าจอจริง |
| **TC-21** | `blocksHelpRequestWithoutTarget` | เป็นการเช็กเงื่อนไขเบื้องต้น ยังไม่ได้ Mount ตัว `DashboardView.vue` ด้วย Vitest / Vue Test Utils เพื่อกดปุ่มจริงบน DOM |

---

## 3. แนวทางแก้ไขในอนาคต
1. **ต่อ Backend + PostgreSQL จริง** (ใช้สคีมาใน `backend/database/u10_postgres_schema.sql`) เพื่อให้ `incoming`, `approved`, `pending`, `priorityQueue` คำนวณจากข้อมูลคำขอจริง
2. **เพิ่ม Vitest + `@vue/test-utils`** ใน `frontend/` เพื่อทดสอบการเรนเดอร์ DOM, ปุ่ม disabled, toast, และ error retry ของ `DashboardView.vue` โดยตรง
