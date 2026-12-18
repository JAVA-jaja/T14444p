import test from 'node:test'
import assert from 'node:assert/strict'

const API_BASE = process.env.API_BASE_URL || 'http://localhost:8080/api'

async function api (method, path, body) {
  const res = await fetch(`${API_BASE}${path}`, {
    method,
    headers: {
      'Content-Type': 'application/json',
      Accept: 'application/json',
      'X-User-Name': 'farmer',
      'X-User-Role': 'Farmer'
    },
    body: body !== undefined ? JSON.stringify(body) : undefined
  })
  const data = await res.json().catch(() => null)
  return { status: res.status, data }
}

async function uploadSamplePdf (filename = 'plant_form_pp01.pdf') {
  const fd = new FormData()
  const pdfBytes = new Blob(['%PDF-1.4\n%SeedRights test file\n'], { type: 'application/pdf' })
  fd.append('file', pdfBytes, filename)
  const res = await fetch(`${API_BASE}/applications/files`, {
    method: 'POST',
    headers: {
      'X-User-Name': 'farmer',
      'X-User-Role': 'Farmer'
    },
    body: fd
  })
  const data = await res.json().catch(() => null)
  return { status: res.status, data }
}

function buildPayload ({ submitNow = false, citizenId = '1450900123456', docs } = {}) {
  return {
    ApplicationType: 'ขึ้นทะเบียนพันธุ์พืชใหม่',
    Applicant_Id: 1001,
    Applicant: {
      Applicant_Id: 1001,
      FullName: 'สมชาย ใจดี',
      Citizen_Id: citizenId,
      Phone: '081-234-5678',
      Address: '99 หมู่ 4 ต.บางใหญ่ จ.นนทบุรี 11140'
    },
    PlantVarietyDetail: {
      CropType: 'ข้าว',
      VarietyNameTH: 'ข้าวหอม SeedRights 69',
      VarietyNameEN: 'SeedRights Rice 69',
      OriginHistory: 'คัดเลือกสายพันธุ์บริสุทธิ์จากการผสมพันธุ์',
      MorphologyTrait: 'ลำต้นสูง 110 ซม. เมล็ดเรียวยาว (Distinctness)',
      PlantingLocation: 'แปลงทดลอง ต.บางใหญ่ จ.นนทบุรี'
    },
    Documents: docs ?? [
      {
        FileName: 'application_pp01.pdf',
        FileUrl: '/api/applications/files/sample.pdf',
        FileType: 'แบบคำขอรับรอง/ขึ้นทะเบียน (พ.พ. 1)'
      }
    ],
    submitNow
  }
}

test('Application and Registration Submission System (U1 - U10)', async t => {
  let draftId = null
  let submittedId = null

  // U1 + U3: กรอกแบบฟอร์ม พ.พ. 01 และบันทึกเป็นฉบับร่าง (Save Application as Draft)
  await t.test('TC-01_U3_SaveApplicationAsDraft', async () => {
    const res = await api('POST', '/applications', buildPayload({ submitNow: false }))
    assert.equal(res.status, 201)
    assert.equal(res.data.CurrentStatus, 'DRAFT')
    assert.ok(res.data.Application_Id > 0)
    assert.ok(res.data.StatusLogs.some(l => l.ToStatus === 'DRAFT'))
    draftId = res.data.Application_Id
  })

  // U2 + U4 + U5: อัปโหลดเอกสาร (U2), ตรวจสอบข้อมูลครบถ้วน (U5), และส่งคำขอ (U4)
  await t.test('TC-02_U2_U4_U5_UploadAndSubmitApplication', async () => {
    const upload = await uploadSamplePdf('pp01_signed.pdf')
    assert.equal(upload.status, 201)
    assert.ok(upload.data.fileUrl)

    const payload = buildPayload({
      submitNow: true,
      docs: [
        {
          FileName: upload.data.fileName,
          FileUrl: upload.data.fileUrl,
          FileType: 'แบบคำขอรับรอง/ขึ้นทะเบียน (พ.พ. 1)'
        }
      ]
    })
    const res = await api('POST', '/applications', payload)
    assert.equal(res.status, 201)
    assert.equal(res.data.CurrentStatus, 'SUBMITTED')
    assert.ok(res.data.ApplicationNo)
    assert.ok(res.data.SubmittedAt)
    submittedId = res.data.Application_Id
  })

  // U5 (Abnormal Path): ตรวจสอบความถูกต้องของข้อมูลล้มเหลว (เลขบัตรไม่ครบ 13 หลัก)
  await t.test('TC-03_U5_ValidateApplicationData_InvalidInput', async () => {
    const res = await api('POST', '/applications', buildPayload({ submitNow: true, citizenId: '12345' }))
    assert.equal(res.status, 400)
    assert.ok(res.data?.message)
  })

  // U7 + U8 + U10: ดูรายละเอียด/ไทม์ไลน์ (U7, U10) และแก้ไขส่งคำขอเพิ่มเติม (U8)
  await t.test('TC-04_U7_U8_U10_TrackViewAndResubmit', async () => {
    assert.ok(draftId, 'draftId from TC-01 is required')
    const detail = await api('GET', `/applications/${draftId}`)
    assert.equal(detail.status, 200)
    assert.ok(Array.isArray(detail.data.StatusLogs))
    assert.ok(detail.data.PlantVarietyDetail)

    const updated = await api('PUT', `/applications/${draftId}`, buildPayload({ submitNow: true }))
    assert.equal(updated.status, 200)
    assert.equal(updated.data.CurrentStatus, 'SUBMITTED')
  })

  // U6: ยกเลิกคำขอที่อยู่ระหว่างรอการตรวจสอบ (Cancel Pending Application)
  await t.test('TC-05_U6_CancelPendingApplication', async () => {
    assert.ok(submittedId, 'submittedId from TC-02 is required')
    const res = await api('POST', `/applications/${submittedId}/cancel`, {
      reason: 'ต้องการแก้ไขรายละเอียดพันธุ์พืชใหม่'
    })
    assert.equal(res.status, 200)
    assert.equal(res.data.CurrentStatus, 'CANCELLED')
    assert.equal(res.data.CancelReason, 'ต้องการแก้ไขรายละเอียดพันธุ์พืชใหม่')
    assert.ok(res.data.StatusLogs.some(l => l.ToStatus === 'CANCELLED'))
  })
})
