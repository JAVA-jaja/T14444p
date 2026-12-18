import test from 'node:test'
import assert from 'node:assert/strict'

const API_BASE = process.env.API_BASE_URL || 'http://localhost:8080/api'

async function api (method, path, body, role = 'Verifier') {
  const res = await fetch(`${API_BASE}${path}`, {
    method,
    headers: {
      'Content-Type': 'application/json',
      Accept: 'application/json',
      'X-User-Name': role === 'Farmer' ? 'farmer' : 'verifier',
      'X-User-Role': role
    },
    body: body !== undefined ? JSON.stringify(body) : undefined
  })
  const data = await res.json().catch(() => null)
  return { status: res.status, data }
}

function applicationPayload () {
  return {
    ApplicationType: 'ขึ้นทะเบียนพันธุ์พืชใหม่',
    Applicant_Id: 1001,
    Applicant: {
      Applicant_Id: 1001,
      FullName: 'สมชาย ใจดี',
      Citizen_Id: '1450900123456',
      Phone: '081-234-5678',
      Address: '99 หมู่ 4 ต.บางใหญ่ จ.นนทบุรี 11140'
    },
    PlantVarietyDetail: {
      CropType: 'ข้าว',
      VarietyNameTH: 'ข้าวหอมตรวจอนุมัติ 69',
      VarietyNameEN: 'Inspection Rice 69',
      OriginHistory: 'คัดเลือกสายพันธุ์บริสุทธิ์',
      MorphologyTrait: 'ทรงกอตั้งตรง เมล็ดเรียวยาว',
      PlantingLocation: 'แปลงทดลอง ต.บางใหญ่ จ.นนทบุรี'
    },
    Documents: [
      {
        FileName: 'plant_photo.jpg',
        FileUrl: '/api/applications/files/sample.jpg',
        FileType: 'เอกสารแสดงลักษณะประจำพันธุ์ (DUS / ภาพถ่ายพันธุ์พืช)'
      }
    ],
    submitNow: true
  }
}

test('Application Inspection and Approval System (UC4.1 - UC4.4)', async t => {
  const created = await api('POST', '/applications', applicationPayload(), 'Farmer')
  assert.equal(created.status, 201)
  const appId = created.data.Application_Id
  const docId = created.data.Documents[0].Document_Id

  await t.test('TC-01_AssignTask_ValidOfficerAndPriority', async () => {
    const res = await api('POST', `/inspections/${appId}/assign`, {
      AssignedOfficer_Id: 2001,
      AssignedOfficerName: 'นายสมชาย ตรวจดี (เจ้าหน้าที่ตรวจพันธุ์พืช)',
      PriorityLevel: 'HIGH'
    }, 'Admin')
    assert.equal(res.status, 200)
    assert.equal(res.data.AssignmentStatus, 'ASSIGNED')
    assert.equal(res.data.PriorityLevel, 'HIGH')
  })

  await t.test('TC-02_StartReview_SubmittedToUnderReview', async () => {
    const res = await api('POST', `/inspections/${appId}/start-review`, {})
    assert.equal(res.status, 200)
    assert.equal(res.data.application.CurrentStatus, 'UNDER_REVIEW')
    assert.equal(res.data.assignment.AssignmentStatus, 'ACCEPTED')
  })

  await t.test('TC-03_VerifyDocument_RejectWithoutRemark_Returns400', async () => {
    const res = await api('PUT', `/inspections/${appId}/documents/${docId}`, {
      VerifyStatus: 'REJECTED',
      RejectionType_Id: 2,
      OfficerRemark: ''
    })
    assert.equal(res.status, 400)
    assert.ok(res.data?.message)
  })

  await t.test('TC-04_RequestRevision_NeedRevision', async () => {
    const res = await api('POST', `/inspections/${appId}/decision`, {
      action: 'NEED_REVISION',
      isDocumentComplete: false,
      isQualificationPassed: true,
      additionalDocRequest: 'กรุณาแนบภาพถ่ายเมล็ดคมชัดเพิ่มเติม',
      remark: 'เอกสารภาพถ่ายยังไม่ชัดเจน ส่งกลับให้ผู้ยื่นแก้ไข'
    })
    assert.equal(res.status, 200)
    assert.equal(res.data.application.CurrentStatus, 'NEED_REVISION')
    assert.equal(res.data.inspectionRecord.InspectionResult, 'NEED_REVISION')
  })

  await t.test('TC-05_ApproveApplication_Approved', async () => {
    const resubmitted = await api('PUT', `/applications/${appId}`, applicationPayload(), 'Farmer')
    assert.equal(resubmitted.status, 200)
    assert.equal(resubmitted.data.CurrentStatus, 'RESUBMITTED')

    const res = await api('POST', `/inspections/${appId}/decision`, {
      action: 'APPROVED',
      isDocumentComplete: true,
      isQualificationPassed: true,
      remark: 'เอกสารและคุณสมบัติผ่านเกณฑ์ อนุมัติคำขอ'
    })
    assert.equal(res.status, 200)
    assert.equal(res.data.application.CurrentStatus, 'APPROVED')
    assert.equal(res.data.approvalDecision.Decision, 'APPROVED')
    assert.equal(res.data.assignment.AssignmentStatus, 'COMPLETED')
  })
})
