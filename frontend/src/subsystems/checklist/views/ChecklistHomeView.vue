<script setup>
import { useSession } from '@/shared/auth/session'
import TemplateListView from './TemplateListView.vue'
import MyChecklistsView from './MyChecklistsView.vue'
const { can } = useSession()
</script>

<template>
  <TemplateListView v-if="can('checklist.manage')" />
  <MyChecklistsView v-else />
</template>
