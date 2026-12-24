import { test as base, expect } from '@playwright/test'

// Each browser context starts with its own demo data and API state.
export async function signIn(page, role = 'admin') {
  await page.goto('/login')
  await page.getByLabel('ชื่อผู้ใช้หรืออีเมล').fill(role)
  await page.getByLabel('รหัสผ่าน', { exact: true }).fill('demo')
  await page.getByRole('button', { name: 'เข้าสู่ระบบ', exact: true }).click()
  await expect(page).toHaveURL(/\/platform$/)
}

function template() {
  return {
    id: 'template-1', name: 'ชุดเอกสารตัวอย่าง', certificateType: 'ใบรับรองพืช',
    version: 1, active: true,
    items: [
      { id: 'item-1', name: 'เอกสารหลัก', description: 'แนบเอกสารหลัก', required: true,
        fileRequired: true, acceptedTypes: ['pdf'], maxFileSizeMb: 5, sampleFileName: 'sample.pdf' },
      { id: 'item-2', name: 'หมายเหตุเพิ่มเติม', description: '', required: false,
        fileRequired: false, acceptedTypes: [], maxFileSizeMb: 5 }
    ]
  }
}

export const test = base.extend({
  api: async ({ page }, use) => {
    const state = { templates: [template()], lists: [], support: [], calls: [], next: 1 }
    await page.route('**/api/**', async route => {
      const request = route.request()
      const path = new URL(request.url()).pathname.replace(/^\/api/, '')
      const method = request.method()
      state.calls.push({ method, path })
      const json = (body, status = 200) => route.fulfill({ status, json: body })
      const data = () => request.postDataJSON()
      if (path === '/support-requests') {
        if (method === 'GET') return json(state.support)
        if (method === 'POST') {
          const item = { ...data(), id: 'support-' + state.next++, status: 'pending', createdAt: '2026-01-01T10:00:00Z' }
          state.support.push(item)
          return json(item, 201)
        }
      }
      const support = path.match(/^\/support-requests\/([^/]+)$/)
      if (support && method === 'PATCH') {
        const item = state.support.find(x => x.id === support[1])
        if (!item) return json({ message: 'ไม่พบรายการ' }, 404)
        Object.assign(item, data())
        return json(item)
      }
      if (path === '/checklists/templates') {
        if (method === 'GET') return json(state.templates)
        if (method === 'POST') {
          const input = data()
          const source = state.templates.find(t => t.id === input.sourceId)
          const result = { ...input, id: 'template-' + (++state.next), version: source ? source.version + 1 : 1,
            active: true, items: input.items.map((i, n) => ({ ...i, id: i.id || 'new-item-' + n })) }
          if (source) source.active = false
          state.templates.unshift(result)
          return json(result, 201)
        }
      }
      const active = path.match(/^\/checklists\/templates\/([^/]+)\/active$/)
      if (active && method === 'PATCH') {
        const item = state.templates.find(t => t.id === active[1])
        if (!item) return json({ message: 'ไม่พบแม่แบบ' }, 404)
        item.active = data().active
        return json(item)
      }
      const sample = path.match(/^\/checklists\/templates\/([^/]+)\/items\/([^/]+)\/sample$/)
      if (sample) {
        const t = state.templates.find(x => x.id === sample[1])
        const item = t?.items.find(x => x.id === sample[2])
        if (!item) return json({ message: 'ไม่พบรายการ' }, 404)
        if (method === 'GET') return route.fulfill({ contentType: 'application/pdf', body: '%PDF-1.4 sample' })
        if (method === 'POST') { item.sampleFileName = 'sample-upload.pdf'; return json(t) }
      }
      if (path === '/checklists') {
        if (method === 'GET') return json(state.lists)
        if (method === 'POST') {
          const input = data()
          const t = state.templates.find(x => x.id === input.templateId && x.active)
          if (!t) return json({ message: 'แม่แบบนี้ไม่ได้เปิดใช้งาน' }, 400)
          const list = { id: 'list-' + state.next++, templateId: t.id, templateName: t.name,
            templateVersion: t.version, certificateType: t.certificateType, applicationId: input.applicationId,
            certificateId: input.certificateId, status: 'in-progress', progressPercent: 0,
            items: t.items.map(i => ({ ...i, checked: false })) }
          state.lists.unshift(list)
          return json(list, 201)
        }
      }
      const listPath = path.match(/^\/checklists\/([^/]+)(?:\/items\/([^/]+)(?:\/(file|sample))?)?$/)
      if (listPath) {
        const list = state.lists.find(x => x.id === listPath[1])
        if (!list) return json({ message: 'ไม่พบเช็กลิสต์' }, 404)
        if (!listPath[2]) return json(list)
        const item = list.items.find(x => x.id === listPath[2])
        if (!item) return json({ message: 'ไม่พบรายการ' }, 404)
        if (method === 'GET') return route.fulfill({ contentType: 'application/pdf', body: '%PDF-1.4 document' })
        if (method === 'PATCH') {
          const checked = data().checked
          if (checked && item.fileRequired && !item.fileId) return json({ message: 'กรุณาแนบไฟล์ก่อนติ๊กรายการนี้' }, 400)
          item.checked = checked
        } else if (method === 'POST' && listPath[3] === 'file') {
          item.fileId = 'file-1'; item.originalFileName = 'document.pdf'; item.checked = true
        } else if (method === 'DELETE' && listPath[3] === 'file') {
          item.fileId = null; item.originalFileName = null
          if (item.fileRequired) item.checked = false
        } else return json({ message: 'ไม่รองรับรายการ' }, 400)
        list.progressPercent = Math.round(100 * list.items.filter(x => x.checked).length / list.items.length)
        list.status = list.items.filter(x => x.required).every(x => x.checked) ? 'ready' : 'in-progress'
        return json(list)
      }
      return json({ message: 'ไม่พบรายการจำลอง' }, 404)
    })
    await use(state)
  }
})

export { expect }
