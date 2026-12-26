import { defineConfig, devices } from '@playwright/test'
import stopBackend from './e2e/plant-law/server/stop-backend.ts'

/* รัน E2E ของทุกระบบย่อยในคำสั่งเดียว: npm run test:e2e:all
   mock = ระบบ 1-4, 7, 8 ใช้ข้อมูลสาธิตในเบราว์เซอร์ (ค่าเดียวกับ playwright.config.js)
   real = ระบบ 5, 6, 9, 10 ใช้หน้าเว็บ backend และฐานข้อมูลทดสอบ plant_rights_e2e จริง */
const MOCK = 4175
const WEB = 5174
const API = 8091
const REAL_FILES = ['**/plant-variety.spec.ts', '**/certificate.spec.ts', '**/plant-law/*.spec.ts']
const vite = port => `node ./node_modules/vite/bin/vite.js --port ${port} --strictPort`
const chrome = { ...devices['Desktop Chrome'], locale: 'th-TH', timezoneId: 'Asia/Bangkok', viewport: { width: 1440, height: 900 } }

process.env.BASE_URL = `http://localhost:${WEB}` // ไฟล์ของระบบ 5 และ 6 อ่านที่อยู่เว็บจากตัวแปรนี้
if (!process.env.TEST_WORKER_INDEX) stopBackend() // ค้างจากรอบก่อนที่ถูกปิดกลางคัน

export default defineConfig({
  testDir: './e2e',
  grepInvert: /RED /,
  globalTeardown: './e2e/plant-law/server/stop-backend.ts',
  workers: 2,
  reporter: [['html', { open: 'never' }], ['./e2e/reporters/all-systems.js']],
  use: {
    screenshot: 'on',
    video: { mode: 'on', size: { width: 1440, height: 900 } },
    trace: 'retain-on-failure',
    launchOptions: { slowMo: Number(process.env.SLOWMO || 0) }
  },
  projects: [
    { name: 'mock', testIgnore: REAL_FILES, fullyParallel: true, use: { ...devices['Desktop Chrome'], baseURL: `http://127.0.0.1:${MOCK}` } },
    { name: 'real', testMatch: REAL_FILES, timeout: 60_000, expect: { timeout: 10_000 }, use: { ...chrome, baseURL: `http://localhost:${WEB}` } }
  ],
  webServer: [
    {
      command: `${vite(MOCK)} --host 127.0.0.1`,
      url: `http://127.0.0.1:${MOCK}`,
      reuseExistingServer: false,
      env: { VITE_DEMO_LOGIN: 'true', VITE_USE_MOCK: 'true', VITE_USERS_USE_MOCK: 'true', VITE_API_BASE_URL: '/api' }
    },
    {
      command: `node e2e/plant-law/server/start-backend.mjs ${API} ${WEB}`,
      url: `http://localhost:${API}/api/plant-check/plants`, // ตอบ 401 เมื่อพร้อม
      timeout: 120_000,
      reuseExistingServer: false
    },
    {
      command: vite(WEB),
      url: `http://localhost:${WEB}`,
      timeout: 120_000,
      reuseExistingServer: false,
      env: {
        VITE_USE_MOCK: 'false', VITE_DEMO_LOGIN: 'false', VITE_PLANT_CHECK_USE_MOCK: 'false', VITE_LAW_USE_MOCK: 'false',
        VITE_PLANT_REGISTRY_USE_MOCK: 'false', VITE_USERS_USE_MOCK: 'false', VITE_API_BASE_URL: '/api',
        VITE_API_PROXY_TARGET: `http://localhost:${API}`
      }
    }
  ]
})
