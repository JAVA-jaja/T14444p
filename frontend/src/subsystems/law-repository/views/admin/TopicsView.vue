<script setup>
/* 3.8 Admin: topics (many-to-many with laws). */
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import PageHeader from '@/shared/ui/PageHeader.vue'
import FormField from '@/shared/ui/FormField.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import TopicTags from '@/subsystems/law-repository/components/TopicTags.vue'
import { toast, confirmDialog, saveFailed } from '@/shared/composables/useFeedback'
import { repo, actions } from '@/subsystems/law-repository/store/repository'

const route = useRoute()
const router = useRouter()
const topic = computed(() => repo.topics.find(t => t.id === route.query.topic) || repo.topics[0])
const linked = computed(() => repo.laws.filter(l => l.topicIds.includes(topic.value.id)))
const others = computed(() => repo.laws.filter(l => !l.topicIds.includes(topic.value.id)))
const countFor = id => repo.laws.filter(l => l.topicIds.includes(id)).length

const newName = ref(''), newErr = ref('')
const renaming = ref(false), renameValue = ref(''), renameErr = ref('')
const linkLawId = ref('')
watch(() => topic.value?.id, () => { renaming.value = false; renameErr.value = ''; newErr.value = ''; linkLawId.value = others.value[0]?.id || '' }, { immediate: true })
watch(others, o => { if (!o.some(l => l.id === linkLawId.value)) linkLawId.value = o[0]?.id || '' })

const select = id => router.replace({ query: { topic: id } })
const focusErr = async () => { await nextTick(); document.querySelector('.has-err input')?.focus() }

async function addTopic () {
  const n = newName.value.trim()
  newErr.value = !n ? 'กรุณากรอกชื่อหัวข้อ' : repo.topics.some(t => t.name === n) ? 'มีหัวข้อชื่อนี้แล้ว' : ''
  if (newErr.value) return focusErr()
  try { const r = await actions.createTopic(n); newName.value = ''; toast('ok', 'เพิ่มหัวข้อแล้ว', n); if (r?.id) select(r.id) } catch (e) { saveFailed(e) }
}
function startRename () { renaming.value = true; renameValue.value = topic.value.name; renameErr.value = ''; nextTick(() => document.getElementById('tp-rename')?.focus()) }
async function saveRename () {
  const n = renameValue.value.trim(), old = topic.value.name
  renameErr.value = !n ? 'กรุณากรอกชื่อหัวข้อ' : repo.topics.some(t => t.name === n && t.id !== topic.value.id) ? 'มีหัวข้อชื่อนี้แล้ว' : ''
  if (renameErr.value) return focusErr()
  try { await actions.renameTopic(topic.value.id, n); renaming.value = false; toast('ok', 'แก้ไขชื่อหัวข้อแล้ว', `${old} → ${n} · กฎหมายที่เชื่อมโยงทุกฉบับใช้ชื่อใหม่`) } catch (e) { saveFailed(e) }
}
async function link () {
  if (!linkLawId.value) return
  const l = repo.laws.find(x => x.id === linkLawId.value), t = topic.value
  try { await actions.linkTopic(l.id, t.id); toast('ok', 'เชื่อมโยงแล้ว', `${l.name} ↔ ${t.name}`) } catch (e) { saveFailed(e) }
}
async function unlink (l) {
  const t = topic.value
  const ok = await confirmDialog({ title: 'นำกฎหมายออกจากหัวข้อ', danger: true, okLabel: 'นำออก', intro: 'กฎหมายจะไม่แสดงในผลการค้นหาตามหัวข้อนี้อีก ข้อมูลกฎหมายไม่ถูกลบ', rows: [['หัวข้อ', t.name], ['กฎหมาย', l.name]] })
  if (!ok) return
  try { await actions.unlinkTopic(l.id, t.id); toast('ok', 'นำออกจากหัวข้อแล้ว', l.name) } catch (e) { saveFailed(e) }
}
</script>

<template>
  <PageHeader title="จัดการหัวข้อกฎหมาย" sub="กฎหมายหนึ่งฉบับมีได้หลายหัวข้อ และหัวข้อหนึ่งเชื่อมโยงกับกฎหมายได้หลายฉบับ"
              :crumbs="[{ label: 'หน้าหลัก', to: { name: 'home' } }, { label: 'จัดการหัวข้อกฎหมาย' }]" />

  <div class="split wide-side">
    <aside class="stack">
      <section class="card tight" aria-labelledby="h-tl">
        <h2 id="h-tl" style="font-size:18px">หัวข้อทั้งหมด ({{ repo.topics.length }})</h2>
        <div class="stack s8">
          <button v-for="x in repo.topics" :key="x.id" type="button" class="list-btn" :aria-pressed="x.id === topic.id" @click="select(x.id)">
            <AppIcon name="tag" :size="16" /><span>{{ x.name }}</span><span class="cnt">{{ countFor(x.id) }} กฎหมาย</span>
          </button>
        </div>
      </section>
      <form class="card tight" novalidate @submit.prevent="addTopic">
        <h3>เพิ่มหัวข้อใหม่</h3>
        <FormField id="tp-name" label="ชื่อหัวข้อ" required :error="newErr"><input id="tp-name" v-model="newName" class="input" placeholder="เช่น การรับรองเมล็ดพันธุ์"></FormField>
        <BaseButton type="submit" icon="plus">เพิ่มหัวข้อ</BaseButton>
      </form>
    </aside>

    <section class="card" aria-labelledby="h-tsel">
      <form v-if="renaming" class="row" novalidate style="align-items:flex-end" @submit.prevent="saveRename">
        <FormField id="tp-rename" label="แก้ไขชื่อหัวข้อ" required :error="renameErr" style="flex:1 1 280px"><input id="tp-rename" v-model="renameValue" class="input"></FormField>
        <div class="actions"><BaseButton variant="outline" @click="renaming = false">ยกเลิก</BaseButton><BaseButton type="submit" icon="save">บันทึกชื่อหัวข้อ</BaseButton></div>
      </form>
      <div v-else class="row">
        <div class="stack" style="gap:2px"><span class="cap muted">หัวข้อที่เลือก</span><h2 id="h-tsel">{{ topic.name }}</h2></div>
        <span class="spacer" />
        <span class="badge b-olive">{{ linked.length }} กฎหมายที่เชื่อมโยง</span>
        <BaseButton variant="ghost" icon="pencil" @click="startRename">แก้ไขชื่อหัวข้อ</BaseButton>
      </div>

      <form class="row" style="align-items:flex-end;background:var(--subtle);border-radius:10px;padding:16px" @submit.prevent="link">
        <FormField id="tp-law" label="เชื่อมโยงกฎหมายเพิ่ม" style="flex:1 1 280px">
          <select id="tp-law" v-model="linkLawId" class="select" :disabled="!others.length">
            <option v-if="!others.length" value="">กฎหมายทุกฉบับเชื่อมโยงกับหัวข้อนี้แล้ว</option>
            <option v-for="l in others" :key="l.id" :value="l.id">{{ l.name }}</option>
          </select>
        </FormField>
        <BaseButton type="submit" variant="secondary" icon="link" :disabled="!others.length">เชื่อมโยง</BaseButton>
      </form>

      <div v-if="linked.length" class="tbl-wrap cards">
        <table class="tbl cards">
          <thead><tr><th>ชื่อกฎหมาย</th><th>ประเภท</th><th>หัวข้ออื่นของกฎหมายนี้</th><th><span class="sr">การดำเนินการ</span></th></tr></thead>
          <tbody>
            <tr v-for="l in linked" :key="l.id">
              <td class="name" data-label="ชื่อกฎหมาย">{{ l.name }}</td>
              <td data-label="ประเภท"><span class="tag">{{ l.type }}</span></td>
              <td data-label="หัวข้ออื่นของกฎหมายนี้"><TopicTags :ids="l.topicIds.filter(x => x !== topic.id)" /></td>
              <td><BaseButton variant="ghost" icon="x" @click="unlink(l)">นำออก</BaseButton></td>
            </tr>
          </tbody>
        </table>
      </div>
      <StateBlock v-else title="ยังไม่มีกฎหมายในหัวข้อนี้" message="เลือกกฎหมายจากช่องด้านบนแล้วกด “เชื่อมโยง”" />
    </section>
  </div>
</template>
