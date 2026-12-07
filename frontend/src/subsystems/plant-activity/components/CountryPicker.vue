<script setup>
/* Searchable country picker (table Country: ISO 3166-1 without Thailand, about 250 countries).
   Type part of the Thai name, the English name or the 2-letter code, then pick from the list
   (mouse, or ↑ ↓ Enter, Esc closes). With nothing typed the whole list is shown in Thai alphabetical order (ก–ฮ),
   under a heading for each first letter; while typing, the matches are shown best first.
   multiple = false: v-model is one country code ('' = none), e.g. the destination country on the check page.
   multiple = true: v-model is an array of codes, shown as chips that can be removed, e.g. the rule's countries. */
import { computed, nextTick, ref, watch } from 'vue'
import AppIcon from '@/shared/ui/AppIcon.vue'

const model = defineModel({ type: [String, Array], default: '' })
const props = defineProps({
  id: { type: String, required: true },
  countries: { type: Array, default: () => [] }, // [{ code, name, nameEn? }]
  multiple: Boolean,
  placeholder: { type: String, default: 'พิมพ์ชื่อประเทศ (ไทยหรืออังกฤษ) หรือรหัส เช่น JP' },
  invalid: Boolean,
  disabled: Boolean
})

const query = ref('')
const open = ref(false)
const active = ref(0)
const input = ref(null)
const listId = computed(() => `${props.id}-list`)

const byCode = computed(() => new Map(props.countries.map(c => [c.code, c])))
const selected = computed(() => (props.multiple ? model.value || [] : (model.value ? [model.value] : [])))
const nameOf = code => byCode.value.get(code)?.name || code

/* Thai dictionary order (ก–ฮ, leading vowels skipped), whatever order the list arrives in. */
const TH = new Intl.Collator('th')
const sorted = computed(() => [...props.countries].sort((x, y) => TH.compare(x.name || '', y.name || '')))
const matches = computed(() => {
  const q = query.value.trim().toLowerCase()
  const all = sorted.value
  if (!q) return all
  const starts = []; const contains = []
  for (const c of all) {
    const code = c.code.toLowerCase(); const th = (c.name || '').toLowerCase(); const en = (c.nameEn || '').toLowerCase()
    if (code === q || th.startsWith(q) || en.startsWith(q)) starts.push(c)
    else if (th.includes(q) || en.includes(q)) contains.push(c)
  }
  return [...starts, ...contains]
})
const shown = matches
/* First letter for the ก–ฮ headings: leading vowels (เ แ โ ใ ไ) are skipped, as in a Thai dictionary. */
const letterOf = name => (name || '').replace(/^[เแโใไ]/, '').charAt(0)
/* Rows of the list: a heading before each new first letter (only when nothing is typed), then the options.
   i is the option's index in shown, used by the keyboard and aria-activedescendant. */
const rows = computed(() => {
  const grouped = !query.value.trim()
  const out = []; let last = null
  shown.value.forEach((c, i) => {
    const l = letterOf(c.name)
    if (grouped && l !== last) { out.push({ head: l, key: `h-${l}` }); last = l }
    out.push({ c, i, key: c.code })
  })
  return out
})
watch(query, () => { active.value = 0 })

function show () { if (!props.disabled) open.value = true }
function close () { open.value = false; query.value = '' }

function pick (c) {
  if (!c) return
  if (props.multiple) {
    const list = [...selected.value]
    const i = list.indexOf(c.code)
    if (i >= 0) list.splice(i, 1); else list.push(c.code)
    model.value = list
    query.value = ''
    nextTick(() => input.value?.focus())
  } else {
    model.value = c.code
    close()
  }
}
function remove (code) { if (props.multiple) model.value = selected.value.filter(x => x !== code); else model.value = '' }

function onKey (e) {
  if (e.key === 'ArrowDown') { e.preventDefault(); if (!open.value) show(); else active.value = Math.min(active.value + 1, shown.value.length - 1); scrollActive() }
  else if (e.key === 'ArrowUp') { e.preventDefault(); active.value = Math.max(active.value - 1, 0); scrollActive() }
  else if (e.key === 'Enter') { if (open.value) { e.preventDefault(); pick(shown.value[active.value]) } }
  else if (e.key === 'Escape') { if (open.value) { e.preventDefault(); close() } }
  else if (e.key === 'Backspace' && props.multiple && !query.value && selected.value.length) remove(selected.value[selected.value.length - 1])
}
function scrollActive () { nextTick(() => document.getElementById(`${props.id}-opt-${active.value}`)?.scrollIntoView({ block: 'nearest' })) }
function onBlur () { setTimeout(close, 150) } // lets a click on an option land first

/* Single mode: the box shows the chosen country while it is not being typed in. */
const display = computed(() => (!props.multiple && !open.value && model.value ? nameOf(model.value) : query.value))
function onInput (e) { query.value = e.target.value; show() }
</script>

<template>
  <div class="cpk" :class="{ open }">
    <ul v-if="multiple && selected.length" class="cpk-chips" aria-label="ประเทศที่เลือก">
      <li v-for="code in selected" :key="code" class="cpk-chip">
        <span>{{ nameOf(code) }}</span>
        <button type="button" class="cpk-x" :aria-label="`เอา ${nameOf(code)} ออก`" :disabled="disabled" @click="remove(code)"><AppIcon name="x" size="14" /></button>
      </li>
    </ul>
    <div class="inwrap">
      <AppIcon name="search" size="18" />
      <input :id="id" ref="input" class="input" type="text" autocomplete="off" role="combobox"
             :value="display" :placeholder="multiple && selected.length ? 'เพิ่มประเทศ…' : placeholder"
             :aria-expanded="open" :aria-controls="listId" aria-autocomplete="list"
             :aria-activedescendant="open && shown.length ? `${id}-opt-${active}` : undefined"
             :aria-invalid="invalid || undefined" :disabled="disabled"
             @focus="show" @click="show" @input="onInput" @keydown="onKey" @blur="onBlur">
      <button v-if="!multiple && model && !disabled" type="button" class="cpk-clear" aria-label="ล้างประเทศที่เลือก" @mousedown.prevent @click="remove(model)">
        <AppIcon name="x" size="16" />
      </button>
    </div>
    <ul v-if="open" :id="listId" class="cpk-list" role="listbox" :aria-multiselectable="multiple || undefined">
      <template v-for="r in rows" :key="r.key">
        <li v-if="r.head" class="cpk-head" role="presentation" @mousedown.prevent>{{ r.head }}</li>
        <li v-else :id="`${id}-opt-${r.i}`" role="option" class="cpk-opt"
            :class="{ act: r.i === active }" :aria-selected="selected.includes(r.c.code)"
            @mousedown.prevent @click="pick(r.c)" @mousemove="active = r.i">
          <span class="cpk-tick"><AppIcon v-if="selected.includes(r.c.code)" name="check" size="16" /></span>
          <span class="cpk-name">{{ r.c.name }}</span>
          <span class="cpk-en">{{ r.c.nameEn }} · {{ r.c.code }}</span>
        </li>
      </template>
      <li v-if="!shown.length" class="cpk-none" role="presentation">ไม่พบประเทศที่ตรงกับ “{{ query }}”</li>
      <li v-else-if="query.trim()" class="cpk-none" role="presentation">พบ {{ shown.length }} ประเทศ</li>
    </ul>
    <p v-if="multiple" class="help" style="margin-top:4px">เลือกแล้ว {{ selected.length }} ประเทศ · มีให้เลือก {{ countries.length }} ประเทศ</p>
  </div>
</template>

<style scoped>
.cpk{position:relative;max-width:520px}
.cpk-chips{list-style:none;margin:0 0 8px;padding:0;display:flex;flex-wrap:wrap;gap:6px}
.cpk-chip{display:inline-flex;align-items:center;gap:4px;background:var(--sage-bg);color:var(--text);border-radius:999px;padding:4px 4px 4px 12px;font-size:14px}
.cpk-x,.cpk-clear{border:0;background:transparent;color:var(--text-2);cursor:pointer;display:inline-flex;align-items:center;justify-content:center;border-radius:999px;width:28px;height:28px}
.cpk-x:hover,.cpk-clear:hover{background:var(--subtle);color:var(--text)}
.cpk-clear{position:absolute;right:8px;top:50%;transform:translateY(-50%)}
.cpk .inwrap .input{padding-right:40px}
.cpk-list{position:absolute;z-index:30;left:0;right:0;margin:4px 0 0;padding:0 4px 4px;list-style:none;max-height:340px;overflow:auto;background:var(--bg);border:1px solid var(--border);border-radius:var(--r-sm);box-shadow:var(--shadow-lg)}
.cpk-opt{display:flex;align-items:center;gap:8px;padding:8px;border-radius:6px;cursor:pointer;min-height:40px}
.cpk-opt.act{background:var(--bg-2)}
.cpk-tick{width:16px;display:inline-flex;color:var(--olive-ink)}
.cpk-name{flex:1}
.cpk-en{font-size:12px;color:var(--muted)}
.cpk-head{position:sticky;top:0;z-index:1;background:var(--bg-2);color:var(--olive-ink);font-weight:600;font-size:14px;padding:4px 12px;margin:0 -4px;border-bottom:1px solid var(--border)}
.cpk-none{padding:8px;font-size:13px;color:var(--muted)}
</style>
