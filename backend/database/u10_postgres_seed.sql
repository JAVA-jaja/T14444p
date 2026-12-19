-- ============================================================================
-- T14444 — Module U10: Mock Seed Data for PostgreSQL (Lab Testing)
-- ============================================================================

INSERT INTO u10_pool_tasks (id, crop_name, area_name, cert_type, submitted_at, assigned_to) VALUES
('REQ-2569-0198', 'ข้าวหอมมะลิ 105', 'ภาคเหนือ', 'มาตรฐาน GAP', '2026-11-28', NULL),
('REQ-2569-0201', 'ทุเรียนหมอนทอง', 'ภาคกลาง', 'มาตรฐาน GAP', '2026-11-29', NULL),
('REQ-2569-0204', 'มันสำปะหลังเกษตรศาสตร์ 50', 'ภาคตะวันออกเฉียงเหนือ', 'คุ้มครองพันธุ์พืชใหม่ (PVP)', '2026-11-30', NULL)
ON CONFLICT (id) DO NOTHING;

INSERT INTO u10_help_requests (id, req_id, crop_name, from_officer, to_officer, note, status) VALUES
('HLP-01', 'REQ-2569-0198', 'ข้าวหอมมะลิ 105', 'สมชาย ใจดี', 'วิภาดา รักงาน', 'รบกวนช่วยตรวจเอกสารพื้นที่ปลูก', 'รอตอบรับ'),
('HLP-02', 'REQ-2569-0201', 'ทุเรียนหมอนทอง', 'วิภาดา รักงาน', 'สมชาย ใจดี', 'ช่วยตรวจซ้ำแปลงที่ 2', 'ยินยอม')
ON CONFLICT (id) DO NOTHING;

INSERT INTO u10_sla_targets (period_key, step_name, initial_target_days, current_target_days) VALUES
('30d', 'รับคำขอและตรวจเอกสารเบื้องต้น', 2, 2),
('30d', 'ตรวจสอบข้อกำหนดตามพืชและพื้นที่', 5, 5),
('30d', 'ตรวจประเมินภาคสนาม', 7, 7),
('30d', 'พิจารณาอนุมัติและออกใบรับรอง', 3, 3)
ON CONFLICT (period_key, step_name) DO NOTHING;

INSERT INTO u10_common_issues (id, issue_type, title, plant_name, cert_type, occurrence_cnt) VALUES
('iss-1', 'checklist', 'ไม่มีบันทึกการใช้สารเคมีและปุ๋ยย้อนหลัง 6 เดือน', 'ข้าวหอมมะลิ 105', 'gap', 64),
('iss-2', 'checklist', 'แผนผังแปลงปลูกไม่ระบุพิกัด GPS ชัดเจน', 'ลำไยอีดอ', 'gap', 49),
('iss-3', 'checklist', 'เอกสารรับรองแหล่งที่มาของเมล็ดพันธุ์ไม่ครบถ้วน', 'ข้าวโพดหวานลูกผสม', 'pvp', 31),
('rej-1', 'rejection', 'ไม่ผ่านเกณฑ์ระยะห่างพื้นที่กันชน (Buffer Zone)', NULL, 'gap', 42)
ON CONFLICT (id) DO NOTHING;

INSERT INTO u10_content_improvements (id, source_type, source_key, title, target_link, target_label, status) VALUES
('IMP-001', 'U10-09', 'iss-1', 'เพิ่มตัวอย่างแบบฟอร์มบันทึกการใช้สารเคมี 6 เดือนในหน้าคำแนะนำ GAP', '/platform/7', 'ระบบเช็กลิสต์และเอกสาร', 'กำลังทำ'),
('IMP-002', 'U10-04', 'zq-2', 'เพิ่มคำสำคัญและบทความเรื่อง "ต่ออายุ PVP ออนไลน์"', '/platform/9', 'ระบบคลังกฎหมายและมาตรฐาน', 'ใหม่')
ON CONFLICT (id) DO NOTHING;

INSERT INTO u10_report_templates (template_type, agency_name, logo_name, footer_text) VALUES
('executive', 'กรมวิชาการเกษตร — ศูนย์สารสนเทศสิทธิพันธุ์พืช', 'doa-logo.png', 'เอกสารนี้สร้างโดยระบบสารสนเทศสิทธิพันธุ์พืช เพื่อใช้ในการอ้างอิงภายในหน่วยงานเท่านั้น');

INSERT INTO u10_farmer_plants (id, user_id, plant_name, variety, cert_type) VALUES
('plant-jasmine-105', 'farmer_1', 'ข้าวหอมมะลิ 105', 'ขาวดอกมะลิ 105', 'มาตรฐาน GAP'),
('plant-longan-edor', 'farmer_1', 'ลำไยอีดอ', 'อีดอ', 'เกษตรอินทรีย์'),
('plant-durian-monthong', 'farmer_1', 'ทุเรียนหมอนทอง', 'หมอนทอง', 'คุ้มครองพันธุ์พืชใหม่ (PVP)')
ON CONFLICT (id) DO NOTHING;
