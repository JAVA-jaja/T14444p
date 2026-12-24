# ความสัมพันธ์ระหว่าง Use Case และ Test Case

รายการนี้จัดจากหน้าจอและเมธอดที่มีในโครงการ ใช้ชื่ออธิบายแทนรหัส System Use Case ทางการ ซึ่งยังไม่มีรายการฉบับเต็มในโครงการ หนึ่ง Use Case มีได้หลายกรณีทดสอบ

## ระบบจัดการผู้ใช้งาน

| System Use Case | Test Case | เมธอด |
|---|---|---|
| ดูรายชื่อบัญชี | TC-01, TC-07 | listsAccountsByName, listsNoAccounts |
| สร้างบัญชี | TC-02, TC-08, TC-09 | createsAccountWithNormalizedEmail, rejectsDuplicateEmail, rejectsBlankAccountName |
| แก้ไขบัญชี | TC-03, TC-10 | updatesAccountDetails, reportsMissingAccountOnUpdate |
| ดูข้อมูลส่วนตัว | TC-04, TC-11 | loadsProfile, reportsMissingProfile |
| แก้ไขข้อมูลส่วนตัว | TC-05, TC-12 | updatesProfileContactDetails, rejectsInvalidProfileEmail |
| ส่งรายการแจ้งปัญหา | TC-06, TC-13 | createsSupportRequest, rejectsUnknownSupportCategory |

## ระบบเช็กลิสต์และเอกสาร

| System Use Case | Test Case | เมธอด |
|---|---|---|
| ดูแม่แบบ | TC-01, TC-11 | listsTemplates, listsNoTemplates |
| สร้างแม่แบบ | TC-02, TC-12, TC-13 | createsTemplate, rejectsDuplicateTemplateItems, rejectsOversizedTemplateLimit |
| เปลี่ยนสถานะแม่แบบ | TC-03, TC-14 | deactivatesTemplate, reportsMissingTemplateOnStatusChange |
| แนบไฟล์ตัวอย่าง | TC-04, TC-15 | attachesSampleFile, reportsMissingSampleItem |
| ดูรายการเช็กลิสต์ | TC-05, TC-16 | listsMyChecklists, listsNoChecklists |
| สร้างเช็กลิสต์ | TC-06, TC-17 | createsChecklistFromTemplate, rejectsInactiveTemplate |
| ดูรายละเอียดเช็กลิสต์ | TC-07, TC-18 | loadsChecklistDetails, reportsMissingChecklist |
| ติ๊กรายการ | TC-08, TC-19, TC-20 | checksCompletedItem, rejectsCheckWithoutRequiredFile, resetsReadinessWhenUnchecked |
| อัปโหลดไฟล์แนบ | TC-09, TC-21 | uploadsDocument, replacesDocument |
| ลบไฟล์แนบ | TC-10, TC-22 | removesDocument, removesOptionalDocument |

ตารางนี้ครอบคลุมเฉพาะกระบวนงานข้อมูลที่ระบุข้างต้น ยังไม่ได้ครอบคลุมทุกหน้าจอ เช่น ตารางสิทธิ์ ประวัติการใช้งาน การพิจารณารายการแจ้งปัญหา และการดาวน์โหลดไฟล์ หากมีรายการ Use Case ทางการ ให้เทียบชื่อและรหัสกับรายการนั้นก่อนสรุปความครอบคลุม

รันจากโฟลเดอร์ backend ด้วย JDK 17

```powershell
mvn "-Dtest=UserManagementTest,ChecklistDocumentsTest" test
```

ตารางผลแต่ละระบบแสดงสถานะที่ JUnit รายงานจริง สถานะ SKIP รวมกรณีที่ถูกข้ามหรือยุติ
