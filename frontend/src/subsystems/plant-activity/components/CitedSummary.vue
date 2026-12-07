<script setup>
/* A text written by the administrator, paragraph by paragraph (or as a bullet list). Two kinds of words become buttons
   that open the law's own words right under that paragraph:
   - "มาตรา N" when one of the requirement's law references holds the stored wording of that section;
   - a word that a cited law defines in its definitions section (first use only), with that definition.
   Both come from ระบบคลังกฎหมายและมาตรฐาน; other text stays as written. */
import { computed, reactive } from 'vue'
import { markTerms, paragraphs, sectionIndex, termIndex } from '@/subsystems/plant-activity/lib/citations'

const props = defineProps({
  text: { type: String, default: '' },
  references: { type: Array, default: () => [] },
  terms: { type: Array, default: () => [] },
  idPrefix: { type: String, required: true },
  list: { type: Boolean, default: false } // one bullet per line
})
const index = computed(() => sectionIndex(props.references))
const tIndex = computed(() => termIndex(props.terms))
const paras = computed(() => markTerms(paragraphs(props.text, index.value), tIndex.value))
const open = reactive({}) // paragraph number → open key ("s:14" or "t:ส่วนขยายพันธุ์")
const keyOf = part => (part.key ? `s:${part.key}` : `t:${part.term}`)
const toggle = (p, key) => { open[p] = open[p] === key ? null : key }
const panelId = p => `${props.idPrefix}-p${p}`
const sectionsOf = key => index.value.get(key.slice(2)) || []
const termsOf = key => tIndex.value.get(key.slice(2)) || []
</script>

<template>
  <component :is="list ? 'ul' : 'div'" :class="list ? 'cited cited-list' : 'cited'">
    <component :is="list ? 'li' : 'div'" v-for="(parts, p) in paras" :key="p" class="cited-p">
      <p>
        <template v-for="(part, k) in parts" :key="k">
          <button v-if="part.key" type="button" class="cite-btn" :aria-expanded="open[p] === keyOf(part) ? 'true' : 'false'" :aria-controls="panelId(p)"
                  :title="`ดูถ้อยคำในกฎหมาย ${part.text}`" @click="toggle(p, keyOf(part))">{{ part.text }}</button>
          <button v-else-if="part.term" type="button" class="term-btn" :aria-expanded="open[p] === keyOf(part) ? 'true' : 'false'" :aria-controls="panelId(p)"
                  :title="`ความหมายของ “${part.text}” ตามกฎหมาย`" @click="toggle(p, keyOf(part))">{{ part.text }}</button>
          <template v-else>{{ part.text }}</template>
        </template>
      </p>
      <div v-if="open[p]" :id="panelId(p)" class="law-words">
        <template v-if="open[p].startsWith('s:')">
          <div v-for="s in sectionsOf(open[p])" :key="s.lawId + s.key" class="stack s8">
            <span class="cap strong">ถ้อยคำในกฎหมาย · {{ s.lawName }} {{ s.label }}</span>
            <blockquote>{{ s.text }}</blockquote>
          </div>
        </template>
        <template v-else>
          <div v-for="t in termsOf(open[p])" :key="t.lawId + t.term" class="stack s8">
            <span class="cap strong">ความหมายตามกฎหมาย · {{ t.lawName }}{{ t.section ? ` ${t.section}` : '' }}</span>
            <blockquote>“{{ t.term }}” หมายความว่า {{ t.meaning }}</blockquote>
          </div>
        </template>
      </div>
    </component>
  </component>
</template>
