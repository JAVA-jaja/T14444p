<script setup>
/* Compares a version with the version it continues from, section by section (มาตรา). */
import { computed } from 'vue'

const props = defineProps({
  law: { type: Object, required: true },
  version: { type: Object, required: true }
})

const paragraphs = t => t.split(/\n\n+/).map(s => s.trim()).filter(s => s && !/^\[ข้อความสาธิต/.test(s)).filter((s, i) => i > 0)
const keyOf = s => (s.match(/^มาตรา\s*\d+/) || [s])[0]

const diff = computed(() => {
  const old = props.law.versions.find(x => x.no === props.version.previousNo)
  if (!old) return null
  const A = paragraphs(old.content), B = paragraphs(props.version.content)
  const mA = new Map(A.map(s => [keyOf(s), s])), mB = new Map(B.map(s => [keyOf(s), s]))
  const rows = []
  let same = 0
  for (const s of B) {
    const k = keyOf(s)
    if (!mA.has(k)) rows.push(['add', 'เพิ่มใหม่', s])
    else if (mA.get(k) !== s) { rows.push(['del', 'ข้อความเดิม', mA.get(k)]); rows.push(['add', 'ข้อความใหม่', s]) } else same++
  }
  for (const s of A) if (!mB.has(keyOf(s))) rows.push(['del', 'ตัดออก', s])
  return {
    oldNo: old.no, rows, same,
    changed: B.filter(s => mA.has(keyOf(s)) && mA.get(keyOf(s)) !== s).length,
    added: B.filter(s => !mA.has(keyOf(s))).length,
    removed: A.filter(s => !mB.has(keyOf(s))).length
  }
})
</script>

<template>
  <div v-if="diff" class="cmp" role="region" :aria-label="`เปรียบเทียบฉบับที่ ${version.no} กับฉบับที่ ${diff.oldNo}`">
    <div class="row" style="gap:8px">
      <b>ฉบับที่ {{ version.no }} เทียบกับฉบับที่ {{ diff.oldNo }}</b>
      <span class="badge b-warn">แก้ไข {{ diff.changed }}</span><span class="badge b-ok">เพิ่ม {{ diff.added }}</span>
      <span class="badge b-err">ตัดออก {{ diff.removed }}</span><span class="badge b-neu">ไม่เปลี่ยน {{ diff.same }}</span>
    </div>
    <template v-if="diff.rows.length">
      <div v-for="(r, i) in diff.rows" :key="i" :class="['chg', r[0]]"><span class="k">{{ r[0] === 'add' ? '+ ' : '− ' }}{{ r[1] }}</span><span>{{ r[2] }}</span></div>
    </template>
    <p v-else class="cap t2">เนื้อหาเหมือนกันทุกมาตรา</p>
    <p class="small muted">เปรียบเทียบทีละมาตรา เพื่อช่วยอ่านความเปลี่ยนแปลงเท่านั้น โปรดยึดเนื้อหาฉบับเต็มเป็นหลัก</p>
  </div>
</template>
