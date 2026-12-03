import { reactive } from 'vue'

/* App-wide toast messages and confirm dialog (rendered once in App.vue). */
const toasts = reactive([])
let tid = 0

export function toast (kind, title, message = '') {
  const id = ++tid
  toasts.push({ id, kind, title, message })
  setTimeout(() => dismissToast(id), kind === 'err' ? 8000 : 4500)
}
export function dismissToast (id) {
  const i = toasts.findIndex(t => t.id === id)
  if (i >= 0) toasts.splice(i, 1)
}

const dialog = reactive({ open: false, title: '', icon: 'info', danger: false, okLabel: 'ยืนยัน', intro: '', rows: [], resolve: null })

/** Opens the confirm dialog. Resolves true when the user confirms. */
export function confirmDialog ({ title, icon, danger = false, okLabel = 'ยืนยัน', intro = '', rows = [] }) {
  return new Promise(resolve => {
    Object.assign(dialog, { open: true, title, icon: icon || (danger ? 'alert-circle' : 'info'), danger, okLabel, intro, rows, resolve })
  })
}
export function closeDialog (ok) {
  const r = dialog.resolve
  Object.assign(dialog, { open: false, resolve: null })
  r?.(ok)
}

/** Shows the standard save-failed toast. Returns the error message. */
export function saveFailed (e) {
  toast('err', 'บันทึกไม่สำเร็จ', `${e?.message || 'ระบบไม่สามารถบันทึกข้อมูลได้ในขณะนี้'} ข้อมูลที่กรอกยังอยู่ครบ กรุณาลองอีกครั้ง`)
}

export const feedbackState = { toasts, dialog }
