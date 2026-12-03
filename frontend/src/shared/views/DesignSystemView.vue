<script setup>
/* Shared design-system reference for all 10 subsystem teams: the classes in assets/styles/main.css
   and the Vue components in src/shared. Demo controls here only show the style.
   The .vs status chips below use the shared .vs classes (subsystems wrap them in their own components). */
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import PaginationBar from '@/shared/ui/PaginationBar.vue'
import { toast, confirmDialog } from '@/shared/composables/useFeedback'

/* Example option lists for the demo controls only. */
const LAW_TYPES = ['พระราชบัญญัติ', 'กฎกระทรวง', 'ประกาศ', 'มาตรฐาน GAP']
const LAW_STATUSES = ['ใช้บังคับ', 'ยังไม่มีผลใช้บังคับ', 'ยกเลิกแล้ว']

const swatches = [['White', '--bg', 'พื้นหลังหลัก การ์ด ตาราง'], ['Off-white', '--bg-2', 'พื้นหน้า หัวตาราง'], ['Cream', '--cream', 'แผงเน้นแบบอบอุ่น'], ['Olive', '--olive', 'ปุ่มหลัก เมนูที่เลือก'],
  ['Olive ink', '--olive-ink', 'ลิงก์ ข้อความเน้น'], ['Sage', '--sage', 'ปุ่มรอง สถานะเชิงบวก'], ['Text', '--text', 'ข้อความหลัก'], ['Text 2', '--text-2', 'ข้อความรอง'],
  ['Border', '--border', 'เส้นขอบ'], ['Success', '--ok', 'สำเร็จ ผ่าน'], ['Warning', '--warn', 'รอดำเนินการ'], ['Error', '--err', 'ผิดพลาด ลบ'],
  ['Sidebar', '--sb-bg', 'พื้น sidebar #0D3243'], ['Sidebar active', '--sb-active-bg', 'เมนูที่เลือก #FFF5D1'], ['Sidebar hover', '--sb-hover', 'hover #244B59']]
const demoToast = k => toast(k, k === 'ok' ? 'บันทึกข้อมูลเรียบร้อยแล้ว' : k === 'err' ? 'บันทึกไม่สำเร็จ' : 'แจ้งเพื่อทราบ', k === 'err' ? 'อธิบายสาเหตุและวิธีแก้ ข้อมูลที่กรอกยังอยู่ครบ' : 'ข้อความสั้น ระบุสิ่งที่เกิดขึ้น')
const demoConfirm = () => confirmDialog({ title: 'ยืนยันการบันทึก', icon: 'save', okLabel: 'ยืนยันและบันทึก', intro: 'สรุปสิ่งที่จะเกิดขึ้นก่อนให้ผู้ใช้ยืนยัน', rows: [['รายการ', 'ข้อมูลตัวอย่าง'], ['การเปลี่ยนแปลง', 'แก้ไขสถานะ']] }).then(ok => ok && toast('ok', 'บันทึกแล้ว', 'ตัวอย่าง Toast หลังยืนยัน'))
const demoDanger = () => confirmDialog({ title: 'ยืนยันการลบ', danger: true, okLabel: 'ลบ', intro: 'ใช้ปุ่มสีแดงเฉพาะการกระทำที่ย้อนกลับไม่ได้' }).then(ok => ok && toast('ok', 'ลบแล้ว', 'ตัวอย่าง'))
const onlyStyle = () => toast('info', 'ตัวอย่างคอมโพเนนต์', 'ปุ่มนี้แสดงรูปแบบและสถานะเท่านั้น')
</script>

<template>
  <PageHeader title="Design System ของแพลตฟอร์ม" sub="มาตรฐาน UI ร่วมของทั้ง 10 ระบบ ทีมของแต่ละระบบใช้ header, sidebar, สี, ตัวอักษร และคอมโพเนนต์ชุดนี้ แล้วพัฒนาหน้าของตนเองได้อิสระ"
              :crumbs="[{ label: 'หน้าหลัก', to: '/' }, { label: 'Design System ของแพลตฟอร์ม' }]" />

  <section class="card" aria-labelledby="ds-shell">
    <div class="stack s8"><h2 id="ds-shell">โครงหน้าร่วมของแพลตฟอร์ม</h2><p class="t2 cap">ทุกระบบใช้โครงเดียวกัน เปลี่ยนเฉพาะชื่อระบบปัจจุบันและเมนูภายในระบบ</p></div>
    <div class="tbl-wrap">
      <table class="tbl">
        <thead><tr><th>ส่วน</th><th>ขนาด / กติกา</th><th>คอมโพเนนต์ / สิ่งที่แต่ละระบบกำหนดเอง</th></tr></thead>
        <tbody>
          <tr><td class="name">Global header</td><td>สูง 64px พื้นขาว เส้นล่าง · ชื่อระบบปัจจุบัน · เมนูผู้ใช้</td><td><code class="cls">AppHeader.vue</code> · ชื่อระบบจาก <code class="cls">meta.subsystem</code> ของ route</td></tr>
          <tr><td class="name">Breadcrumb bar</td><td>ใต้ header · เริ่มจากไอคอนหน้าหลักของระบบ</td><td><code class="cls">BreadcrumbBar.vue</code> · ส่งผ่าน <code class="cls">PageHeader :crumbs</code></td></tr>
          <tr><td class="name">Global sidebar</td><td>กว้าง 296px (โหมดย่อ 76px) พื้น #0D3243 · 10 ระบบตามลำดับ · ขยายเฉพาะเมนูของระบบที่เลือก · เมนูที่เลือกพื้น #FFF5D1 · hover #244B59 · หัวกลุ่ม #B4BD62 · เส้นคั่น #365866 · โปรไฟล์ผู้ใช้ด้านล่าง · ต่ำกว่า 1024px เป็นเมนูเลื่อนออก</td><td><code class="cls">AppSidebar.vue</code> · เมนูใน <code class="cls">subsystems/*/navigation.js</code> กรองด้วย <code class="cls">shared/auth/permissions.js</code></td></tr>
          <tr><td class="name">พื้นที่ทำงาน</td><td>กว้างสูงสุด 1200px · ระยะขอบ 32px (มือถือ 16px) · ระยะระหว่างส่วน 24px</td><td>หน้าใน <code class="cls">src/views</code></td></tr>
          <tr><td class="name">หัวหน้า</td><td>H1 26px + คำอธิบาย 1 บรรทัด + ปุ่มหลักชิดขวา</td><td><code class="cls">PageHeader.vue</code></td></tr>
        </tbody>
      </table>
    </div>
    <InfoBanner title="ตัวตนและสิทธิ์ผู้ใช้" message="ทุกระบบรับข้อมูลผู้ใช้และบทบาทจากระบบจัดการผู้ใช้งานและสิทธิ์เข้าถึง ห้ามสร้างหน้า login หรือจัดการสิทธิ์ซ้ำในระบบย่อย" />
  </section>

  <section class="card" aria-labelledby="ds-color">
    <div class="stack s8"><h2 id="ds-color">สี</h2><p class="t2 cap">ใช้สีเขียวเฉพาะสถานะที่เลือกและการกระทำสำคัญ สีสถานะใช้เมื่อสื่อความหมายเท่านั้น</p></div>
    <div class="ds-sw">
      <div v-for="[n, v, use] in swatches" :key="v" class="sw"><i :style="{ background: `var(${v})` }" /><div><b>{{ n }}</b><br><code>{{ v }}</code><br><span class="muted">{{ use }}</span></div></div>
    </div>
  </section>

  <section class="card" aria-labelledby="ds-type">
    <div class="stack s8"><h2 id="ds-type">ตัวอักษร: Sarabun</h2><p class="t2 cap">ใช้ Sarabun ทั้งระบบ ฟอนต์สำรอง Leelawadee UI, Tahoma</p></div>
    <div class="stack s12">
      <h1 style="margin:0">หัวข้อหน้า H1 · 26px Bold</h1><h2>หัวข้อส่วน H2 · 19px SemiBold</h2><h3>หัวข้อย่อย H3 · 16px SemiBold</h3>
      <p class="big">เนื้อหายาว 16px · ระยะบรรทัด 1.6–1.8 สำหรับข้อความกฎหมายและสรุป</p><p>เนื้อหาทั่วไปและตาราง 15/14px</p>
      <p class="cap t2">คำอธิบายและป้าย 13px</p><p class="small muted">ข้อความช่วยเหลือ 12px</p>
    </div>
  </section>

  <section class="card" aria-labelledby="ds-btn">
    <div class="stack s8"><h2 id="ds-btn">ปุ่ม <code class="cls">BaseButton</code></h2><p class="t2 cap">1 พื้นที่ใช้ปุ่ม Primary ได้ 1 ปุ่ม · สูง 40px (มือถือ 44px) · Destructive ใช้เฉพาะการลบที่ย้อนไม่ได้</p></div>
    <div class="ds-demo">
      <BaseButton icon="check" @click="onlyStyle">Primary</BaseButton><BaseButton variant="secondary" @click="onlyStyle">Secondary</BaseButton>
      <BaseButton variant="outline" @click="onlyStyle">Outline</BaseButton><BaseButton variant="ghost" icon="chevron-right" @click="onlyStyle">Ghost</BaseButton>
      <BaseButton variant="danger" icon="trash" @click="onlyStyle">Destructive</BaseButton><BaseButton disabled>Disabled</BaseButton>
      <BaseButton size="lg" @click="onlyStyle">Large 48px</BaseButton><BaseButton variant="outline" size="sm" @click="onlyStyle">Small 32px</BaseButton>
    </div>
  </section>

  <section class="card" aria-labelledby="ds-form">
    <div class="stack s8"><h2 id="ds-form">ช่องกรอกข้อมูล <code class="cls">FormField</code></h2><p class="t2 cap">label อยู่เหนือช่องเสมอ · * = จำเป็น · error แสดงใต้ช่องพร้อมไอคอน</p></div>
    <div class="grid3">
      <FormField id="ds-in" label="ช่องข้อความ" required help="ข้อความช่วยเหลือ"><input id="ds-in" class="input" placeholder="ระบุข้อความ"></FormField>
      <FormField id="ds-err" label="ช่องที่มีข้อผิดพลาด" required error="กรุณากรอกข้อมูลในช่องนี้"><input id="ds-err" class="input"></FormField>
      <FormField id="ds-dis" label="ปิดการใช้งาน"><input id="ds-dis" class="input" value="อ่านอย่างเดียว" readonly></FormField>
    </div>
    <div class="grid3">
      <FormField id="ds-sel" label="Dropdown"><select id="ds-sel" class="select"><option value="">เลือกประเภท</option><option v-for="t in LAW_TYPES" :key="t">{{ t }}</option></select></FormField>
      <FormField id="ds-date" label="วันที่"><input id="ds-date" class="input" type="date" value="2026-11-10"></FormField>
      <FormField id="ds-search" label="ช่องค้นหา"><div class="inwrap"><AppIcon name="search" /><input id="ds-search" class="input" placeholder="ค้นหา"></div></FormField>
    </div>
    <FormField id="ds-ta" label="ข้อความยาว (textarea)"><textarea id="ds-ta" class="textarea" placeholder="รายละเอียด" /></FormField>
    <div class="row"><label class="check"><input type="checkbox" checked>Checkbox</label><label class="check"><input type="checkbox">ไม่เลือก</label></div>
    <div class="grid2">
      <label class="choice"><input type="radio" name="ds-r" checked><span class="stack" style="gap:2px"><b>ตัวเลือกแบบการ์ด</b><span class="cap t2">ใช้เมื่อแต่ละตัวเลือกต้องมีคำอธิบาย</span></span></label>
      <label class="choice"><input type="radio" name="ds-r"><span class="stack" style="gap:2px"><b>ตัวเลือกที่ 2</b><span class="cap t2">คำอธิบาย</span></span></label>
    </div>
    <InfoBanner tone="err" icon="alert-circle" title="กรุณาแก้ไขข้อมูล 2 ช่อง" message="สรุปข้อผิดพลาดที่ด้านบนฟอร์ม และโฟกัสไปที่ช่องแรกที่ผิด" />
  </section>

  <section class="card" aria-labelledby="ds-filter">
    <div class="stack s8"><h2 id="ds-filter">ตัวกรองและเงื่อนไขที่เลือก</h2><p class="t2 cap">แถบตัวกรองใช้ <code class="cls">.toolbar</code> · เงื่อนไขที่เลือกแสดงเป็นชิปที่ลบได้</p></div>
    <div class="toolbar">
      <FormField id="ds-f1" label="ประเภท" style="flex:1 1 200px"><select id="ds-f1" class="select"><option value="">ทุกประเภท</option><option v-for="t in LAW_TYPES" :key="t">{{ t }}</option></select></FormField>
      <FormField id="ds-f2" label="สถานะ" style="flex:1 1 200px"><select id="ds-f2" class="select"><option value="">ทุกสถานะ</option><option v-for="s in LAW_STATUSES" :key="s">{{ s }}</option></select></FormField>
      <BaseButton variant="ghost" icon="x" @click="onlyStyle">ล้างตัวกรอง</BaseButton>
    </div>
    <div class="tags">
      <span class="chip">ชื่อพืช: ข้าว<button type="button" aria-label="ลบเงื่อนไข" @click="onlyStyle"><AppIcon name="x" :size="14" /></button></span>
      <span class="chip">ประเภท: ประกาศ<button type="button" aria-label="ลบเงื่อนไข" @click="onlyStyle"><AppIcon name="x" :size="14" /></button></span>
    </div>
  </section>

  <section class="card" aria-labelledby="ds-status">
    <div class="stack s8"><h2 id="ds-status">ป้ายสถานะ</h2><p class="t2 cap">ทุกป้ายมีจุดหรือไอคอนคู่กับข้อความ ไม่สื่อด้วยสีอย่างเดียว</p></div>
    <div class="ds-demo"><span class="badge b-ok">สำเร็จ / ใช้บังคับ</span><span class="badge b-warn">รอดำเนินการ</span><span class="badge b-err">ผิดพลาด</span><span class="badge b-neu">กลาง / ยกเลิกแล้ว</span><span class="badge b-olive">หมวดหมู่</span><span class="badge b-sage">เชิงบวก</span></div>
    <div class="ds-demo">
      <span class="vs pass"><AppIcon name="check-circle" :size="16" />ตรวจสอบแล้ว</span><span class="vs pending"><AppIcon name="clock" :size="16" />รอตรวจสอบ</span>
      <span class="vs fail"><AppIcon name="x-circle" :size="16" />ไม่ผ่านการตรวจสอบ</span><span class="vs none"><AppIcon name="minus-circle" :size="16" />ยังไม่ได้ตรวจสอบ</span>
    </div>
    <div class="ds-demo">
      <span class="ver cur"><AppIcon name="check" :size="14" />ฉบับปัจจุบัน · ฉบับที่ 3</span><span class="ver old"><AppIcon name="history" :size="14" />ฉบับเก่า · ฉบับที่ 2</span>
      <span class="tag">แท็กหัวข้อ</span><span class="tag plant">แท็กอ้างอิง</span>
    </div>
  </section>

  <section class="card" aria-labelledby="ds-nav">
    <div class="stack s8"><h2 id="ds-nav">แท็บและ Segmented control</h2></div>
    <div class="tabs" role="tablist"><button type="button" class="tab" role="tab" aria-selected="true">แท็บที่เลือก</button><button type="button" class="tab" role="tab" aria-selected="false" @click="onlyStyle">แท็บอื่น</button><button type="button" class="tab" role="tab" aria-selected="false" @click="onlyStyle">แท็บอื่น</button></div>
    <div><div class="seg" role="group" aria-label="ตัวอย่าง"><button type="button" aria-pressed="true">ตัวเลือก A</button><button type="button" aria-pressed="false" @click="onlyStyle">ตัวเลือก B</button></div></div>
  </section>

  <section class="card" aria-labelledby="ds-table">
    <div class="stack s8"><h2 id="ds-table">ตารางข้อมูลและการแบ่งหน้า <code class="cls">PaginationBar</code></h2><p class="t2 cap">หัวตารางพื้น off-white · ชื่อรายการตัวหนาที่คอลัมน์แรก · บนมือถือใส่ <code class="cls">.cards</code> ให้แสดงเป็นการ์ด</p></div>
    <div class="tbl-wrap cards">
      <table class="tbl cards">
        <thead><tr><th>ชื่อรายการ</th><th>ประเภท</th><th>สถานะ</th><th>อัปเดตล่าสุด</th><th><span class="sr">การดำเนินการ</span></th></tr></thead>
        <tbody>
          <tr><td class="name" data-label="ชื่อรายการ">รายการตัวอย่าง A</td><td data-label="ประเภท">ประกาศ</td><td data-label="สถานะ"><span class="badge b-ok">ใช้บังคับ</span></td><td data-label="อัปเดตล่าสุด" class="num">10 พ.ย. 2569</td><td><BaseButton variant="ghost" icon="eye" @click="onlyStyle">ดู</BaseButton></td></tr>
          <tr><td class="name" data-label="ชื่อรายการ">รายการตัวอย่าง B</td><td data-label="ประเภท">มาตรฐาน GAP</td><td data-label="สถานะ"><span class="badge b-warn">รอดำเนินการ</span></td><td data-label="อัปเดตล่าสุด" class="num">2 พ.ย. 2569</td><td><BaseButton variant="ghost" icon="eye" @click="onlyStyle">ดู</BaseButton></td></tr>
        </tbody>
      </table>
    </div>
    <PaginationBar :total="24" :page="1" :per-page="10" @update:page="onlyStyle" />
  </section>

  <section class="card" aria-labelledby="ds-fb">
    <div class="stack s8"><h2 id="ds-fb">Dialog และ Toast</h2><p class="t2 cap">ยืนยันก่อนการกระทำสำคัญทุกครั้ง พร้อมสรุปสิ่งที่จะเกิดขึ้น · Toast แจ้งผลหลังทำรายการ</p></div>
    <div class="ds-demo">
      <BaseButton variant="outline" icon="check" @click="demoConfirm">เปิด Dialog ยืนยัน</BaseButton><BaseButton variant="outline" icon="trash" @click="demoDanger">เปิด Dialog ลบ</BaseButton>
      <BaseButton variant="outline" icon="check-circle" @click="demoToast('ok')">Toast สำเร็จ</BaseButton><BaseButton variant="outline" icon="alert-circle" @click="demoToast('err')">Toast ผิดพลาด</BaseButton>
      <BaseButton variant="outline" icon="info" @click="demoToast('info')">Toast แจ้งเพื่อทราบ</BaseButton>
    </div>
  </section>

  <section class="card" aria-labelledby="ds-states">
    <div class="stack s8"><h2 id="ds-states">สถานะ ว่าง / กำลังโหลด / ผิดพลาด <code class="cls">StateBlock</code></h2><p class="t2 cap">ทุกรายการข้อมูลต้องออกแบบครบ 3 สถานะ พร้อมทางไปต่อ</p></div>
    <div class="grid3">
      <StateBlock title="ไม่พบข้อมูล" message="อธิบายสาเหตุและบอกวิธีแก้"><BaseButton variant="outline" icon="x" @click="onlyStyle">ล้างตัวกรอง</BaseButton></StateBlock>
      <StateBlock kind="loading" title="กำลังโหลดข้อมูล…" message="กรุณารอสักครู่" />
      <StateBlock kind="error" title="โหลดข้อมูลไม่สำเร็จ" message="บอกว่าเกิดอะไรขึ้น และข้อมูลของผู้ใช้ไม่สูญหาย"><BaseButton icon="refresh" @click="onlyStyle">ลองใหม่</BaseButton></StateBlock>
    </div>
    <InfoBanner tone="ok" icon="check-circle" title="แถบแจ้งสำเร็จ" message="ใช้แสดงผลที่ต้องการให้ผู้ใช้เห็นในหน้า" />
    <InfoBanner tone="warn" icon="clock" title="แถบเตือน" message="ใช้เมื่อข้อมูลอาจไม่ใช่ล่าสุดหรือต้องระวัง" />
    <InfoBanner title="แถบแนะนำ" message="ใช้อธิบายขั้นตอนหรือกติกาของหน้า" />
  </section>
</template>
