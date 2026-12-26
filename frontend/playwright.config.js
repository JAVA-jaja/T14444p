import { defineConfig, devices } from '@playwright/test'

export default defineConfig({
  testDir: './e2e',
  testIgnore: '**/plant-law/**', // ระบบ 9 และ 10 ใช้ backend จริง รันด้วย npm run test:e2e:all
  grepInvert: /RED /,
  fullyParallel: true,
  forbidOnly: !!process.env.CI,
  reporter: [['list'], ['./e2e/reporters/summary.js']],
  use: {
    baseURL: 'http://127.0.0.1:4175',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure'
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'],
    ...(process.env.E2E_BROWSER_CHANNEL ? { channel: process.env.E2E_BROWSER_CHANNEL } : {}) } }],
  webServer: {
    command: 'node ./node_modules/vite/bin/vite.js --host 127.0.0.1 --port 4175 --strictPort',
    url: 'http://127.0.0.1:4175',
    reuseExistingServer: false,
    env: {
      VITE_DEMO_LOGIN: 'true',
      VITE_USE_MOCK: 'true',
      VITE_USERS_USE_MOCK: 'true',
      VITE_API_BASE_URL: '/api'
    }
  }
})
