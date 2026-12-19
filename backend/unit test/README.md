# ความสัมพันธ์ระหว่าง Use Case และ Test Case

รายการนี้จัดจากหน้าจอและเมธอดที่มีในโครงการ ใช้ชื่ออธิบายแทนรหัส System Use Case ทางการ ซึ่งยังไม่มีรายการฉบับเต็มในโครงการ แต่ละแถวเลือกหนึ่งกรณีทดสอบ

## ระบบจัดการผู้ใช้งาน

| System Use Case | Test Case | เมธอด |
|---|---|---|
| ดูรายชื่อบัญชี | TC-01 | listsAccountsByName |
| สร้างบัญชี | TC-02 | createsAccountWithNormalizedEmail |
| แก้ไขบัญชี | TC-03 | updatesAccountDetails |
| ดูข้อมูลส่วนตัว | TC-04 | loadsProfile |
| แก้ไขข้อมูลส่วนตัว | TC-05 | updatesProfileContactDetails |
| ส่งรายการแจ้งปัญหา | TC-06 | createsSupportRequest |

## ระบบเช็กลิสต์และเอกสาร

| System Use Case | Test Case | เมธอด |
|---|---|---|
| ดูแม่แบบ | TC-01 | listsTemplates |
| สร้างแม่แบบ | TC-02 | createsTemplate |
| เปลี่ยนสถานะแม่แบบ | TC-03 | deactivatesTemplate |
| แนบไฟล์ตัวอย่าง | TC-04 | attachesSampleFile |
| ดูรายการเช็กลิสต์ | TC-05 | listsMyChecklists |
| สร้างเช็กลิสต์ | TC-06 | createsChecklistFromTemplate |
| ดูรายละเอียดเช็กลิสต์ | TC-07 | loadsChecklistDetails |
| ติ๊กรายการ | TC-08 | checksCompletedItem |
| อัปโหลดไฟล์แนบ | TC-09 | uploadsDocument |
| ลบไฟล์แนบ | TC-10 | removesDocument |

ตารางนี้ครอบคลุมเฉพาะกระบวนงานข้อมูลที่ระบุข้างต้น ยังไม่ได้ครอบคลุมทุกหน้าจอ เช่น ตารางสิทธิ์ ประวัติการใช้งาน การพิจารณารายการแจ้งปัญหา และการดาวน์โหลดไฟล์ หากมีรายการ Use Case ทางการ ให้เทียบชื่อและรหัสกับรายการนั้นก่อนสรุปความครอบคลุม

รันจากโฟลเดอร์ backend ด้วย JDK 17

```powershell
mvn "-Dtest=UserManagementTest,ChecklistDocumentsTest" test
```

ตารางผลแต่ละระบบแสดงสถานะที่ JUnit รายงานจริง สถานะ SKIP รวมกรณีที่ถูกข้ามหรือยุติ
