<script setup>
import BaseButton from '@/shared/ui/BaseButton.vue'

defineProps({
  open: { type: Boolean, default: false },
  title: { type: String, default: 'ตัวอย่างรายงาน' },
  conditions: { type: String, default: '' },
  sections: { type: Array, default: () => [] } // ['summary','workload','sla','issues','search']
})
defineEmits(['close'])

const summary = { incoming: 248, pending: 42, rate: '89%' }
const weekly = [
  { w: 'สัปดาห์ 1', in: 54, done: 42 },
  { w: 'สัปดาห์ 2', in: 61, done: 48 },
  { w: 'สัปดาห์ 3', in: 68, done: 45 },
  { w: 'สัปดาห์ 4', in: 65, done: 49 }
]
const workload = [
  { name: 'สมหญิง ตรวจดี', pending: 18, done: 42, avg: 2.8 },
  { name: 'วิชัย พิจารณา', pending: 14, done: 38, avg: 3.1 },
  { name: 'กมลวรรณ รักพืช', pending: 10, done: 35, avg: 2.5 }
]
const sla = [
  { step: 'รับคำขอและตรวจเอกสารเบื้องต้น', target: 2, med: 1.5, over: '12%' },
  { step: 'ตรวจสอบข้อกำหนดตามพืชและพื้นที่', target: 5, med: 4.2, over: '24%' },
  { step: 'ตรวจประเมินภาคสนาม', target: 7, med: 8.1, over: '41%' },
  { step: 'พิจารณาอนุมัติและออกใบรับรอง', target: 3, med: 2, over: '8%' }
]
const issues = [
  { item: 'ไม่มีบันทึกการใช้สารเคมีและปุ๋ยย้อนหลัง 6 เดือน', crop: 'ข้าวหอมมะลิ 105', n: 64 },
  { item: 'แผนผังแปลงปลูกไม่ระบุพิกัด GPS ชัดเจน', crop: 'ลำไยอีดอ', n: 49 },
  { item: 'เอกสารรับรองแหล่งที่มาเมล็ดพันธุ์ไม่ครบถ้วน', crop: 'ข้าวโพดหวานลูกผสม', n: 31 }
]
const search = [
  { rank: 1, name: 'ข้าวหอมมะลิ 105', n: 412 },
  { rank: 2, name: 'ทุเรียนหมอนทอง', n: 328 },
  { rank: 3, name: 'ลำไยอีดอ', n: 245 }
]
const noResult = [
  { q: 'กัญชงอุตสาหกรรม GAP', n: 48 },
  { q: 'ต่ออายุ PVP ออนไลน์', n: 35 }
]
</script>

<template>
  <div v-if="open" class="rp-overlay" @click.self="$emit('close')">
    <div class="rp-paper">
      <div class="rp-bar">
        <strong>{{ title }} (ข้อมูลสาธิต)</strong>
        <BaseButton @click="$emit('close')">ปิด</BaseButton>
      </div>

      <div class="rp-head">
        <div class="rp-logo">LOGO</div>
        <div>
          <h2>กรมวิชาการเกษตร — ศูนย์สารสนเทศสิทธิพันธุ์พืช</h2>
          <div class="small muted">เงื่อนไข: {{ conditions }}</div>
        </div>
      </div>

      <section v-if="sections.includes('summary')">
        <h3>สรุปคำขอ</h3>
        <p class="small">คำขอเข้า {{ summary.incoming }} · ค้างตรวจ {{ summary.pending }} · อัตราอนุมัติ {{ summary.rate }}</p>
        <table class="rp-tbl">
          <thead><tr><th>สัปดาห์</th><th>คำขอเข้า</th><th>ตัดสินแล้ว</th></tr></thead>
          <tbody>
            <tr v-for="r in weekly" :key="r.w"><td>{{ r.w }}</td><td>{{ r.in }}</td><td>{{ r.done }}</td></tr>
          </tbody>
        </table>
      </section>

      <section v-if="sections.includes('workload')">
        <h3>ภาระงานเจ้าหน้าที่</h3>
        <table class="rp-tbl">
          <thead><tr><th>ชื่อ</th><th>ค้างตรวจ</th><th>ตรวจเสร็จ</th><th>เวลาเฉลี่ย (วัน)</th></tr></thead>
          <tbody>
            <tr v-for="r in workload" :key="r.name"><td>{{ r.name }}</td><td>{{ r.pending }}</td><td>{{ r.done }}</td><td>{{ r.avg }}</td></tr>
          </tbody>
        </table>
      </section>

      <section v-if="sections.includes('sla')">
        <h3>วิเคราะห์ SLA</h3>
        <table class="rp-tbl">
          <thead><tr><th>ขั้นตอน</th><th>เป้าหมาย (วัน)</th><th>มัธยฐาน (วัน)</th><th>เกินเป้า</th></tr></thead>
          <tbody>
            <tr v-for="r in sla" :key="r.step"><td>{{ r.step }}</td><td>{{ r.target }}</td><td>{{ r.med }}</td><td>{{ r.over }}</td></tr>
          </tbody>
        </table>
      </section>

      <section v-if="sections.includes('issues')">
        <h3>ปัญหาที่พบบ่อย</h3>
        <table class="rp-tbl">
          <thead><tr><th>รายการที่ตรวจไม่ผ่าน</th><th>พืช</th><th>จำนวนครั้ง</th></tr></thead>
          <tbody>
            <tr v-for="r in issues" :key="r.item"><td>{{ r.item }}</td><td>{{ r.crop }}</td><td>{{ r.n }}</td></tr>
          </tbody>
        </table>
      </section>

      <section v-if="sections.includes('search')">
        <h3>วิเคราะห์การค้นหา</h3>
        <table class="rp-tbl">
          <thead><tr><th>อันดับ</th><th>พืชที่ถูกค้นมากที่สุด</th><th>จำนวนครั้ง</th></tr></thead>
          <tbody>
            <tr v-for="r in search" :key="r.rank"><td>{{ r.rank }}</td><td>{{ r.name }}</td><td>{{ r.n }}</td></tr>
          </tbody>
        </table>
        <table class="rp-tbl">
          <thead><tr><th>คำค้นที่ไม่พบผลลัพธ์</th><th>จำนวนครั้ง</th></tr></thead>
          <tbody>
            <tr v-for="r in noResult" :key="r.q"><td>{{ r.q }}</td><td>{{ r.n }}</td></tr>
          </tbody>
        </table>
      </section>

      <div class="rp-foot small muted">
        เอกสารนี้สร้างโดยระบบสารสนเทศสิทธิพันธุ์พืช เพื่อใช้ในการอ้างอิงภายในหน่วยงานเท่านั้น
      </div>
    </div>
  </div>
</template>

<style scoped>
.rp-overlay { position: fixed; inset: 0; background: rgba(0,0,0,.45); display: flex;
  justify-content: center; align-items: flex-start; overflow: auto; padding: 24px; z-index: 50; }
.rp-paper { background: #fff; width: 794px; max-width: 100%; min-height: 600px;
  padding: 32px 40px; border-radius: 4px; box-shadow: 0 4px 24px rgba(0,0,0,.25); }
.rp-bar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.rp-head { display: flex; gap: 12px; align-items: center; border-bottom: 1px solid #d9dfd3; padding-bottom: 12px; }
.rp-logo { width: 48px; height: 48px; background: #0f2f3f; color: #fff; border-radius: 6px;
  display: flex; align-items: center; justify-content: center; font-size: 11px; font-weight: 700; }
.rp-paper section { margin-top: 20px; }
.rp-tbl { width: 100%; border-collapse: collapse; margin-top: 6px; }
.rp-tbl th, .rp-tbl td { border: 1px solid #d9dfd3; padding: 6px 10px; text-align: left; }
.rp-tbl th { background: #F7F8F3; }
.rp-foot { margin-top: 32px; border-top: 1px solid #d9dfd3; padding-top: 8px; }
</style>