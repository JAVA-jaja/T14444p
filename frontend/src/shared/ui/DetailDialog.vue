<script>
/* Dialogs that are open now, the last one on top: only the top one answers Escape and keeps the focus. */
const stack = []
</script>

<script setup>
/* Pop-up for reading details. Closes with the X, Escape or a click outside; the page behind keeps its place.
   Slots: tags (badges under the title), default (the content), actions (buttons at the bottom). */
import { onBeforeUnmount, onMounted, ref, useId } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'

defineProps({
  title: { type: String, required: true },
  sub: { type: String, default: '' },
  size: { type: String, default: 'lg' } // md | lg
})
const emit = defineEmits(['close'])
const me = {}
const titleId = useId()
const box = ref(null)
const isTop = () => stack[stack.length - 1] === me && !document.querySelector('.modal-root:not(.dlg-root)') // the confirm dialog opens above this one
const FOCUSABLE = 'a[href],button:not([disabled]),input:not([disabled]),select:not([disabled]),textarea:not([disabled]),summary,[tabindex="0"]'

function onKey (e) {
  if (!isTop()) return
  if (e.key === 'Escape') { e.stopPropagation(); emit('close') }
  if (e.key !== 'Tab') return
  const items = [...box.value.querySelectorAll(FOCUSABLE)].filter(x => x.offsetParent)
  const first = items[0], last = items[items.length - 1]
  const inside = box.value.contains(document.activeElement)
  if (e.shiftKey && (!inside || document.activeElement === first || document.activeElement === box.value)) { e.preventDefault(); last?.focus() }
  else if (!e.shiftKey && (!inside || document.activeElement === last)) { e.preventDefault(); first?.focus() }
}
let lastFocus = null
onMounted(() => {
  lastFocus = document.activeElement
  if (!stack.length) {
    const root = document.documentElement
    root.style.paddingRight = `${window.innerWidth - root.clientWidth}px`
    root.style.overflow = 'hidden'
  }
  stack.push(me)
  document.addEventListener('keydown', onKey)
  box.value.focus({ preventScroll: true })
})
onBeforeUnmount(() => {
  stack.splice(stack.indexOf(me), 1)
  document.removeEventListener('keydown', onKey)
  if (!stack.length) { document.documentElement.style.overflow = ''; document.documentElement.style.paddingRight = '' }
  if (lastFocus?.isConnected) lastFocus.focus({ preventScroll: true })
})
</script>

<template>
  <Teleport to="body">
    <div class="modal-root dlg-root" @mousedown.self="emit('close')">
      <div ref="box" :class="['dlg', `dlg-${size}`]" role="dialog" aria-modal="true" :aria-labelledby="titleId" tabindex="-1">
        <header class="dlg-head">
          <div class="dlg-title">
            <h2 :id="titleId">{{ title }}</h2>
            <p v-if="sub" class="dlg-sub">{{ sub }}</p>
            <div v-if="$slots.tags" class="dlg-tags"><slot name="tags" /></div>
          </div>
          <button type="button" class="icon-btn" aria-label="ปิดหน้าต่าง" @click="emit('close')"><AppIcon name="x" /></button>
        </header>
        <div class="content dlg-body"><slot /></div>
        <footer v-if="$slots.actions" class="content dlg-foot"><slot name="actions" /></footer>
      </div>
    </div>
  </Teleport>
</template>

<style scoped>
.dlg-root{z-index:90;padding:24px}
.dlg{width:min(1080px,100%);max-height:100%;background:var(--bg);border-radius:16px;box-shadow:var(--shadow-lg);display:flex;flex-direction:column;overflow:hidden;outline:0}
.dlg-md{width:min(760px,100%)}
.dlg-head{display:flex;align-items:flex-start;gap:16px;padding:20px 24px;border-bottom:1px solid var(--border)}
.dlg-title{flex:1;min-width:0;display:flex;flex-direction:column;gap:8px}
.dlg-title h2{font-size:22px;line-height:1.4;overflow-wrap:anywhere}
.dlg-sub{color:var(--text-2);font-size:15px}
.dlg-tags{display:flex;flex-wrap:wrap;align-items:center;gap:8px}
/* .content gives the pop-up the same reading sizes as the pages; only its page padding is replaced */
.dlg .dlg-body.dlg-body.dlg-body{flex:1;min-height:0;overflow-y:auto;padding:24px;gap:20px;max-width:none;margin:0;background:var(--bg-2);overscroll-behavior:contain}
.dlg-body :deep(> *){flex-shrink:0}
.dlg .dlg-foot.dlg-foot.dlg-foot{flex:none;flex-direction:row;flex-wrap:wrap;justify-content:flex-end;padding:14px 24px;gap:10px;max-width:none;margin:0;border-top:1px solid var(--border)}
@media (max-width:760px){
  .dlg-root{padding:0;place-items:stretch}
  .dlg{width:100%;height:100%;border-radius:0}
  .dlg-head{padding:16px}
  .dlg-title h2{font-size:19px}
  .dlg .dlg-body.dlg-body.dlg-body{padding:16px}
  .dlg .dlg-foot.dlg-foot.dlg-foot{padding:12px 16px}
}
</style>
