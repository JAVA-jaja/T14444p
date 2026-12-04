/* ข้อมูลสาธิตสำหรับระบบทะเบียนพันธุ์พืช (ใช้เมื่อ VITE_USE_MOCK=true) */

const svgThumb = (bg, accent, title, subtitle) => {
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="640" height="400" viewBox="0 0 640 400">
    <defs>
      <linearGradient id="g" x1="0" y1="0" x2="1" y2="1">
        <stop offset="0%" stop-color="${bg}"/>
        <stop offset="100%" stop-color="#FFF5D1"/>
      </linearGradient>
    </defs>
    <rect width="640" height="400" fill="url(#g)"/>
    <circle cx="540" cy="80" r="110" fill="${accent}" opacity="0.18"/>
    <circle cx="110" cy="340" r="90" fill="#8EBD9D" opacity="0.22"/>
    <g transform="translate(275,95)">
      <path d="M45 110C45 55 85 15 115 10C110 55 85 95 45 110Z" fill="${accent}"/>
      <path d="M45 110C15 80 5 45 10 20C35 30 50 65 45 110Z" fill="#0D3243" opacity="0.82"/>
      <path d="M45 110V140" stroke="#0D3243" stroke-width="6" stroke-linecap="round"/>
    </g>
    <text x="320" y="285" font-family="Sarabun, Tahoma, sans-serif" font-size="28" font-weight="700" fill="#0D3243" text-anchor="middle">${title}</text>
    <text x="320" y="320" font-family="Sarabun, Tahoma, sans-serif" font-size="18" fill="#545C57" text-anchor="middle">${subtitle}</text>
  </svg>`
  return `data:image/svg+xml;utf8,${encodeURIComponent(svg)}`
}

export const PLANT_STATUS_OPTIONS = [
  { value: 'NATIVE', label: 'พันธุ์พื้นเมือง', badgeClass: 'b-sage', icon: 'check-circle' },
  { value: 'NEW_REGISTERED', label: 'พันธุ์ใหม่ที่จดทะเบียน', badgeClass: 'b-olive', icon: 'award' },
  { value: 'CONTROLLED', label: 'พันธุ์ควบคุม', badgeClass: 'b-warn', icon: 'alert-circle' }
]

export const initialPlantVarieties = [
  {
    id: 'pv-001',
    code: 'PV-001',
    name: 'ข้าวหอมมะลิ 105',
    plantType: 'ข้าว',
    traits: 'เมล็ดเรียวยาว ใส ท้องไข่น้อย มีกลิ่นหอมคล้ายใบเตยตามธรรมชาติ เมื่อหุงสุกเมล็ดอ่อนนุ่มและเหนียวปานกลาง เหมาะสำหรับพื้นที่นาอาศัยน้ำฝนภาคตะวันออกเฉียงเหนือและภาคเหนือ',
    origin: 'อำเภอบางคล้า จังหวัดฉะเชิงเทรา',
    harvestPeriod: '120 วัน (นาปี)',
    diseaseResistance: 'ต้านทานโรคใบไหม้และโรคขอบใบแห้งระดับปานกลาง อ่อนแอต่อเพลี้ยกระโดดสีน้ำตาล',
    legalRestrictions: 'พันธุ์พื้นเมืองทั่วไป เกษตรกรสามารถเก็บเมล็ดพันธุ์ไว้ปลูกต่อได้ตามกฎหมายคุ้มครองพันธุ์พืช',
    status: 'NATIVE',
    plantId: 'PLT-000123',
    photoUrls: [
      svgThumb('#E8F2EB', '#8EBD9D', 'ข้าวหอมมะลิ 105', 'PV-001 · พันธุ์พื้นเมือง'),
      svgThumb('#F2F4E1', '#B4BD62', 'ลักษณะรวงข้าวหอมมะลิ 105', 'ภาพตัวอย่างรวงและเมล็ดพันธุ์')
    ],
    createdAt: '2026-10-10T09:00:00+07:00',
    updatedAt: '2026-11-01T10:30:00+07:00',
    version: 1
  },
  {
    id: 'pv-002',
    code: 'PV-002',
    name: 'ข้าวโพดหวานไฮบริกซ์ 3',
    plantType: 'ข้าวโพด',
    traits: 'ฝักขนาดใหญ่สม่ำเสมอ เมล็ดสีเหลืองสด เรียงแถวเต็มถึงปลายฝัก รสชาติหวานกรอบ เปลือกเมล็ดบาง เหมาะทั้งบริโภคสดและแปรรูปบรรจุกระป๋อง',
    origin: 'ศูนย์วิจัยพืชไร่นครสวรรค์',
    harvestPeriod: '70–75 วันหลังปลูก',
    diseaseResistance: 'ต้านทานโรคราน้ำค้างและโรคใบไหม้แผลใหญ่ได้ดี',
    legalRestrictions: 'พันธุ์พืชใหม่ที่ได้รับการจดทะเบียนคุ้มครองสิทธิ ห้ามผลิตหรือจำหน่ายเมล็ดพันธุ์เพื่อการค้าโดยไม่ได้รับอนุญาตจากผู้ทรงสิทธิ',
    status: 'NEW_REGISTERED',
    plantId: 'PLT-000311',
    photoUrls: [
      svgThumb('#F2F4E1', '#B4BD62', 'ข้าวโพดหวานไฮบริกซ์ 3', 'PV-002 · พันธุ์ใหม่ที่จดทะเบียน')
    ],
    createdAt: '2026-10-18T11:15:00+07:00',
    updatedAt: '2026-11-08T14:20:00+07:00',
    version: 1
  },
  {
    id: 'pv-003',
    code: 'PV-003',
    name: 'มันสำปะหลัง เกษตรศาสตร์ 50',
    plantType: 'มันสำปะหลัง',
    traits: 'ทรงต้นตั้งตรง แตกกิ่งน้อย สะดวกต่อการจัดการแปลง ให้ผลผลิตหัวสดสูง ปริมาณแป้งในหัวเฉลี่ย 25–28% ทนแล้งและปรับตัวเข้ากับดินร่วนปนทรายได้ดี',
    origin: 'มหาวิทยาลัยเกษตรศาสตร์ และกรมวิชาการเกษตร',
    harvestPeriod: '8–12 เดือน',
    diseaseResistance: 'ทนทานต่อโรคใบด่างมันสำปะหลังระดับเริ่มต้นและไรแดงหม่อนปานกลาง',
    legalRestrictions: 'พันธุ์พื้นเมืองและพันธุ์รับรองเพื่อการส่งเสริมการเกษตร สามารถขยายพันธุ์เพื่อใช้ในแปลงของตนได้',
    status: 'NATIVE',
    plantId: 'PLT-000450',
    photoUrls: [
      svgThumb('#E8F2EB', '#8EBD9D', 'มันสำปะหลัง เกษตรศาสตร์ 50', 'PV-003 · พันธุ์พื้นเมือง')
    ],
    createdAt: '2026-10-25T13:40:00+07:00',
    updatedAt: '2026-11-12T09:10:00+07:00',
    version: 1
  },
  {
    id: 'pv-004',
    code: 'PV-004',
    name: 'ทุเรียนหมอนทองคัดพิเศษ',
    plantType: 'ผลไม้',
    traits: 'ผลทรงยาว หนามแหลมถี่ เนื้อสีเหลืองอ่อน หนา แห้งละเอียด กลิ่นหอมละมุน รสหวานมัน กลมกล่อม เมล็ดลีบเป็นส่วนใหญ่ เหมาะสำหรับส่งออกผลสด',
    origin: 'จังหวัดนนทบุรี และจังหวัดจันทบุรี',
    harvestPeriod: '120–130 วันหลังดอกบาน',
    diseaseResistance: 'อ่อนแอต่อโรครากเน่าโคนเน่าจากเชื้อ Phytophthora ต้องควบคุมการระบายน้ำในสวนอย่างเคร่งครัด',
    legalRestrictions: 'พันธุ์ควบคุม: การส่งออกกิ่งพันธุ์และต้นพันธุ์ออกนอกราชอาณาจักรต้องได้รับหนังสืออนุญาตจากพนักงานเจ้าหน้าที่ตามพระราชบัญญัติพันธุ์พืช',
    status: 'CONTROLLED',
    plantId: 'PLT-000502',
    photoUrls: [
      svgThumb('#FFF3D6', '#D97706', 'ทุเรียนหมอนทองคัดพิเศษ', 'PV-004 · พันธุ์ควบคุม'),
      svgThumb('#FFF5D1', '#B4BD62', 'ลักษณะเนื้อทุเรียนหมอนทอง', 'ภาพประกอบข้อมูลพันธุ์พืช')
    ],
    createdAt: '2026-11-02T10:00:00+07:00',
    updatedAt: '2026-11-18T16:45:00+07:00',
    version: 2
  },
  {
    id: 'pv-005',
    code: 'PV-005',
    name: 'กัญชงพันธุ์อาร์พีเอฟ 3',
    plantType: 'พืชควบคุม',
    traits: 'ลำต้นสูงตรง แตกกิ่งต่ำน้อย ให้ผลผลิตเส้นใยยาวเหนียวคุณภาพสูง ปริมาณสารเตตราไฮโดรแคนนาบินอล (THC) ต่ำกว่า 1.0% ตามเกณฑ์มาตรฐานอุตสาหกรรมเส้นใย',
    origin: 'สถาบันวิจัยและพัฒนาพื้นที่สูง (องค์การมหาชน)',
    harvestPeriod: '90–110 วันหลังปลูก',
    diseaseResistance: 'ทนทานต่อสภาพอากาศเย็นและโรคใบจุดในพื้นที่สูงได้ดี',
    legalRestrictions: 'พันธุ์ควบคุมเฉพาะ: ผู้เพาะปลูก จำหน่าย หรือนำเข้าเมล็ดพันธุ์ต้องได้รับใบอนุญาตและปฏิบัติตามเงื่อนไขควบคุมแหล่งที่มาอย่างเคร่งครัด',
    status: 'CONTROLLED',
    plantId: '',
    photoUrls: [
      svgThumb('#FFF3D6', '#D97706', 'กัญชงพันธุ์อาร์พีเอฟ 3', 'PV-005 · พันธุ์ควบคุม')
    ],
    createdAt: '2026-11-05T15:00:00+07:00',
    updatedAt: '2026-11-20T11:20:00+07:00',
    version: 2
  }
]

export const initialPlantHistories = {
  'pv-004': [
    {
      id: 'hist-402',
      varietyId: 'pv-004',
      officerId: 'VERIFIER-001',
      officerName: 'วิภา ตรวจดี',
      action: 'STATUS_CHANGE',
      changedData: {
        status: { old: 'NATIVE', new: 'CONTROLLED' },
        legalRestrictions: {
          old: 'พันธุ์พืชอนุรักษ์เพื่อการขยายพันธุ์ในประเทศ',
          new: 'พันธุ์ควบคุม: การส่งออกกิ่งพันธุ์และต้นพันธุ์ออกนอกราชอาณาจักรต้องได้รับหนังสืออนุญาตจากพนักงานเจ้าหน้าที่ตามพระราชบัญญัติพันธุ์พืช'
        }
      },
      updatedAt: '2026-11-18T16:45:00+07:00'
    },
    {
      id: 'hist-401',
      varietyId: 'pv-004',
      officerId: 'VERIFIER-001',
      officerName: 'วิภา ตรวจดี',
      action: 'CREATE',
      changedData: {
        name: { old: null, new: 'ทุเรียนหมอนทองคัดพิเศษ' },
        status: { old: null, new: 'NATIVE' }
      },
      updatedAt: '2026-11-02T10:00:00+07:00'
    }
  ],
  'pv-005': [
    {
      id: 'hist-502',
      varietyId: 'pv-005',
      officerId: 'VERIFIER-001',
      officerName: 'วิภา ตรวจดี',
      action: 'UPDATE',
      changedData: {
        harvestPeriod: { old: '100 วัน', new: '90–110 วันหลังปลูก' },
        legalRestrictions: {
          old: 'ต้องแจ้งขึ้นทะเบียนแปลงเพาะปลูก',
          new: 'พันธุ์ควบคุมเฉพาะ: ผู้เพาะปลูก จำหน่าย หรือนำเข้าเมล็ดพันธุ์ต้องได้รับใบอนุญาตและปฏิบัติตามเงื่อนไขควบคุมแหล่งที่มาอย่างเคร่งครัด'
        }
      },
      updatedAt: '2026-11-20T11:20:00+07:00'
    }
  ]
}
