# เอกสาร Sprint 1 — ระบบย่อยที่ 2: ระบบตรวจสอบและอนุมัติคำขอ (Application Inspection and Approval System)

> จัดทำตามรูปแบบเอกสาร **Sprint 1** ของทีม (SeedRights · Team No. 7 · B6711504) เพื่อใช้งานร่วมกับระบบย่อยที่ 1 (ระบบยื่นคำขอรับรองและขึ้นทะเบียน)

---

## ข้อมูลโครงการ (Sprint 1)

| หัวข้อ | รายละเอียด |
| :--- | :--- |
| **ชื่อโครงงาน (Project Title)** | แพลตฟอร์มสารสนเทศสิทธิพันธุ์พืช (SeedRights) |
| **กลุ่มที่ (Team No.)** | 7 |
| **รหัสนิสิต / ผู้รับผิดชอบ** | B6711504 |
| **ระบบย่อยที่รับผิดชอบ (2 ระบบ)** | 1. ระบบยื่นคำขอรับรองและขึ้นทะเบียน (Application and Registration Submission System)<br>2. ระบบตรวจสอบและอนุมัติคำขอ (Application Inspection and Approval System) |
| **อาจารย์ที่ปรึกษา (Supervisor)** | *(ระบุชื่ออาจารย์ที่ปรึกษา)* |
| **กำหนดส่ง (Deadline)** | *(ระบุวัน-เวลาส่งงาน)* |

---

## Sprint Backlog #1 (GitHub Project)

- `[แนบภาพหน้าจอ / ลิงก์ GitHub Project Board ของ Sprint Backlog #1]`

---

## Business Use Cases

### ตารางสรุป Business Use Cases (ระบบตรวจสอบและอนุมัติคำขอ)

| รหัส | Business Use Cases | Business Actor | ผู้รับผิดชอบ |
| :--- | :--- | :--- | :--- |
| **B1** | การมอบหมายงานตรวจสอบและจัดลำดับความเร่งด่วน (Inspection Task Assignment and Priority Setting) | ผู้ดูแลระบบ (Admin) | B6711504 |
| **B2** | การดูคิวคำขอและรับเรื่องเข้าสู่การตรวจสอบ (Inspection Queue Viewing and Case Acceptance) | เจ้าหน้าที่ตรวจสอบ (Officer / Verifier) | B6711504 |
| **B3** | การตรวจสอบข้อมูลผู้ยื่นคำขอและรายละเอียดพันธุ์พืช (Applicant and Plant Variety Verification) | เจ้าหน้าที่ตรวจสอบ (Officer / Verifier) | B6711504 |
| **B4** | การตรวจสอบเอกสารหลักฐานและภาพถ่ายประกอบคำขอรายไฟล์ (Supporting Document and Photo Verification) | เจ้าหน้าที่ตรวจสอบ (Officer / Verifier) | B6711504 |
| **B5** | การระบุประเภทเหตุผลและหมายเหตุกรณีเอกสารไม่ผ่าน (Document Rejection Categorization and Remarks) | เจ้าหน้าที่ตรวจสอบ (Officer / Verifier) | B6711504 |
| **B6** | การส่งกลับคำขอให้ผู้ยื่นแก้ไขและแนบเอกสารเพิ่มเติม (Request Application Revision) | เจ้าหน้าที่ตรวจสอบ (Officer / Verifier) | B6711504 |
| **B7** | การบันทึกผลการตรวจคุณสมบัติและส่งต่อรออนุมัติ (Inspection Record and Forward for Approval) | เจ้าหน้าที่ตรวจสอบ (Officer / Verifier) | B6711504 |
| **B8** | การพิจารณาอนุมัติคำขอรับรองและขึ้นทะเบียนพันธุ์พืช (Application Approval Decision) | ผู้อนุมัติ / เจ้าหน้าที่ (Approver / Officer) | B6711504 |
| **B9** | การพิจารณาปฏิเสธคำขอที่ไม่ผ่านเกณฑ์มาตรฐาน (Application Rejection Decision) | ผู้อนุมัติ / เจ้าหน้าที่ (Approver / Officer) | B6711504 |
| **B10** | การตรวจสอบประวัติการพิจารณาและบันทึกสถานะคำขอ (Decision History and Status Audit Tracking) | ผู้ดูแลระบบ / เจ้าหน้าที่ (Admin / Officer) | B6711504 |

---

### รายละเอียด Business Use Cases (Step-by-step)

#### B1: การมอบหมายงานตรวจสอบและจัดลำดับความเร่งด่วน (Inspection Task Assignment and Priority Setting)
| หัวข้อ | รายละเอียด |
| :--- | :--- |
| **Business Use Case** | B1: การมอบหมายงานตรวจสอบและจัดลำดับความเร่งด่วน (Inspection Task Assignment and Priority Setting) |
| **ผู้รับผิดชอบ** | B6711504 |
| **Business Actor** | ผู้ดูแลระบบ (Admin) |
| **ขั้นตอนการทำงาน (Step-by-step)** | 1. ผู้ดูแลระบบ (Admin) เข้าสู่หน้าคิวคำขอรอตรวจสอบในระบบ SeedRights<br>2. ผู้ดูแลระบบ (Admin) เปิดดูคำขอที่มีสถานะ "ยื่นคำขอแล้ว (SUBMITTED)" หรือ "ยื่นแก้ไขแล้ว (RESUBMITTED)"<br>3. ผู้ดูแลระบบ (Admin) เลือกเจ้าหน้าที่ผู้รับผิดชอบการตรวจสอบจากรายชื่อเจ้าหน้าที่<br>4. ผู้ดูแลระบบ (Admin) กำหนดระดับความสำคัญ (PriorityLevel: ด่วนมาก / ปกติ / ทั่วไป)<br>5. ผู้ดูแลระบบ (Admin) กดยืนยันการมอบหมายงาน ระบบบันทึก `TaskAssignment` สถานะ `ASSIGNED` |

#### B2: การดูคิวคำขอและรับเรื่องเข้าสู่การตรวจสอบ (Inspection Queue Viewing and Case Acceptance)
| หัวข้อ | รายละเอียด |
| :--- | :--- |
| **Business Use Case** | B2: การดูคิวคำขอและรับเรื่องเข้าสู่การตรวจสอบ (Inspection Queue Viewing and Case Acceptance) |
| **ผู้รับผิดชอบ** | B6711504 |
| **Business Actor** | เจ้าหน้าที่ตรวจสอบ (Officer / Verifier) |
| **ขั้นตอนการทำงาน (Step-by-step)** | 1. เจ้าหน้าที่ (Officer) เข้าสู่เมนู "คิวคำขอรอตรวจสอบ"<br>2. เจ้าหน้าที่ (Officer) ค้นหาหรือกรองคำขอตามสถานะ ประเภทคำขอ หรือระดับความเร่งด่วน<br>3. เจ้าหน้าที่ (Officer) เลือกเปิดรายละเอียดคำขอที่ได้รับมอบหมายหรือรอรับเรื่อง<br>4. เจ้าหน้าที่ (Officer) กดปุ่ม "รับเรื่องเข้าสู่การตรวจสอบ"<br>5. ระบบเปลี่ยนสถานะคำขอเป็น `UNDER_REVIEW` และบันทึกเวลา `AcceptedAt` ในงานที่มอบหมาย |

#### B3: การตรวจสอบข้อมูลผู้ยื่นคำขอและรายละเอียดพันธุ์พืช (Applicant and Plant Variety Verification)
| หัวข้อ | รายละเอียด |
| :--- | :--- |
| **Business Use Case** | B3: การตรวจสอบข้อมูลผู้ยื่นคำขอและรายละเอียดพันธุ์พืช (Applicant and Plant Variety Verification) |
| **ผู้รับผิดชอบ** | B6711504 |
| **Business Actor** | เจ้าหน้าที่ตรวจสอบ (Officer / Verifier) |
| **ขั้นตอนการทำงาน (Step-by-step)** | 1. เจ้าหน้าที่ (Officer) เปิดหน้าตรวจสอบคำขอ<br>2. เจ้าหน้าที่ (Officer) ตรวจสอบข้อมูลผู้ยื่นคำขอ (ชื่อ-นามสกุล เลขบัตรประชาชน 13 หลัก เบอร์ติดต่อ ที่อยู่)<br>3. เจ้าหน้าที่ (Officer) ตรวจสอบรายละเอียดพันธุ์พืช (ชนิดพืช ชื่อพันธุ์ไทย-อังกฤษ แหล่งที่มา/ประวัติการปรับปรุงพันธุ์)<br>4. เจ้าหน้าที่ (Officer) พิจารณาลักษณะประจำพันธุ์ (MorphologyTrait) และพิกัด/ตำแหน่งแปลงปลูก<br>5. เจ้าหน้าที่ (Officer) เปรียบเทียบความสอดคล้องของข้อมูลกับเกณฑ์มาตรฐานพันธุ์พืช |

#### B4: การตรวจสอบเอกสารหลักฐานและภาพถ่ายประกอบคำขอรายไฟล์ (Supporting Document and Photo Verification)
| หัวข้อ | รายละเอียด |
| :--- | :--- |
| **Business Use Case** | B4: การตรวจสอบเอกสารหลักฐานและภาพถ่ายประกอบคำขอรายไฟล์ (Supporting Document and Photo Verification) |
| **ผู้รับผิดชอบ** | B6711504 |
| **Business Actor** | เจ้าหน้าที่ตรวจสอบ (Officer / Verifier) |
| **ขั้นตอนการทำงาน (Step-by-step)** | 1. เจ้าหน้าที่ (Officer) เลื่อนดูรายการไฟล์เอกสารแนบในส่วน `ApplicationDocument`<br>2. เจ้าหน้าที่ (Officer) กดปุ่ม "เปิดดูไฟล์" เพื่อตรวจสอบความถูกต้องและคมชัดของไฟล์ PDF / รูปภาพ<br>3. เจ้าหน้าที่ (Officer) เลือกสถานะผลการตรวจรายไฟล์ (`VERIFIED` / `PASSED` หรือ `REJECTED`)<br>4. เจ้าหน้าที่ (Officer) กด "บันทึกผลไฟล์" เพื่อยืนยันสถานะของเอกสารรายการนั้น |

#### B5: การระบุประเภทเหตุผลและหมายเหตุกรณีเอกสารไม่ผ่าน (Document Rejection Categorization and Remarks)
| หัวข้อ | รายละเอียด |
| :--- | :--- |
| **Business Use Case** | B5: การระบุประเภทเหตุผลและหมายเหตุกรณีเอกสารไม่ผ่าน (Document Rejection Categorization and Remarks) |
| **ผู้รับผิดชอบ** | B6711504 |
| **Business Actor** | เจ้าหน้าที่ตรวจสอบ (Officer / Verifier) |
| **ขั้นตอนการทำงาน (Step-by-step)** | 1. กรณีเอกสารรายไฟล์ไม่สมบูรณ์หรือไม่ชัดเจน เจ้าหน้าที่ (Officer) เปลี่ยนสถานะไฟล์เป็น `REJECTED`<br>2. เจ้าหน้าที่ (Officer) เลือกประเภทเหตุผลจากรายการ `DocumentRejectType` (เช่น เอกสารไม่ครบถ้วน, ไฟล์ไม่ชัดเจน/เบลอ, หมดอายุ)<br>3. เจ้าหน้าที่ (Officer) พิมพ์หมายเหตุเฉพาะจุดในช่อง `OfficerRemark` เพื่อให้เกษตรกรแก้ไขได้ตรงจุด<br>4. เจ้าหน้าที่ (Officer) กด "บันทึกผลไฟล์" ระบบผูก `RejectionType_Id` และ `OfficerRemark` กับเอกสารรายการนั้น |

#### B6: การส่งกลับคำขอให้ผู้ยื่นแก้ไขและแนบเอกสารเพิ่มเติม (Request Application Revision)
| หัวข้อ | รายละเอียด |
| :--- | :--- |
| **Business Use Case** | B6: การส่งกลับคำขอให้ผู้ยื่นแก้ไขและแนบเอกสารเพิ่มเติม (Request Application Revision) |
| **ผู้รับผิดชอบ** | B6711504 |
| **Business Actor** | เจ้าหน้าที่ตรวจสอบ (Officer / Verifier) |
| **ขั้นตอนการทำงาน (Step-by-step)** | 1. เมื่อตรวจสอบแล้วพบว่าข้อมูลหรือเอกสารยังไม่ครบถ้วน เจ้าหน้าที่ (Officer) ระบุสรุปในส่วนผลการตรวจ<br>2. เจ้าหน้าที่ (Officer) ระบุรายการเอกสารเพิ่มเติมที่ต้องขอ (`AdditionalDocRequest`) และความเห็นแจ้งผู้ยื่น (`OfficerComment`)<br>3. เจ้าหน้าที่ (Officer) กดปุ่ม "ส่งกลับให้ผู้ยื่นแก้ไข (`NEED_REVISION`)"<br>4. ระบบบันทึก `InspectionRecord`, อัปเดตสถานะคำขอเป็น `NEED_REVISION` และบันทึก `ApplicationStatusLog`<br>5. คำขอถูกส่งกลับไปยังระบบยื่นคำขอของเกษตรกรเพื่อแก้ไขและส่งกลับมาใหม่ |

#### B7: การบันทึกผลการตรวจคุณสมบัติและส่งต่อรออนุมัติ (Inspection Record and Forward for Approval)
| หัวข้อ | รายละเอียด |
| :--- | :--- |
| **Business Use Case** | B7: การบันทึกผลการตรวจคุณสมบัติและส่งต่อรออนุมัติ (Inspection Record and Forward for Approval) |
| **ผู้รับผิดชอบ** | B6711504 |
| **Business Actor** | เจ้าหน้าที่ตรวจสอบ (Officer / Verifier) |
| **ขั้นตอนการทำงาน (Step-by-step)** | 1. เมื่อตรวจสอบแล้วพบว่าเอกสารครบถ้วนและคุณสมบัติพันธุ์พืชผ่านเกณฑ์มาตรฐาน<br>2. เจ้าหน้าที่ (Officer) ติ๊กยืนยัน "เอกสารประกอบครบถ้วน (`IsDocumentComplete`)" และ "คุณสมบัติพันธุ์พืชผ่านเกณฑ์ (`IsQualificationPassed`)"<br>3. เจ้าหน้าที่ (Officer) กรอกความเห็นประกอบการพิจารณา (`OfficerComment`)<br>4. เจ้าหน้าที่ (Officer) กดปุ่ม "ส่งต่อรออนุมัติ (`PENDING_APPROVAL`)"<br>5. ระบบบันทึก `InspectionRecord` และเปลี่ยนสถานะคำขอเป็น `PENDING_APPROVAL` เพื่อรอผู้อนุมัติตัดสิน |

#### B8: การพิจารณาอนุมัติคำขอรับรองและขึ้นทะเบียนพันธุ์พืช (Application Approval Decision)
| หัวข้อ | รายละเอียด |
| :--- | :--- |
| **Business Use Case** | B8: การพิจารณาอนุมัติคำขอรับรองและขึ้นทะเบียนพันธุ์พืช (Application Approval Decision) |
| **ผู้รับผิดชอบ** | B6711504 |
| **Business Actor** | ผู้อนุมัติ / เจ้าหน้าที่ (Approver / Officer) |
| **ขั้นตอนการทำงาน (Step-by-step)** | 1. ผู้อนุมัติ (Approver) ตรวจสอบข้อมูลคำขอ เอกสารที่ผ่านการตรวจ และบันทึกผลตรวจจากเจ้าหน้าที่<br>2. ผู้อนุมัติ (Approver) ระบุเหตุผลประกอบการอนุมัติ (`DecisionReason`)<br>3. ผู้อนุมัติ (Approver) กดปุ่ม "อนุมัติคำขอ (`APPROVED`)"<br>4. ระบบบันทึก `ApprovalDecision`, อัปเดต `CurrentStatus = APPROVED`, บันทึกเวลา `ApprovedAt` และปิดงาน (`COMPLETED`)<br>5. เกษตรกรสามารถดูสถานะอนุมัติและส่งต่อข้อมูลไปออกใบรับรองได้ |

#### B9: การพิจารณาปฏิเสธคำขอที่ไม่ผ่านเกณฑ์มาตรฐาน (Application Rejection Decision)
| หัวข้อ | รายละเอียด |
| :--- | :--- |
| **Business Use Case** | B9: การพิจารณาปฏิเสธคำขอที่ไม่ผ่านเกณฑ์มาตรฐาน (Application Rejection Decision) |
| **ผู้รับผิดชอบ** | B6711504 |
| **Business Actor** | ผู้อนุมัติ / เจ้าหน้าที่ (Approver / Officer) |
| **ขั้นตอนการทำงาน (Step-by-step)** | 1. ผู้อนุมัติ (Approver) พบว่าคำขอไม่เป็นไปตามข้อกำหนดทางกฎหมายหรือคุณสมบัติพันธุ์พืชไม่ผ่านเกณฑ์ (ไม่สามารถแก้ไขได้)<br>2. ผู้อนุมัติ (Approver) ระบุเหตุผลการปฏิเสธอย่างชัดเจนในช่อง `DecisionReason`<br>3. ผู้อนุมัติ (Approver) กดปุ่ม "ไม่อนุมัติคำขอ (`REJECTED`)"<br>4. ระบบบันทึก `ApprovalDecision` (`Decision = REJECTED`), อัปเดต `CurrentStatus = REJECTED`, บันทึก `StatusLogs` และปิดงาน (`COMPLETED`) |

#### B10: การตรวจสอบประวัติการพิจารณาและบันทึกสถานะคำขอ (Decision History and Status Audit Tracking)
| หัวข้อ | รายละเอียด |
| :--- | :--- |
| **Business Use Case** | B10: การตรวจสอบประวัติการพิจารณาและบันทึกสถานะคำขอ (Decision History and Status Audit Tracking) |
| **ผู้รับผิดชอบ** | B6711504 |
| **Business Actor** | ผู้ดูแลระบบ / เจ้าหน้าที่ (Admin / Officer) |
| **ขั้นตอนการทำงาน (Step-by-step)** | 1. ผู้ดูแลระบบหรือเจ้าหน้าที่เข้าสู่เมนู "ประวัติการพิจารณา" ในระบบตรวจสอบและอนุมัติคำขอ<br>2. ระบบแสดงคำขอที่ผ่านการพิจารณาแล้ว (`NEED_REVISION`, `APPROVED`, `REJECTED`) พร้อมสรุปสถิติ<br>3. เจ้าหน้าที่ (Officer) คลิกเปิดดูคำขอเพื่อตรวจสอบไทม์ไลน์ `ApplicationStatusLog` ตั้งแต่เริ่มยื่นจนถึงผลพิจารณาขั้นสุดท้าย |

---

## System Use Cases

### ตารางสรุป System Use Cases (ระบบตรวจสอบและอนุมัติคำขอ)

| รหัส | System Use Cases | คำอธิบายความสามารถระดับระบบ | ผู้รับผิดชอบ |
| :--- | :--- | :--- | :--- |
| **U1** | ค้นหาและกรองคิวคำขอรอตรวจสอบ (Search & Filter Inspection Queue) | ดึงคำขอที่ไม่ใช่ `DRAFT`/`CANCELLED` มาแสดงเป็นคิวงาน พร้อมค้นหาและกรองตามประเภท สถานะ และความเร่งด่วน | B6711504 |
| **U2** | มอบหมายงานตรวจสอบและกำหนดระดับความด่วน (Assign Inspection Task & Priority) | บันทึก/อัปเดต `TaskAssignment` (`AssignedOfficer_Id`, `PriorityLevel`, `AssignmentStatus = ASSIGNED`) | B6711504 |
| **U3** | รับเรื่องเข้าสู่กระบวนการตรวจสอบ (Accept Task & Start Review) | เปลี่ยนสถานะคำขอจาก `SUBMITTED`/`RESUBMITTED` เป็น `UNDER_REVIEW`, อัปเดต `AcceptedAt` และบันทึก `StatusLogs` | B6711504 |
| **U4** | เปิดดูรายละเอียดคำขอและพรีวิวเอกสารแนบ (View Application Details & Preview Attachments) | ดึงข้อมูลผู้ยื่น พันธุ์พืช ไฟล์เอกสาร ประวัติสถานะ และข้อมูลการตรวจจากระบบมาแสดงพร้อมเปิดไฟล์ | B6711504 |
| **U5** | ตรวจเอกสารรายไฟล์และจัดประเภทเหตุผล (Verify Document Item & Categorize Rejection) | อัปเดต `VerifyStatus` (`PENDING`/`VERIFIED`/`PASSED`/`REJECTED`), `RejectionType_Id` และ `OfficerRemark` ใน `Documents[]` | B6711504 |
| **U6** | บันทึกแบบประเมินความครบถ้วนและคุณสมบัติพันธุ์พืช (Record Inspection & Forward for Approval) | บันทึกผล `IsDocumentComplete`, `IsQualificationPassed`, `OfficerComment` ลง `InspectionRecord` และเปลี่ยนเป็น `PENDING_APPROVAL` | B6711504 |
| **U7** | ส่งกลับคำขอให้ผู้ยื่นแก้ไข (Request Application Revision) | บันทึก `InspectionRecord` (`NEED_REVISION`), ระบุเอกสารขอเพิ่ม และอัปเดตคำขอเป็น `NEED_REVISION` พร้อม `StatusLogs` | B6711504 |
| **U8** | อนุมัติคำขอรับรองและขึ้นทะเบียน (Approve Plant Variety Application) | บันทึก `ApprovalDecision` (`APPROVED`), อัปเดต `CurrentStatus = APPROVED`, บันทึก `ApprovedAt` และปิดงาน `COMPLETED` | B6711504 |
| **U9** | ปฏิเสธคำขอรับรองและขึ้นทะเบียน (Reject Plant Variety Application) | บันทึก `ApprovalDecision` (`REJECTED`) พร้อมเหตุผล, อัปเดต `CurrentStatus = REJECTED` และปิดงาน `COMPLETED` | B6711504 |
| **U10** | ดูประวัติการพิจารณาและบันทึกการเปลี่ยนสถานะ (View Decision History & Status Audit Log) | แสดงรายการคำขอที่พิจารณาเสร็จสิ้นและประวัติ `ApplicationStatusLog` เรียงตามเวลาล่าสุด | B6711504 |

---

### รายละเอียด System Use Cases (U1 – U10)

#### U1: ค้นหาและกรองคิวคำขอรอตรวจสอบ (Search & Filter Inspection Queue)
| หัวข้อ | รายละเอียด |
| :--- | :--- |
| **System Use Case** | U1: ค้นหาและกรองคิวคำขอรอตรวจสอบ (Search & Filter Inspection Queue) |
| **ผู้รับผิดชอบ** | B6711504 |
| **Actor** | เจ้าหน้าที่ตรวจสอบ / ผู้ดูแลระบบ (Officer / Admin) |
| **Preconditions** | 1. ผู้ใช้เข้าสู่ระบบ SeedRights ด้วยสิทธิ์ `Admin` หรือ `Verifier` (มี Permission `inspection.view`)<br>2. มีคำขอที่ผู้ยื่นส่งเข้ามาในระบบแล้ว (สถานะไม่ใช่ `DRAFT` หรือ `CANCELLED`) |
| **ขั้นตอนการทำงาน (Step-by-step)** | 1. ผู้ใช้เปิดเมนู "คิวคำขอรอตรวจสอบ" (`/inspection`)<br>2. ระบบเรียก `GET /api/inspections/queue` เพื่อดึงข้อมูลคำขอจาก `applications` ร่วมกับ `task_assignments`, `inspection_records` และ `approval_decisions`<br>3. ระบบคำนวณการ์ดสรุปจำนวนคำขอในแต่ละกลุ่ม (ทั้งหมด, รอรับเรื่อง, กำลังตรวจ/รออนุมัติ, ดำเนินการแล้ว)<br>4. ผู้ใช้พิมพ์คำค้นหา (เลขที่คำขอ, ชื่อพันธุ์, ชื่อผู้ยื่น, ชื่อเจ้าหน้าที่) หรือเลือกตัวกรอง ประเภทคำขอ / สถานะ / ความเร่งด่วน<br>5. ระบบกรองรายการและแบ่งหน้าแสดงผลในตารางคิวงาน |
| **Postconditions** | หน้าจอแสดงรายการคำขอในคิวที่ตรงตามเงื่อนไข พร้อมป้ายสถานะและความเร่งด่วนของแต่ละรายการ |
| **Abnormal Paths** | 2a. ไม่สามารถเชื่อมต่อ API ฐานข้อมูลได้:<br>&nbsp;&nbsp;2a1. ระบบแสดง `StateBlock` แจ้งข้อผิดพลาด "โหลดคิวงานตรวจสอบไม่สำเร็จ" พร้อมปุ่ม "ลองใหม่"<br>5a. ไม่มีรายการคำขอที่ตรงตามเงื่อนไข:<br>&nbsp;&nbsp;5a1. ระบบแสดง `StateBlock` แจ้ง "ไม่พบคำขอที่ตรงกับเงื่อนไข" พร้อมปุ่ม "ล้างตัวกรอง" |

---

#### U2: มอบหมายงานตรวจสอบและกำหนดระดับความด่วน (Assign Inspection Task & Priority)
| หัวข้อ | รายละเอียด |
| :--- | :--- |
| **System Use Case** | U2: มอบหมายงานตรวจสอบและกำหนดระดับความด่วน (Assign Inspection Task & Priority) |
| **ผู้รับผิดชอบ** | B6711504 |
| **Actor** | ผู้ดูแลระบบ (Admin) |
| **Preconditions** | 1. ผู้ใช้มีสิทธิ์ `inspection.assign` (Role: `Admin`)<br>2. คำขออยู่ในสถานะที่ตรวจสอบได้ (`SUBMITTED`, `RESUBMITTED`, `UNDER_REVIEW`, `PENDING_APPROVAL`) |
| **ขั้นตอนการทำงาน (Step-by-step)** | 1. ผู้ดูแลระบบเปิดหน้ารายละเอียดคำขอ (`/inspection/:id`) ส่วน "1. การมอบหมายงานตรวจสอบ (`TaskAssignment`)"<br>2. เลือกเจ้าหน้าที่ผู้รับผิดชอบจาก Dropdown (`OFFICER_ROSTER`)<br>3. เลือกระดับความสำคัญ (`HIGH`: ด่วนมาก, `NORMAL`: ปกติ, `LOW`: ทั่วไป)<br>4. กดปุ่ม "มอบหมายงาน" (หรือ "เปลี่ยนผู้รับผิดชอบ") ระบบส่ง `POST /api/inspections/{id}/assign`<br>5. Backend ตรวจสอบสถานะคำขอและค่า `PriorityLevel` แล้วสร้าง/อัปเดตเอกสารใน `task_assignments` โดยกำหนด `AssignmentStatus = "ASSIGNED"` และบันทึก `AssignedAt` |
| **Postconditions** | ข้อมูลการมอบหมายงานถูกบันทึกลง Collection `task_assignments` และแสดงชื่อผู้รับผิดชอบพร้อม Badge ความด่วนบนหน้าจอ |
| **Abnormal Paths** | 5a. ค่า `PriorityLevel` ไม่ถูกต้อง หรือไม่ได้เลือกเจ้าหน้าที่:<br>&nbsp;&nbsp;5a1. Backend ส่งคืน `400 Bad Request` ("ระดับความเร่งด่วนไม่ถูกต้อง" / "กรุณาเลือกเจ้าหน้าที่ผู้ตรวจสอบ")<br>5b. คำขอถูกปิดการพิจารณาไปแล้ว (`APPROVED` / `REJECTED` / `CANCELLED`):<br>&nbsp;&nbsp;5b1. Backend ส่งคืน `400 Bad Request` ("ไม่สามารถมอบหมายงานสำหรับคำขอในสถานะนี้ได้") |

---

#### U3: รับเรื่องเข้าสู่กระบวนการตรวจสอบ (Accept Task & Start Review)
| หัวข้อ | รายละเอียด |
| :--- | :--- |
| **System Use Case** | U3: รับเรื่องเข้าสู่กระบวนการตรวจสอบ (Accept Task & Start Review) |
| **ผู้รับผิดชอบ** | B6711504 |
| **Actor** | เจ้าหน้าที่ตรวจสอบ (Officer / Verifier) |
| **Preconditions** | 1. ผู้ใช้มีสิทธิ์ `inspection.review`<br>2. คำขอมีสถานะเป็น `SUBMITTED` หรือ `RESUBMITTED` |
| **ขั้นตอนการทำงาน (Step-by-step)** | 1. เจ้าหน้าที่เปิดหน้ารายละเอียดคำขอ และกดปุ่ม "รับเรื่องเข้าสู่การตรวจสอบ"<br>2. Frontend ส่งคำขอ `POST /api/inspections/{id}/start-review`<br>3. Backend เปลี่ยน `CurrentStatus` ของคำขอเป็น `"UNDER_REVIEW"` และอัปเดต `UpdatedAt`<br>4. Backend เพิ่มรายการใหม่ลง `ApplicationStatusLog` (`FromStatus = SUBMITTED/RESUBMITTED`, `ToStatus = UNDER_REVIEW`)<br>5. หากมี `TaskAssignment` สถานะ `ASSIGNED` ระบบอัปเดตเป็น `ACCEPTED` พร้อมบันทึก `AcceptedAt` |
| **Postconditions** | คำขอเปลี่ยนสถานะเป็น `UNDER_REVIEW` เพื่อล็อกไม่ให้ผู้ยื่นแก้ไขระหว่างที่เจ้าหน้าที่กำลังตรวจสอบ |
| **Abnormal Paths** | 3a. คำขออยู่ในสถานะปิดจบแล้ว (`DRAFT`, `APPROVED`, `REJECTED`, `CANCELLED`):<br>&nbsp;&nbsp;3a1. Backend ส่งคืน `400 Bad Request` ("ไม่สามารถรับเรื่องตรวจสอบคำขอในสถานะนี้ได้") |

---

#### U4: เปิดดูรายละเอียดคำขอและพรีวิวเอกสารแนบ (View Application Details & Preview Attachments)
| หัวข้อ | รายละเอียด |
| :--- | :--- |
| **System Use Case** | U4: เปิดดูรายละเอียดคำขอและพรีวิวเอกสารแนบ (View Application Details & Preview Attachments) |
| **ผู้รับผิดชอบ** | B6711504 |
| **Actor** | เจ้าหน้าที่ตรวจสอบ / ผู้ดูแลระบบ (Officer / Admin) |
| **Preconditions** | 1. ผู้ใช้มีสิทธิ์ `inspection.view`<br>2. มี `Application_Id` ของคำขออยู่ในฐานข้อมูล `applications` |
| **ขั้นตอนการทำงาน (Step-by-step)** | 1. ผู้ใช้คลิกเลือกคำขอจากตารางคิวงานเพื่อเข้าสู่ `/inspection/:id`<br>2. ระบบเรียก `GET /api/inspections/{id}` เพื่อดึงข้อมูลครบชุด (`application`, `assignment`, `inspectionRecord`, `approvalDecision`)<br>3. ระบบแสดงข้อมูล 4 ส่วน: การมอบหมายงาน, ข้อมูลผู้ยื่นและ `PlantVarietyDetail`, รายการ `ApplicationDocument`, และ `ApplicationStatusLog`<br>4. เจ้าหน้าที่คลิกปุ่ม "เปิดดูไฟล์" บนเอกสารที่ต้องการ ระบบเปิดลิงก์ผ่าน `GET /api/applications/files/{filename}` ในแท็บใหม่ |
| **Postconditions** | เจ้าหน้าที่เห็นข้อมูลคำขอและเอกสารแนบครบทุกส่วนพร้อมดำเนินการตรวจสอบ |
| **Abnormal Paths** | 2a. ไม่พบ `Application_Id` ที่ระบุ:<br>&nbsp;&nbsp;2a1. Backend ส่งคืน `404 Not Found` ("ไม่พบข้อมูลใบคำขอที่ระบุ") และ Frontend แสดง `StateBlock` พร้อมปุ่มกลับคิวงาน |

---

#### U5: ตรวจเอกสารรายไฟล์และจัดประเภทเหตุผล (Verify Document Item & Categorize Rejection)
| หัวข้อ | รายละเอียด |
| :--- | :--- |
| **System Use Case** | U5: ตรวจเอกสารรายไฟล์และจัดประเภทเหตุผล (Verify Document Item & Categorize Rejection) |
| **ผู้รับผิดชอบ** | B6711504 |
| **Actor** | เจ้าหน้าที่ตรวจสอบ (Officer / Verifier) |
| **Preconditions** | 1. เจ้าหน้าที่รับเรื่องคำขอแล้วหรือคำขออยู่ในสถานะที่ตรวจสอบได้ (`SUBMITTED`, `RESUBMITTED`, `UNDER_REVIEW`, `PENDING_APPROVAL`)<br>2. คำขอมีรายการไฟล์แนบอยู่ใน `Documents[]` |
| **ขั้นตอนการทำงาน (Step-by-step)** | 1. ในส่วน "2. ตรวจสอบเอกสารประกอบคำขอ (`ApplicationDocument`)" เจ้าหน้าที่เลือกผลการตรวจรายไฟล์ (`PENDING`, `PASSED`/`VERIFIED`, `REJECTED`)<br>2. หากเลือก `REJECTED` ระบบแสดงช่องเลือก "ประเภทเหตุผลที่ไม่ผ่าน (`DocumentRejectType`)" จาก 5 หมวดมาตรฐาน (เช่น `DOC_INCOMPLETE`, `DOC_BLURRY`, `DOC_EXPIRED`, `DOC_MISMATCH`, `DOC_OTHER`)<br>3. เจ้าหน้าที่กรอกหมายเหตุ (`OfficerRemark`) แล้วกด "บันทึกผลไฟล์"<br>4. Frontend ส่ง `PUT /api/inspections/{id}/documents/{docId}` พร้อม `VerifyStatus`, `RejectionType_Id`, `OfficerRemark`<br>5. Backend ตรวจสอบเงื่อนไขและอัปเดตเอกสารรายการนั้นลง MongoDB |
| **Postconditions** | เอกสารรายการนั้นมีสถานะ `VerifyStatus`, `RejectionType_Id` และ `OfficerRemark` ล่าสุด ซึ่งแสดงผลตรงกันทั้งฝั่งเจ้าหน้าที่และฝั่งผู้ยื่น |
| **Abnormal Paths** | 4a. เลือก `VerifyStatus = REJECTED` แต่ไม่กรอก `OfficerRemark`:<br>&nbsp;&nbsp;4a1. Frontend และ Backend ป้องกันการบันทึกและแจ้งเตือน `400 Bad Request` ("กรุณาระบุหมายเหตุเมื่อเอกสารไม่ผ่านการตรวจสอบ")<br>5a. ระบุ `RejectionType_Id` หรือ `Document_Id` ที่ไม่มีในระบบ:<br>&nbsp;&nbsp;5a1. Backend ส่งคืน `400 Bad Request` หรือ `404 Not Found` |

---

#### U6: บันทึกแบบประเมินความครบถ้วนและคุณสมบัติพันธุ์พืช (Record Inspection & Forward for Approval)
| หัวข้อ | รายละเอียด |
| :--- | :--- |
| **System Use Case** | U6: บันทึกแบบประเมินความครบถ้วนและคุณสมบัติพันธุ์พืช (Record Inspection & Forward for Approval) |
| **ผู้รับผิดชอบ** | B6711504 |
| **Actor** | เจ้าหน้าที่ตรวจสอบ (Officer / Verifier) |
| **Preconditions** | 1. ผู้ใช้มีสิทธิ์ `inspection.review`<br>2. คำขออยู่ในสถานะ `SUBMITTED`, `RESUBMITTED` หรือ `UNDER_REVIEW` |
| **ขั้นตอนการทำงาน (Step-by-step)** | 1. เจ้าหน้าที่ตรวจสอบเอกสารและคุณสมบัติพันธุ์พืชในส่วนที่ 3 เสร็จสิ้น<br>2. ติ๊กยืนยัน `IsDocumentComplete` (เอกสารครบถ้วน) และ `IsQualificationPassed` (คุณสมบัติผ่านเกณฑ์)<br>3. กรอกความเห็นเพิ่มเติมใน `OfficerComment` แล้วกดปุ่ม "ส่งต่อรออนุมัติ (`PENDING_APPROVAL`)"<br>4. Frontend ส่ง `POST /api/inspections/{id}/decision` ด้วย `action = "PENDING_APPROVAL"`<br>5. Backend อัปเดต `CurrentStatus = "PENDING_APPROVAL"`, สร้าง `InspectionRecord` (`InspectionResult = "PASSED"`) และบันทึก `StatusLogs` |
| **Postconditions** | คำขอเปลี่ยนสถานะเป็น `PENDING_APPROVAL` และมีบันทึกการตรวจสอบ `InspectionRecord` เก็บในฐานข้อมูล |
| **Abnormal Paths** | 5a. คำขอถูกอนุมัติหรือปฏิเสธไปแล้ว:<br>&nbsp;&nbsp;5a1. Backend ส่งคืน `400 Bad Request` ("คำขอนี้ปิดการพิจารณาแล้ว ไม่สามารถบันทึกคำตัดสินซ้ำได้") |

---

#### U7: ส่งกลับคำขอให้ผู้ยื่นแก้ไข (Request Application Revision)
| หัวข้อ | รายละเอียด |
| :--- | :--- |
| **System Use Case** | U7: ส่งกลับคำขอให้ผู้ยื่นแก้ไข (Request Application Revision) |
| **ผู้รับผิดชอบ** | B6711504 |
| **Actor** | เจ้าหน้าที่ตรวจสอบ (Officer / Verifier) |
| **Preconditions** | 1. ผู้ใช้มีสิทธิ์ `inspection.review`<br>2. คำขออยู่ในสถานะที่ตรวจสอบได้ (`SUBMITTED`, `RESUBMITTED`, `UNDER_REVIEW`, `PENDING_APPROVAL`) |
| **ขั้นตอนการทำงาน (Step-by-step)** | 1. เจ้าหน้าที่ระบุรายการเอกสารที่ขอเพิ่มเติม (`additionalDocRequest`) และเหตุผล/คำแนะนำการแก้ไขในช่อง `remark`<br>2. กดปุ่ม "ส่งกลับให้ผู้ยื่นแก้ไข (`NEED_REVISION`)"<br>3. Frontend ส่ง `POST /api/inspections/{id}/decision` ด้วย `action = "NEED_REVISION"`<br>4. Backend อัปเดต `CurrentStatus = "NEED_REVISION"`, บันทึก `InspectionRecord` (`InspectionResult = "NEED_REVISION"`), ปิดงาน `TaskAssignment` เป็น `COMPLETED` และบันทึก `StatusLogs`<br>5. คำขอปลดล็อกให้เกษตรกรแก้ไขในระบบที่ 3 (`U8` ฝั่งผู้ยื่น) |
| **Postconditions** | สถานะคำขอเป็น `NEED_REVISION` พร้อมบันทึกข้อเสนอแนะและประวัติใน `ApplicationStatusLog` |
| **Abnormal Paths** | 3a. กดส่งกลับแก้ไขโดยไม่ระบุเหตุผล (`remark` ว่าง):<br>&nbsp;&nbsp;3a1. ระบบแจ้งเตือน `400 Bad Request` ("กรุณาระบุเหตุผลหรือหมายเหตุแจ้งผู้ยื่นคำขอ") และไม่เปลี่ยนสถานะคำขอ |

---

#### U8: อนุมัติคำขอรับรองและขึ้นทะเบียน (Approve Plant Variety Application)
| หัวข้อ | รายละเอียด |
| :--- | :--- |
| **System Use Case** | U8: อนุมัติคำขอรับรองและขึ้นทะเบียน (Approve Plant Variety Application) |
| **ผู้รับผิดชอบ** | B6711504 |
| **Actor** | ผู้อนุมัติ / เจ้าหน้าที่ผู้มีอำนาจ (Approver / Officer) |
| **Preconditions** | 1. ผู้ใช้มีสิทธิ์ `inspection.approve`<br>2. คำขออยู่ในสถานะที่ตรวจสอบ/พิจารณาได้ (เช่น `UNDER_REVIEW` หรือ `PENDING_APPROVAL`) |
| **ขั้นตอนการทำงาน (Step-by-step)** | 1. ผู้อนุมัติตรวจสอบผลการตรวจเอกสารและคุณสมบัติ (`IsDocumentComplete = true`, `IsQualificationPassed = true`)<br>2. กรอกความเห็น/เหตุผลการอนุมัติในช่อง `remark` แล้วกดปุ่ม "อนุมัติคำขอ (`APPROVED`)"<br>3. Frontend ส่ง `POST /api/inspections/{id}/decision` ด้วย `action = "APPROVED"`<br>4. Backend อัปเดต `CurrentStatus = "APPROVED"` และบันทึกเวลา `ApprovedAt`<br>5. Backend บันทึก `InspectionRecord` (`PASSED`), สร้าง `ApprovalDecision` (`Decision = "APPROVED"`), อัปเดต `TaskAssignment` เป็น `COMPLETED` และเพิ่ม `StatusLogs` |
| **Postconditions** | คำขอได้รับการอนุมัติสมบูรณ์ (`APPROVED`) พร้อมข้อมูล `ApprovalDecision` เพื่อใช้เชื่อมต่อไปยังระบบทะเบียนพันธุ์พืชและระบบใบรับรอง |
| **Abnormal Paths** | 4a. มีความพยายามกดอนุมัติซ้ำหลังจากคำขอเป็น `APPROVED` / `REJECTED` แล้ว:<br>&nbsp;&nbsp;4a1. Backend ปฏิเสธด้วย `400 Bad Request` ("คำขอนี้ปิดการพิจารณาแล้ว ไม่สามารถบันทึกคำตัดสินซ้ำได้") |

---

#### U9: ปฏิเสธคำขอรับรองและขึ้นทะเบียน (Reject Plant Variety Application)
| หัวข้อ | รายละเอียด |
| :--- | :--- |
| **System Use Case** | U9: ปฏิเสธคำขอรับรองและขึ้นทะเบียน (Reject Plant Variety Application) |
| **ผู้รับผิดชอบ** | B6711504 |
| **Actor** | ผู้อนุมัติ / เจ้าหน้าที่ผู้มีอำนาจ (Approver / Officer) |
| **Preconditions** | 1. ผู้ใช้มีสิทธิ์ `inspection.approve`<br>2. คำขออยู่ในสถานะที่ยังพิจารณาได้ (`SUBMITTED`, `RESUBMITTED`, `UNDER_REVIEW`, `PENDING_APPROVAL`) |
| **ขั้นตอนการทำงาน (Step-by-step)** | 1. ผู้อนุมัติระบุเหตุผลที่ไม่สามารถอนุมัติได้ในช่อง `remark` (`DecisionReason`)<br>2. กดปุ่ม "ไม่อนุมัติคำขอ (`REJECTED`)"<br>3. Frontend ส่ง `POST /api/inspections/{id}/decision` ด้วย `action = "REJECTED"`<br>4. Backend อัปเดต `CurrentStatus = "REJECTED"`, บันทึก `InspectionRecord` (`FAILED`), สร้าง `ApprovalDecision` (`Decision = "REJECTED"`), ปิดงาน `TaskAssignment` เป็น `COMPLETED` และบันทึก `StatusLogs` |
| **Postconditions** | คำขอถูกปิดการพิจารณาด้วยสถานะ `REJECTED` พร้อมบันทึกเหตุผลชัดเจนและไม่สามารถแก้ไขหรือยื่นตัดสินใหม่ได้ |
| **Abnormal Paths** | 3a. กด "ไม่อนุมัติคำขอ" โดยไม่กรอกเหตุผล (`remark` ว่าง):<br>&nbsp;&nbsp;3a1. Frontend และ Backend แจ้งเตือน `400 Bad Request` ("กรุณาระบุเหตุผลหรือหมายเหตุแจ้งผู้ยื่นคำขอ") |

---

#### U10: ดูประวัติการพิจารณาและบันทึกการเปลี่ยนสถานะ (View Decision History & Status Audit Log)
| หัวข้อ | รายละเอียด |
| :--- | :--- |
| **System Use Case** | U10: ดูประวัติการพิจารณาและบันทึกการเปลี่ยนสถานะ (View Decision History & Status Audit Log) |
| **ผู้รับผิดชอบ** | B6711504 |
| **Actor** | เจ้าหน้าที่ตรวจสอบ / ผู้ดูแลระบบ (Officer / Admin) |
| **Preconditions** | 1. ผู้ใช้มีสิทธิ์ `inspection.view`<br>2. มีคำขอที่เคยผ่านการตรวจสอบหรือตัดสินแล้วในระบบ |
| **ขั้นตอนการทำงาน (Step-by-step)** | 1. ผู้ใช้คลิกเมนู "ประวัติการพิจารณา" (`/inspection/history`)<br>2. ระบบดึงข้อมูลจาก `GET /api/inspections/queue` และกรองแสดงแท็บคำขอที่ดำเนินการแล้ว (`NEED_REVISION`, `APPROVED`, `REJECTED`)<br>3. ผู้ใช้กดปุ่ม "ดูผลพิจารณา" เพื่อเปิดดู `InspectionRecord`, `ApprovalDecision` และไทม์ไลน์ `ApplicationStatusLog` เรียงตามเวลาล่าสุด |
| **Postconditions** | เจ้าหน้าที่หรือผู้ดูแลระบบสามารถตรวจสอบย้อนหลังได้ว่าคำขอใดถูกตรวจสอบและตัดสินโดยใคร เมื่อใด และด้วยเหตุผลใด |
| **Abnormal Paths** | 2a. ยังไม่มีคำขอที่พิจารณาเสร็จสิ้น:<br>&nbsp;&nbsp;2a1. ระบบแสดง `StateBlock` แจ้งว่าไม่พบรายการตามเงื่อนไข |

---

## Use Case Diagram

> ไฟล์ต้นฉบับสำหรับแก้ไข/แคปภาพใน Draw.io: `C:\Users\aonza\Downloads\use_case_diagram_inspection.drawio`

```mermaid
flowchart LR
    Admin(["ผู้ดูแลระบบ (Admin)"])
    Officer(["เจ้าหน้าที่ / ผู้อนุมัติ (Officer / Approver)"])

    subgraph Sys["ระบบตรวจสอบและอนุมัติคำขอ"]
        U1(("U1: ค้นหาและกรองคิวคำขอ"))
        U2(("U2: มอบหมายงานตรวจสอบ"))
        U3(("U3: รับเรื่องตรวจสอบ"))
        U4(("U4: ดูรายละเอียดและพรีวิวไฟล์"))
        U5(("U5: ตรวจเอกสารรายไฟล์และระบุเหตุผล"))
        U6(("U6: บันทึกแบบประเมินและส่งรออนุมัติ"))
        U7(("U7: ส่งกลับให้ผู้ยื่นแก้ไข"))
        U8(("U8: อนุมัติคำขอ"))
        U9(("U9: ปฏิเสธคำขอ"))
        U10(("U10: ดูประวัติการพิจารณาและ Log"))
    end

    Admin --> U1
    Admin --> U2
    Admin --> U10

    Officer --> U1
    Officer --> U3
    Officer --> U4
    Officer --> U5
    Officer --> U6
    Officer --> U7
    Officer --> U8
    Officer --> U9
    Officer --> U10
```

---

## Activity Diagram

> ไฟล์ต้นฉบับสำหรับแก้ไข/แคปภาพใน Draw.io: `C:\Users\aonza\Downloads\activity_diagram_inspection.drawio`

```mermaid
flowchart TD
    Start(( )) --> A1["เข้าสู่เมนูคิวคำขอรอตรวจสอบ (InspectionQueueView)"]
    A1 --> A2["ดึงรายการคำขอจากฐานข้อมูลและกรองตามสถานะ / ความเร่งด่วน"]
    A2 --> A3["เลือกคำขอที่รอตรวจ (SUBMITTED / RESUBMITTED) และมอบหมายงาน (ถ้ามี)"]
    A3 --> A4["กดรับเรื่องตรวจสอบ → เปลี่ยนสถานะเป็น UNDER_REVIEW และบันทึก StatusLog"]
    A4 --> A5["เปิดดูรายละเอียดคำขอ พันธุ์พืช และพรีวิวเอกสารแนบทีละรายการ"]
    A5 --> A6["บันทึกผลตรวจรายไฟล์ (VERIFIED / REJECTED + DocumentRejectType + OfficerRemark)"]
    A6 --> D1{"เอกสารและคุณสมบัติ<br/>ครบถ้วนหรือไม่?"}
    D1 -- "ไม่ครบ / ต้องแก้ไข" --> R1["ระบุเอกสารขอเพิ่ม/หมายเหตุ และกดส่งกลับแก้ไข (NEED_REVISION)"]
    R1 --> R2["บันทึก InspectionRecord และ StatusLog → ส่งกลับให้ผู้ยื่นแก้ไข"]
    R2 --> End(( ))
    D1 -- "ครบถ้วน / พิจารณาขั้นสุดท้าย" --> D2{"ผลการพิจารณาอนุมัติ"}
    D2 -- "ส่งต่อรออนุมัติ" --> P1["เปลี่ยนสถานะเป็น PENDING_APPROVAL และบันทึก InspectionRecord"]
    P1 --> D2
    D2 -- "อนุมัติ (APPROVED)" --> AP1["บันทึก ApprovalDecision, ApprovedAt, อัปเดตสถานะเป็น APPROVED และปิดงาน"]
    AP1 --> End
    D2 -- "ไม่อนุมัติ (REJECTED)" --> RJ1["ระบุ DecisionReason, บันทึก ApprovalDecision, อัปเดตเป็น REJECTED และปิดงาน"]
    RJ1 --> End
```
