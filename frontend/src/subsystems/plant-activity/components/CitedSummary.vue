<script setup>
/* A requirement summary written by the administrator, paragraph by paragraph. Each "มาตรา N" that one of the
   requirement's law references holds the stored wording for becomes a button: it opens the official wording
   (from ระบบคลังกฎหมายและมาตรฐาน) right under that paragraph. Other text stays as written. */
import { computed, reactive } from 'vue'
import { paragraphs, sectionIndex } from '@/subsystems/plant-activity/lib/citations'

const props = defineProps({
  text: { type: String, default: '' },
  references: { type: Array, default: () => [] },
  idPrefix: { type: String, required: true }
})
const index = computed(() => sectionIndex(props.references))
const paras = computed(() => paragraphs(props.text, index.value))
const open = reactive({}) // paragraph number → open section key
const toggle = (p, key) => { open[p] = open[p] === key ? null : key }
const panelId = p => `${props.idPrefix}-p${p}`
</script>

<template>
  <div class="cited">
    <div v-for="(parts, p) in paras" :key="p" class="cited-p">
      <p>
        <template v-for="(part, k) in parts" :key="k">
          <button v-if="part.key" type="button" class="cite-btn" :aria-expanded="open[p] === part.key ? 'true' : 'false'" :aria-controls="panelId(p)"
                  :title="`ดูถ้อยคำในกฎหมาย ${part.text}`" @click="toggle(p, part.key)">{{ part.text }}</button>
          <template v-else>{{ part.text }}</template>
        </template>
      </p>
      <div v-if="open[p]" :id="panelId(p)" class="law-words">
        <div v-for="s in index.get(open[p])" :key="s.lawId + s.key" class="stack s8">
          <span class="cap strong">ถ้อยคำในกฎหมาย · {{ s.lawName }} {{ s.label }}</span>
          <blockquote>{{ s.text }}</blockquote>
        </div>
      </div>
    </div>
  </div>
</template>
