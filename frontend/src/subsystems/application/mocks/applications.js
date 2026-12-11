/* In-browser mock dataset for ระบบยื่นคำขอรับรองและขึ้นทะเบียน (used when VITE_USE_MOCK !== 'false'). */

export const INITIAL_APPLICATIONS = [
  {
    Application_Id: 1001,
    ApplicationNo: 'PVP-2569-0001',
    Applicant_Id: 101,
    Applicant: {
      Applicant_Id: 101,
      FullName: 'สมชาย ใจดี',
      Citizen_Id: '1100500123451',
      Phone: '081-234-5678',
      Address: '99 หมู่ 4 ต.บางใหญ่ อ.บางใหญ่ จ.นนทบุรี 11140'
    },
    ApplicationType: 'ขึ้นทะเบียนพันธุ์พืชใหม่',
    CurrentStatus: 'SUBMITTED',
    CancelReason: '',
    CreatedAt: '2026-11-20T08:30:00.000Z',
    SubmittedAt: '2026-11-21T09:15:00.000Z',
    CancelledAt: null,
    ApprovedAt: null,
    UpdatedAt: '2026-11-21T09:15:00.000Z',
    PlantVarietyDetail: {
      Detail_Id: 2001,
      CropType: 'ข้าว',
      VarietyNameTH: 'ข้าวหอมปทุมทอง 69',
      VarietyNameEN: 'Hom Pathum Thong 69',
      OriginHistory: 'คัดเลือกสายพันธุ์บริสุทธิ์จากการผสมข้ามระหว่างพันธุ์ขาวดอกมะลิ 105 และปทุมธานี 1 ในปี 2565',
      MorphologyTrait: 'ลำต้นสูง 110 ซม. ทรงกอตั้งตรง เมล็ดเรียวยาว สีฟางข้าว มีกลิ่นหอมเฉพาะตัว อายุเก็บเกี่ยว 115 วัน',
      PlantingLocation: 'แปลงทดลอง ต.บางใหญ่ จ.นนทบุรี'
    },
    Documents: [
      {
        Document_Id: 3001,
        FileName: 'แบบคำขอ_พพ1_ข้าวหอมปทุมทอง69.pdf',
        FileUrl: '#mock-file-3001',
        FileType: 'แบบคำขอรับรอง/ขึ้นทะเบียน (พ.พ. 1)',
        VerifyStatus: 'PENDING',
        OfficerRemark: '',
        UploadedAt: '2026-11-21T09:10:00.000Z'
      },
      {
        Document_Id: 3002,
        FileName: 'สำเนาบัตรประชาชน_สมชาย.pdf',
        FileUrl: '#mock-file-3002',
        FileType: 'สำเนาบัตรประจำตัวประชาชนผู้ยื่นคำขอ',
        VerifyStatus: 'VERIFIED',
        OfficerRemark: 'เอกสารชัดเจน ครบถ้วน',
        UploadedAt: '2026-11-21T09:11:00.000Z'
      },
      {
        Document_Id: 3003,
        FileName: 'DUS_ข้าวหอมปทุมทอง69.pdf',
        FileUrl: '#mock-file-3003',
        FileType: 'เอกสารแสดงลักษณะประจำพันธุ์ (DUS / ภาพถ่ายพันธุ์พืช)',
        VerifyStatus: 'PENDING',
        OfficerRemark: '',
        UploadedAt: '2026-11-21T09:12:00.000Z'
      }
    ],
    StatusLogs: [
      {
        Log_Id: 4001,
        FromStatus: null,
        ToStatus: 'DRAFT',
        ChangedByUser_Id: 101,
        Remark: 'สร้างแบบร่างคำขอ',
        Timestamp: '2026-11-20T08:30:00.000Z'
      },
      {
        Log_Id: 4002,
        FromStatus: 'DRAFT',
        ToStatus: 'SUBMITTED',
        ChangedByUser_Id: 101,
        Remark: 'ผู้ยื่นคำขอส่งคำขอเข้าสู่ระบบ',
        Timestamp: '2026-11-21T09:15:00.000Z'
      }
    ]
  },
  {
    Application_Id: 1002,
    ApplicationNo: 'PVP-2569-0002',
    Applicant_Id: 101,
    Applicant: {
      Applicant_Id: 101,
      FullName: 'สมชาย ใจดี',
      Citizen_Id: '1100500123451',
      Phone: '081-234-5678',
      Address: '99 หมู่ 4 ต.บางใหญ่ อ.บางใหญ่ จ.นนทบุรี 11140'
    },
    ApplicationType: 'ขอรับรองพันธุ์พืชพื้นเมืองเฉพาะถิ่น',
    CurrentStatus: 'NEED_REVISION',
    CancelReason: '',
    CreatedAt: '2026-11-10T04:20:00.000Z',
    SubmittedAt: '2026-11-12T06:00:00.000Z',
    CancelledAt: null,
    ApprovedAt: null,
    UpdatedAt: '2026-11-18T10:45:00.000Z',
    PlantVarietyDetail: {
      Detail_Id: 2002,
      CropType: 'ไม้ผล / พืชสวน',
      VarietyNameTH: 'ทุเรียนนนท์ก้านยาวโบราณ',
      VarietyNameEN: 'Nonthaburi Kan Yao Boran',
      OriginHistory: 'พันธุ์พื้นเมืองที่ปลูกสืบทอดกันมาในสวนดั้งเดิมริมแม่น้ำเจ้าพระยา จ.นนทบุรี กว่า 80 ปี',
      MorphologyTrait: 'ก้านผลยาวกว่าพันธุ์ทั่วไป เนื้อสีเหลืองทองละเอียด รสชาติหวานมัน กลิ่นหอมอ่อน',
      PlantingLocation: 'สวนเกษตร ต.บางกร่าง อ.เมือง จ.นนทบุรี'
    },
    Documents: [
      {
        Document_Id: 3004,
        FileName: 'พพ1_ทุเรียนนนท์.pdf',
        FileUrl: '#mock-file-3004',
        FileType: 'แบบคำขอรับรอง/ขึ้นทะเบียน (พ.พ. 1)',
        VerifyStatus: 'VERIFIED',
        OfficerRemark: 'ผ่านการตรวจสอบเบื้องต้น',
        UploadedAt: '2026-11-12T05:55:00.000Z'
      },
      {
        Document_Id: 3005,
        FileName: 'ภาพถ่ายผลและใบ_ไม่ชัด.jpg',
        FileUrl: '#mock-file-3005',
        FileType: 'เอกสารแสดงลักษณะประจำพันธุ์ (DUS / ภาพถ่ายพันธุ์พืช)',
        VerifyStatus: 'REJECTED',
        OfficerRemark: 'ภาพถ่ายลักษณะใบและดอกไม่ชัดเจน กรุณาอัปโหลดภาพถ่ายความละเอียดสูงเพิ่มเติมพร้อมสเกลวัดขนาด',
        UploadedAt: '2026-11-12T05:56:00.000Z'
      }
    ],
    StatusLogs: [
      {
        Log_Id: 4003,
        FromStatus: null,
        ToStatus: 'DRAFT',
        ChangedByUser_Id: 101,
        Remark: 'สร้างแบบร่างคำขอ',
        Timestamp: '2026-11-10T04:20:00.000Z'
      },
      {
        Log_Id: 4004,
        FromStatus: 'DRAFT',
        ToStatus: 'SUBMITTED',
        ChangedByUser_Id: 101,
        Remark: 'ส่งคำขอรับรองพันธุ์พืชพื้นเมืองเฉพาะถิ่น',
        Timestamp: '2026-11-12T06:00:00.000Z'
      },
      {
        Log_Id: 4005,
        FromStatus: 'SUBMITTED',
        ToStatus: 'UNDER_REVIEW',
        ChangedByUser_Id: 2,
        Remark: 'เจ้าหน้าที่รับเรื่องเข้าตรวจสอบเอกสาร',
        Timestamp: '2026-11-15T03:30:00.000Z'
      },
      {
        Log_Id: 4006,
        FromStatus: 'UNDER_REVIEW',
        ToStatus: 'NEED_REVISION',
        ChangedByUser_Id: 2,
        Remark: 'ส่งกลับแก้ไข: ภาพถ่ายลักษณะประจำพันธุ์ไม่ชัดเจน กรุณาแนบไฟล์ใหม่',
        Timestamp: '2026-11-18T10:45:00.000Z'
      }
    ]
  },
  {
    Application_Id: 1003,
    ApplicationNo: 'PVP-2569-0003',
    Applicant_Id: 101,
    Applicant: {
      Applicant_Id: 101,
      FullName: 'สมชาย ใจดี',
      Citizen_Id: '1100500123451',
      Phone: '081-234-5678',
      Address: '99 หมู่ 4 ต.บางใหญ่ อ.บางใหญ่ จ.นนทบุรี 11140'
    },
    ApplicationType: 'ขึ้นทะเบียนพันธุ์พืชใหม่',
    CurrentStatus: 'DRAFT',
    CancelReason: '',
    CreatedAt: '2026-12-01T07:00:00.000Z',
    SubmittedAt: null,
    CancelledAt: null,
    ApprovedAt: null,
    UpdatedAt: '2026-12-01T07:00:00.000Z',
    PlantVarietyDetail: {
      Detail_Id: 2003,
      CropType: 'ข้าวโพด',
      VarietyNameTH: 'ข้าวโพดหวานสีม่วง 69',
      VarietyNameEN: 'Purple Sweet Corn 69',
      OriginHistory: 'พัฒนาพันธุ์จากสายพันธุ์ข้าวโพดหวานและข้าวโพดข้าวเหนียวสีม่วง',
      MorphologyTrait: 'ฝักขนาดกลาง เมล็ดสีม่วงเข้มมีสารแอนโทไซยานินสูง อายุเก็บเกี่ยว 70 วัน',
      PlantingLocation: 'แปลงเกษตร ต.ปากช่อง อ.ปากช่อง จ.นครราชสีมา'
    },
    Documents: [],
    StatusLogs: [
      {
        Log_Id: 4007,
        FromStatus: null,
        ToStatus: 'DRAFT',
        ChangedByUser_Id: 101,
        Remark: 'บันทึกแบบร่างคำขอ (รอแนบเอกสาร)',
        Timestamp: '2026-12-01T07:00:00.000Z'
      }
    ]
  },
  {
    Application_Id: 1004,
    ApplicationNo: 'PVP-2569-0004',
    Applicant_Id: 101,
    Applicant: {
      Applicant_Id: 101,
      FullName: 'สมชาย ใจดี',
      Citizen_Id: '1100500123451',
      Phone: '081-234-5678',
      Address: '99 หมู่ 4 ต.บางใหญ่ อ.บางใหญ่ จ.นนทบุรี 11140'
    },
    ApplicationType: 'ขอต่ออายุใบสำคัญการขึ้นทะเบียน',
    CurrentStatus: 'APPROVED',
    CancelReason: '',
    CreatedAt: '2026-10-01T02:00:00.000Z',
    SubmittedAt: '2026-10-02T03:00:00.000Z',
    CancelledAt: null,
    ApprovedAt: '2026-10-25T08:00:00.000Z',
    UpdatedAt: '2026-10-25T08:00:00.000Z',
    PlantVarietyDetail: {
      Detail_Id: 2004,
      CropType: 'มันสำปะหลัง',
      VarietyNameTH: 'มันสำปะหลังเกษตรศาสตร์ 80-พ',
      VarietyNameEN: 'Kasetsart 80-P',
      OriginHistory: 'พันธุ์ที่ขึ้นทะเบียนไว้เดิมเมื่อปี 2559 และยื่นขอต่ออายุตามกำหนด',
      MorphologyTrait: 'หัวดก เปอร์เซ็นต์แป้งสูง ทนทานต่อโรคใบด่างมันสำปะหลัง',
      PlantingLocation: 'แปลงสาธิต อ.ห้วยกระเจา จ.กาญจนบุรี'
    },
    Documents: [
      {
        Document_Id: 3006,
        FileName: 'คำขอต่ออายุ_มันสำปะหลัง.pdf',
        FileUrl: '#mock-file-3006',
        FileType: 'แบบคำขอรับรอง/ขึ้นทะเบียน (พ.พ. 1)',
        VerifyStatus: 'VERIFIED',
        OfficerRemark: 'เอกสารครบถ้วน อนุมัติต่ออายุ',
        UploadedAt: '2026-10-02T02:50:00.000Z'
      }
    ],
    StatusLogs: [
      {
        Log_Id: 4008,
        FromStatus: null,
        ToStatus: 'DRAFT',
        ChangedByUser_Id: 101,
        Remark: 'สร้างแบบร่าง',
        Timestamp: '2026-10-01T02:00:00.000Z'
      },
      {
        Log_Id: 4009,
        FromStatus: 'DRAFT',
        ToStatus: 'SUBMITTED',
        ChangedByUser_Id: 101,
        Remark: 'ยื่นคำขอต่ออายุ',
        Timestamp: '2026-10-02T03:00:00.000Z'
      },
      {
        Log_Id: 4010,
        FromStatus: 'PENDING_APPROVAL',
        ToStatus: 'APPROVED',
        ChangedByUser_Id: 1,
        Remark: 'อนุมัติต่ออายุใบสำคัญการขึ้นทะเบียนพันธุ์พืช',
        Timestamp: '2026-10-25T08:00:00.000Z'
      }
    ]
  }
]
