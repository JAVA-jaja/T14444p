-- ============================================================================
-- T14444 — Module U10: Analytics & Reporting
-- PostgreSQL Schema (for Lab Testing & Future Backend Integration)
-- ============================================================================

-- 1. กองงานส่วนกลาง (U10-01)
CREATE TABLE IF NOT EXISTS u10_pool_tasks (
    id              VARCHAR(32) PRIMARY KEY,
    crop_name       VARCHAR(150) NOT NULL,
    area_name       VARCHAR(100) NOT NULL,
    cert_type       VARCHAR(100) NOT NULL,
    submitted_at    DATE NOT NULL,
    assigned_to     VARCHAR(120),
    claimed_at      TIMESTAMP,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. คำขอช่วยงานระหว่างเจ้าหน้าที่ (U10-01)
CREATE TABLE IF NOT EXISTS u10_help_requests (
    id              VARCHAR(32) PRIMARY KEY,
    req_id          VARCHAR(32) NOT NULL REFERENCES u10_pool_tasks(id) ON DELETE CASCADE,
    crop_name       VARCHAR(150) NOT NULL,
    from_officer    VARCHAR(120) NOT NULL,
    to_officer      VARCHAR(120) NOT NULL,
    note            TEXT,
    status          VARCHAR(30) NOT NULL DEFAULT 'รอตอบรับ'
                    CHECK (status IN ('รอตอบรับ', 'ยินยอม', 'ปฏิเสธ')),
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    responded_at    TIMESTAMP
);

-- 3. เป้าหมาย SLA (U10-03) — ล็อก initial_target_days ไว้เสมอ
CREATE TABLE IF NOT EXISTS u10_sla_targets (
    id                  SERIAL PRIMARY KEY,
    period_key          VARCHAR(16) NOT NULL, -- '7d', '30d', '90d'
    step_name           VARCHAR(200) NOT NULL,
    initial_target_days INT NOT NULL CHECK (initial_target_days >= 1),
    current_target_days INT NOT NULL CHECK (current_target_days >= 1),
    UNIQUE (period_key, step_name)
);

-- 4. ประวัติการปรับเป้าหมาย SLA (Audit Log)
CREATE TABLE IF NOT EXISTS u10_sla_audit_logs (
    id                  VARCHAR(32) PRIMARY KEY,
    period_key          VARCHAR(16) NOT NULL,
    step_name           VARCHAR(200) NOT NULL,
    from_days           INT NOT NULL,
    to_days             INT NOT NULL,
    initial_locked_days INT NOT NULL,
    changed_by          VARCHAR(120) NOT NULL,
    changed_at          TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 5. Log การค้นหา (U10-04) — รองรับสรุปรายวัน/สัปดาห์/เดือน/ปี
CREATE TABLE IF NOT EXISTS u10_search_logs (
    id              SERIAL PRIMARY KEY,
    query_text      VARCHAR(255) NOT NULL,
    category        VARCHAR(30) NOT NULL CHECK (category IN ('plant', 'law', 'zero_result')),
    result_count    INT NOT NULL DEFAULT 0,
    searched_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 6. ปัญหาที่พบบ่อย (U10-09)
CREATE TABLE IF NOT EXISTS u10_common_issues (
    id              VARCHAR(32) PRIMARY KEY,
    issue_type      VARCHAR(30) NOT NULL CHECK (issue_type IN ('checklist', 'rejection')),
    title           TEXT NOT NULL,
    plant_name      VARCHAR(150),
    cert_type       VARCHAR(50),
    occurrence_cnt  INT NOT NULL DEFAULT 0
);

-- 7. รายการปรับปรุงเนื้อหา (U10-10) — ป้องกันรายการซ้ำด้วย UNIQUE(source_type, source_key)
CREATE TABLE IF NOT EXISTS u10_content_improvements (
    id              VARCHAR(32) PRIMARY KEY,
    source_type     VARCHAR(20) NOT NULL, -- 'U10-09', 'U10-04'
    source_key      VARCHAR(64) NOT NULL,
    title           TEXT NOT NULL,
    target_category VARCHAR(100) DEFAULT 'คู่มือเกษตรกร',
    target_link     VARCHAR(120),
    target_label    VARCHAR(120),
    old_text        TEXT,
    new_text        TEXT,
    reviewer        VARCHAR(120),
    status          VARCHAR(30) NOT NULL DEFAULT 'ใหม่'
                    CHECK (status IN ('ใหม่', 'กำลังทำ', 'รอตรวจสอบ', 'เสร็จ', 'ไม่ดำเนินการ')),
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (source_type, source_key)
);

CREATE TABLE IF NOT EXISTS u10_content_improvement_history (
    id              SERIAL PRIMARY KEY,
    improvement_id  VARCHAR(32) NOT NULL REFERENCES u10_content_improvements(id) ON DELETE CASCADE,
    status          VARCHAR(30) NOT NULL,
    changed_by      VARCHAR(120) NOT NULL,
    changed_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 8. แม่แบบรายงาน (U10-07)
CREATE TABLE IF NOT EXISTS u10_report_templates (
    id                      SERIAL PRIMARY KEY,
    template_type           VARCHAR(50) NOT NULL DEFAULT 'executive',
    agency_name             VARCHAR(255) NOT NULL,
    logo_name               VARCHAR(150),
    footer_text             TEXT,
    include_executive_note  BOOLEAN DEFAULT TRUE,
    executive_note          TEXT,
    updated_at              TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 9. ประวัติการส่งออกรายงาน (U10-05, U10-06)
CREATE TABLE IF NOT EXISTS u10_export_history (
    id              VARCHAR(32) PRIMARY KEY,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by      VARCHAR(120) NOT NULL,
    format          VARCHAR(20) NOT NULL CHECK (format IN ('PDF', 'Excel')),
    granularity     VARCHAR(20) NOT NULL DEFAULT 'weekly',
    filters_json    JSONB NOT NULL,
    filter_summary  TEXT NOT NULL,
    sections_json   JSONB NOT NULL
);

-- 10. ข้อมูลพันธุ์พืชและกฎหมายสำหรับเกษตรกร (U10-08)
CREATE TABLE IF NOT EXISTS u10_farmer_plants (
    id              VARCHAR(64) PRIMARY KEY,
    user_id         VARCHAR(64) NOT NULL,
    plant_name      VARCHAR(150) NOT NULL,
    variety         VARCHAR(150) NOT NULL,
    cert_type       VARCHAR(100) NOT NULL
);

CREATE TABLE IF NOT EXISTS u10_plant_laws (
    id              SERIAL PRIMARY KEY,
    farmer_plant_id VARCHAR(64) NOT NULL REFERENCES u10_farmer_plants(id) ON DELETE CASCADE,
    law_code        VARCHAR(120) NOT NULL,
    law_name        TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS u10_law_versions (
    id              SERIAL PRIMARY KEY,
    plant_law_id    INT NOT NULL REFERENCES u10_plant_laws(id) ON DELETE CASCADE,
    version_no      INT NOT NULL,
    effective_date  VARCHAR(20) NOT NULL, -- พ.ศ. เช่น '20/09/2569'
    summary         TEXT NOT NULL,
    is_current      BOOLEAN NOT NULL DEFAULT FALSE
);
