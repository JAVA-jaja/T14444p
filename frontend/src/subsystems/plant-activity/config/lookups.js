/* Fixed values from the scope document of ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม. */

/** The 4 activities (FR2). Constant — administrators cannot add or remove activities. */
export const ACTIVITIES = [
  { value: 'keep_seed', label: 'เก็บเมล็ดไว้ใช้เอง', description: 'เก็บเมล็ดพันธุ์ไว้ปลูกในพื้นที่ของตนเอง', icon: 'home' },
  { value: 'exchange', label: 'แลกเปลี่ยน', description: 'แลกเปลี่ยนเมล็ดพันธุ์กับเกษตรกรรายอื่น', icon: 'refresh' },
  { value: 'sell', label: 'ขาย', description: 'จำหน่ายเมล็ดพันธุ์หรือส่วนขยายพันธุ์', icon: 'tag' },
  { value: 'export', label: 'ส่งออก', description: 'ส่งเมล็ดพันธุ์หรือผลผลิตไปต่างประเทศ', icon: 'external-link' }
]
export const activityLabel = v => ACTIVITIES.find(a => a.value === v)?.label || v

/** Permit outcome of one requirement, and of the overall result ("none" = no requirement found). */
export const PERMIT = {
  required: { label: 'ต้องขออนุญาต', icon: 'alert-circle', badge: 'b-warn' },
  conditional: { label: 'ขึ้นกับเงื่อนไข', icon: 'info', badge: 'b-olive' },
  not_required: { label: 'ไม่ต้องขออนุญาต', icon: 'check-circle', badge: 'b-ok' },
  none: { label: 'ไม่พบข้อกำหนดที่เกี่ยวข้อง', icon: 'minus-circle', badge: 'b-neu' }
}

/** Overall verdict texts. "none" must never read as "no permit needed". */
export const VERDICT = {
  required: { title: 'ต้องขออนุญาตก่อนดำเนินกิจกรรม', text: 'มีข้อกำหนดอย่างน้อย 1 รายการที่กำหนดให้ต้องขออนุญาต (ใช้ผลที่เข้มที่สุดของทุกข้อกำหนด)' },
  conditional: { title: 'ขึ้นกับเงื่อนไข', text: 'ไม่มีข้อกำหนดที่บังคับให้ขออนุญาต แต่ต้องปฏิบัติตามเงื่อนไขของข้อกำหนดด้านล่าง' },
  not_required: { title: 'ไม่ต้องขออนุญาต ตามข้อกำหนดที่พบ', text: 'ข้อกำหนดที่พบทั้งหมดไม่ได้กำหนดให้ขออนุญาต แต่ยังต้องปฏิบัติตามเงื่อนไข (ถ้ามี)' },
  none: { title: 'ไม่พบข้อกำหนดที่เกี่ยวข้อง', text: 'ระบบยังไม่มีข้อกำหนดสำหรับพืชและกิจกรรมนี้ ผลนี้ไม่ได้หมายความว่าไม่ต้องขออนุญาต ควรสอบถามหน่วยงานที่เกี่ยวข้องก่อนดำเนินกิจกรรม' }
}

export const JURISDICTION = { TH: 'กฎหมายไทย', DEST: 'ข้อกำหนดของประเทศปลายทาง' }

/** Shown on every result, screen and paper (scope: information only, not a permit or legal certification). */
export const DISCLAIMER = 'ระบบนี้รวบรวมและสรุปข้อมูลจากกฎหมายและประกาศของหน่วยงานราชการ เพื่อช่วยค้นหาข้อกำหนดเท่านั้น ไม่ใช่หน่วยงานผู้อนุญาต ผลนี้ไม่ใช่การยื่นคำขอ การอนุญาต หรือการรับรองว่ากิจกรรมถูกต้องตามกฎหมาย ข้อความสรุปอาจไม่ครบถ้วน ให้ยึดตัวบทกฎหมายและประกาศฉบับทางราชการ การพิจารณาขั้นสุดท้ายเป็นของหน่วยงานที่ออกใบอนุญาตตามกฎหมายที่อ้างอิง โปรดสอบถามหน่วยงานนั้นก่อนดำเนินการ'

/** Label on every requirement summary: it is written by the administrator, not official wording. */
export const SUMMARY_LABEL = 'สรุปโดยผู้ดูแลระบบจากตัวบท · ไม่ใช่ถ้อยคำทางราชการ'

/** The system keeps no record of a review by a legal expert, so the result says so (never claims one). */
export const EXPERT_REVIEW = 'ยังไม่มีบันทึกการตรวจทานโดยผู้เชี่ยวชาญด้านกฎหมาย'

/** Value used in the variety field when the farmer does not know the variety. */
export const VARIETY_UNKNOWN = 'unknown'

/** Version state (Admin pages). Only "in_use" versions are used for checking. */
export const VERSION_STATE = {
  draft: { label: 'ร่าง', badge: 'b-neu', help: 'แก้ไขได้ · ยังไม่ถูกใช้ตรวจสอบจนกว่าจะเผยแพร่' },
  reviewed: { label: 'ตรวจทานแล้ว · รอเผยแพร่', badge: 'b-sage', help: 'ตรวจทานแล้ว เผยแพร่ได้ · ถ้าแก้ไขอีกจะกลับเป็นร่าง' },
  scheduled: { label: 'เผยแพร่แล้ว · รอวันมีผล', badge: 'b-olive', help: 'จะถูกใช้ตรวจสอบเมื่อถึงวันที่มีผลบังคับใช้' },
  in_use: { label: 'ใช้ตรวจสอบอยู่', badge: 'b-ok', help: 'ฉบับที่ระบบใช้ตรวจสอบในวันนี้' },
  ended: { label: 'สิ้นสุดการใช้แล้ว', badge: 'b-err', help: 'พ้นวันสิ้นสุดแล้ว ไม่ใช้ตรวจสอบ · เก็บไว้ดูย้อนหลัง' },
  superseded: { label: 'ถูกแทนที่แล้ว', badge: 'b-neu', help: 'มีฉบับใหม่กว่าที่มีผลแล้ว · เก็บไว้ดูย้อนหลัง' }
}
/** Requirement state (Admin list and dashboard). */
export const REQUIREMENT_STATE = {
  active: { label: 'ใช้ตรวจสอบอยู่', badge: 'b-ok' },
  scheduled: { label: 'รอวันมีผล', badge: 'b-olive' },
  ended: { label: 'สิ้นสุดการใช้แล้ว', badge: 'b-err' },
  unpublished: { label: 'ยังไม่เคยเผยแพร่', badge: 'b-neu' }
}

/** Label on the plain-language summary: written by the administrator, reviewed before publishing, the law comes first. */
export const PLAIN_LABEL = 'เรียบเรียงโดยผู้ดูแลระบบ · ตรวจทานก่อนเผยแพร่ · ถ้าต่างจากตัวบท ให้ยึดตัวบท'

/** Heading of the "what to do" block when the requirement has no plain summary yet (from its permit outcome only). */
export const TODO_LEAD = {
  required: 'ต้องขออนุญาตก่อนทำกิจกรรมนี้ เงื่อนไขมีดังนี้',
  conditional: 'อาจต้องขออนุญาต ขึ้นกับกรณีของคุณ เงื่อนไขมีดังนี้',
  not_required: 'ไม่ต้องขออนุญาต แต่ต้องทำตามเงื่อนไขนี้'
}
