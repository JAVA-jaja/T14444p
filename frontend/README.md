# แพลตฟอร์มสารสนเทศสิทธิพันธุ์พืช — Frontend กลาง (Vue 3)

โครงหน้ากลางที่ **ทุกระบบย่อยใช้ร่วมกัน**: หน้าเข้าสู่ระบบ, Sidebar 10 ระบบ, Header, Breadcrumb,
ระบบสิทธิ์ตาม Role, หน้า 403, Component กลาง และ Design System (ฟอนต์ Sarabun)
แต่ละทีมเพิ่มระบบของตัวเองเป็นโฟลเดอร์ใน `src/subsystems/` โดยไม่ต้องแก้ส่วนกลาง

> อัปเดตจาก main เดิม: ดูหัวข้อ “สิ่งที่เปลี่ยนจาก main เดิม” ท้ายไฟล์

## เริ่มใช้งาน

```bash
cd frontend
npm install
npm run dev          # http://localhost:5173
npm run build        # ไฟล์สำหรับ deploy ใน dist/
```

ต้องใช้ Node.js 18 ขึ้นไป · Vue 3.5 · Vite 6 · vue-router 4 · lucide-vue-next (เวอร์ชันเดียวกับทั้งทีม)

**เข้าสู่ระบบ** (ค่าเริ่มต้น เหมือนหน้า login เดิมของทีม): เรียก `POST http://localhost:8080/api/auth/login` ของ backend
ต้องเปิด backend (Spring Boot) ก่อน · token เก็บที่ `sessionStorage 'plant-rights-token'` เหมือนเดิม

**เข้าสู่ระบบแบบสาธิต** (ไม่ต้องมี backend): ใส่ `VITE_DEMO_LOGIN=true` ใน `frontend/.env.local` แล้วรัน `npm run dev` ใหม่
ชื่อผู้ใช้ `admin`, `verifier`, `farmer` หรือ `public` รหัสผ่านอะไรก็ได้ · สลับ Role ได้จากกล่อง “เครื่องมือของต้นแบบ” ใน Sidebar

## โครงสร้าง

```
src/
  App.vue, main.js, router/       โครงหน้า + รวม route ของทุกระบบ + route guard   ← ส่วนกลาง
  assets/styles/main.css          สี ฟอนต์ class ของปุ่ม/ตาราง/การ์ด/ฟอร์ม          ← ส่วนกลาง
  assets/icons.js                 ชุดไอคอน (ใช้ผ่าน <AppIcon name="..." />)         ← ส่วนกลาง
  shared/                                                                      ← ส่วนกลาง
    auth/        session.js (ผู้ใช้ + can()), permissions.js (Role + สิทธิ์กลาง), guard.js
    layout/      AppSidebar, AppHeader, BreadcrumbBar, UserProfile, PrototypeTools, useShell
    ui/          BaseButton, AppIcon, FormField, PageHeader, InfoBanner, StateBlock, PaginationBar,
                 ConfirmDialog, ToastHost, StepIndicator, ChoiceCardGroup, DemoDataNotice, PrintLayout
    views/       LoginView, PlatformHomeView, ForbiddenView (403), DesignSystemView, SubsystemPlaceholderView
    services/    http.js (เรียก API + แนบ token), plantRegistryApi.js, countryApi.js
    mocks/       ทะเบียนพืชจำลอง, รายชื่อประเทศจำลอง
    composables/ useFeedback (toast / confirm dialog), useLayout
    config/      platform.js (ชื่อแพลตฟอร์ม + รายชื่อ 10 ระบบ)
    utils/       format.js (วันที่ภาษาไทย)
  subsystems/
    index.js     ทะเบียนระบบย่อย — ไฟล์เดียวของส่วนกลางที่แต่ละทีมเพิ่ม 1 รายการ
    <ระบบของทีม>/                                                              ← ของแต่ละทีม
```

## เพิ่มระบบย่อยของทีม (4 ขั้น)

ดูหมายเลขระบบของตัวเองใน `src/shared/config/platform.js` (`SUBSYSTEMS`, เริ่มที่ 0)

**1. สร้างโฟลเดอร์** `src/subsystems/<ชื่อระบบ>/` แล้วใส่ `views/` ของตัวเอง

**2. `permissions.js`** — สิทธิ์ของระบบ ขึ้นต้นด้วยชื่อระบบเสมอ (ห้ามสร้าง Role ใหม่)
```js
export const permissions = {
  'cert.view': 'ดูใบรับรอง',
  'cert.manage': 'จัดการใบรับรอง'
}
export const rolePermissions = {
  Admin: ['cert.view', 'cert.manage'],
  Farmer: ['cert.view']
}
```

**3. `routes.js`** — ทุก route อยู่ใต้ path ของระบบ และต้องมี `meta.subsystem` + `meta.permission`
```js
export const CERT_SUBSYSTEM = 8
const m = permission => ({ subsystem: CERT_SUBSYSTEM, permission })
export const routes = [
  { path: '/cert', name: 'cert.home', component: () => import('./views/HomeView.vue'), meta: m('cert.view') },
  { path: '/cert/manage', name: 'cert.manage', component: () => import('./views/ManageView.vue'), meta: m('cert.manage') }
]
```
ใช้ชื่อ route ขึ้นต้นด้วยชื่อระบบ (`cert.*`) และเขียน `import('./views/…')` เป็นข้อความตรง ๆ ทุก route
(Vite โหลดไฟล์ในโฟลเดอร์ย่อยจาก path ที่เป็นตัวแปรไม่ได้)

**4. `navigation.js`** — เมนูใน Sidebar แยกตาม Role (Sidebar ซ่อนเมนูที่ Role ไม่มีสิทธิ์ให้อัตโนมัติ)
```js
const item = (route, label, icon) => ({ route, label, icon })
export const NAV = {
  Admin: [{ label: 'เมนูทั่วไป', items: [item('cert.home', 'หน้าหลัก', 'home'), item('cert.manage', 'จัดการใบรับรอง', 'award')] }],
  Farmer: [{ label: 'เมนู', items: [item('cert.home', 'หน้าหลัก', 'home')] }]
}
export const PARENT_ROUTE = {} // หน้าที่ไม่อยู่ใน Sidebar → เมนูที่จะไฮไลต์
```

**แล้วลงทะเบียน** ใน `src/subsystems/index.js` (เพิ่ม 1 รายการใน `MODULES`):
```js
import * as certRoutes from './cert/routes'
import * as certNav from './cert/navigation'
import * as certPermissions from './cert/permissions'
// ...
{ index: certRoutes.CERT_SUBSYSTEM, home: 'cert.home', routes: certRoutes.routes,
  nav: certNav.NAV, parentRoute: certNav.PARENT_ROUTE, permissions: certPermissions }
```
เท่านี้ Sidebar, Header, Breadcrumb, การกันสิทธิ์ (รวมการพิมพ์ URL ตรง) และหน้า 403 จะทำงานกับระบบของทีมทันที

## ใช้ส่วนกลางในหน้าของทีม

```vue
<script setup>
import PageHeader from '@/shared/ui/PageHeader.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import { useSession } from '@/shared/auth/session'
import { toast, confirmDialog } from '@/shared/composables/useFeedback'
const { can, user } = useSession()
</script>

<template>
  <PageHeader title="จัดการใบรับรอง" sub="คำอธิบาย 1 บรรทัด"
              :crumbs="[{ label: 'หน้าหลัก', to: { name: 'cert.home' } }, { label: 'จัดการใบรับรอง' }]">
    <template #actions><BaseButton v-if="can('cert.manage')" icon="plus">เพิ่ม</BaseButton></template>
  </PageHeader>
</template>
```

- ตัวอย่างทุก component และ class ดูได้ที่หน้า **Design System** (`/design-system`)
- ปุ่ม/ข้อมูลที่ขึ้นกับสิทธิ์ ใช้ `can('<permission>')` — ห้ามเช็กชื่อ Role ตรง ๆ
- ข้อมูลจำลอง: แสดง `<DemoDataNotice />` ในทุกหน้าที่ใช้ mock
- เรียก API ผ่าน service ของระบบเองที่ใช้ `http` จาก `@/shared/services/http` (แนบ token ให้อัตโนมัติ)

## Role และการเข้าสู่ระบบ

| Role | ชื่อที่ใช้ในโค้ด |
|---|---|
| ผู้ดูแลระบบ | `Admin` |
| ผู้ตรวจสอบข้อมูล | `Verifier` |
| เกษตรกร | `Farmer` |
| บุคคลทั่วไป | `Public` |

- ทุกหน้า (ยกเว้น `/login`) ต้องเข้าสู่ระบบก่อน · ไม่มีสิทธิ์ → หน้า 403
- หน้าเข้าสู่ระบบมาจากหน้า Login เดิมของทีม เรียก `POST /api/auth/login`
- **Backend ต้องส่ง `role` (หนึ่งใน 4 ค่าด้านบน) และ `name` กลับมาใน login response**
  ระหว่างที่ยังไม่ส่ง ระบบตั้ง Role เป็น `Public` และให้สลับ Role ได้จาก “เครื่องมือของต้นแบบ”
- token ส่งไปกับทุก API เป็น `Authorization: Bearer …` · ได้ 401 → ออกจากระบบอัตโนมัติ
- Backend ต้องตรวจสิทธิ์เดียวกันทุก endpoint (การซ่อนเมนูหน้าเว็บไม่ใช่การป้องกัน)

## ตั้งค่า (`.env.local`, ดู `.env.example`)

| ตัวแปร | ค่าเริ่มต้น | ความหมาย |
|---|---|---|
| `VITE_DEMO_LOGIN` | `false` | `false` เข้าสู่ระบบผ่าน backend จริง (เหมือนเดิม) · `true` ผู้ใช้สาธิต ไม่ต้องมี backend |
| `VITE_USE_MOCK` | `true` | ข้อมูลของระบบย่อย: `true` ใช้ข้อมูลสาธิต · `false` เรียก API จริง |
| `VITE_API_URL` | `http://localhost:8080` | ที่อยู่ backend แบบเดิมของทีม (ระบบเติม `/api` ให้) |
| `VITE_API_BASE_URL` | – | ถ้าตั้ง ใช้แทนข้างบน เช่น `/api` เพื่อผ่าน proxy ของ Vite |
| `VITE_API_PROXY_TARGET` | `http://localhost:8080` | ที่อยู่ Spring Boot ตอนรัน `npm run dev` |

## Deploy

ใช้ history mode ของ vue-router: server ต้องส่ง `index.html` กลับสำหรับทุกเส้นทางที่ไม่ใช่ไฟล์

## สิ่งที่เปลี่ยนจาก main เดิม (2026-12-03)

ของเดิมยังทำงานเหมือนเดิมทั้งหมด — เพิ่มเฉพาะโครงกลางและดีไซน์กลางให้ทุกทีมใช้ร่วมกัน · ไม่ได้แก้ `backend/`

**หน้าเข้าสู่ระบบ (ทำงานเหมือนเดิม)**
- เรียก `POST (VITE_API_URL || http://localhost:8080)/api/auth/login` ด้วย body `{ username, password, remember }` เหมือนเดิม
- เก็บ token ที่ `sessionStorage 'plant-rights-token'` เหมือนเดิม
- ข้อความเดิมทั้งหมด: "กรุณากรอกชื่อผู้ใช้และรหัสผ่าน", "ไม่สามารถเชื่อมต่อระบบได้ กรุณาลองใหม่อีกครั้ง", ข้อความ error จาก backend และ "เข้าสู่ระบบสำเร็จ" (สีเขียว)
- หน้าตา สี ฟอนต์ ชื่อแท็บ "เข้าสู่ระบบ | แพลตฟอร์มสารสนเทศสิทธิพันธุ์พืช" เหมือนเดิม
- **ต่างจากเดิมข้อเดียว:** หลังขึ้น "เข้าสู่ระบบสำเร็จ" 1 วินาที จะเข้าหน้าแพลตฟอร์ม (เดิมค้างอยู่หน้า login) — ปรับเวลาได้ที่ `SUCCESS_DELAY_MS` ใน `src/shared/views/LoginView.vue`

**ไฟล์ที่ย้าย / เปลี่ยน**
| เดิม | ตอนนี้ |
|---|---|
| `src/App.vue` (หน้า login ทั้งหน้า) | `src/shared/views/LoginView.vue` ที่ `/login` · `App.vue` เป็นโครงหน้า (sidebar + header) |
| `src/style.css` | style ของหน้า login อยู่ใน `LoginView.vue` (scoped) · style กลางอยู่ที่ `src/assets/styles/main.css` |
| `package.json` | เพิ่ม `vue-router` → **ต้องรัน `npm install` ใหม่** |
| `index.html` | ฟอนต์ Sarabun โหลดที่นี่ครั้งเดียว |

**ที่เพิ่มใหม่ (`src/shared/`)**
- Sidebar, Header, Breadcrumb, หน้า 403, หน้าแรกแพลตฟอร์ม (การ์ด 10 ระบบ), หน้าดีไซน์ `/design-system`
- Route guard: ยังไม่ login → `/login` · ไม่มีสิทธิ์ → `/403`
- Role กลาง: Admin, Verifier, Farmer, Public · แต่ละระบบย่อยประกาศสิทธิ์ของตัวเอง (ดู "เพิ่มระบบย่อยของทีม")
- `http.js` ส่ง `Authorization: Bearer <token>` ให้ทุก API · ได้ 401 → ออกจากระบบ
- ผู้ใช้สาธิตเปิดได้ด้วย `VITE_DEMO_LOGIN=true` เท่านั้น (ค่าเริ่มต้นปิด)

**ดีไซน์กลาง** — ฟอนต์ **Sarabun** ทั้งระบบ (สำรอง: Leelawadee UI, Tahoma)

| สี | รหัส | ใช้กับ |
|---|---|---|
| Cream | `#FFF5D1` | หัวการ์ด, เมนูที่เลือกใน Sidebar |
| Olive | `#B4BD62` | ปุ่มหลัก, สีเน้น |
| Sage | `#8EBD9D` | สีรอง |
| Navy | `#0D3243` | พื้น Sidebar |
| พื้นหลัง | `#F7F8F3` / `#FFFFFF` | พื้นหน้า / การ์ด |
| ตัวอักษร | `#272C29` / `#545C57` / `#6B736E` | หลัก / รอง / จาง |
| สถานะ | `#2E6B45` / `#8A5A00` / `#B42318` | สำเร็จ / เตือน / ผิดพลาด |

ใช้ผ่านตัวแปร CSS เช่น `var(--olive)` (กำหนดใน `src/assets/styles/main.css`) — ดูตัวอย่างทั้งหมดที่หน้า `/design-system`

**สิ่งที่ backend ต้องเพิ่มภายหลัง** — ผล login ยังไม่มี `role` ทุกคนที่ login จริงจึงเป็น `Public`
ถ้าต้องการให้เข้าหน้าของ Admin / Verifier / Farmer ได้ ให้ส่ง `role` (และ `name` ถ้ามี) มาด้วย เช่น `{ token, tokenType, message, role: "Farmer", name: "…" }`

## ระบบย่อย

ยังไม่มีระบบย่อยลงทะเบียนใน branch นี้ (ส่วนกลางเท่านั้น) — หน้าแรกจึงเป็นหน้าแรกของแพลตฟอร์ม (`/platform`)
แต่ละทีมเพิ่มระบบของตัวเองตามหัวข้อ “เพิ่มระบบย่อยของทีม” ด้านบน
