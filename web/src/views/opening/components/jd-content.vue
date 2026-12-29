<script setup lang="ts">
  import SafeMarkdown from '/@/views/candidate/components/resume-markdown.vue';
  import type { JdBody } from '/@/types/opening/jd-types';
  defineProps<{ body: JdBody }>();
</script>

<template>
  <section class="content">
    <h4>{{ $ui('岗位职责') }}</h4>
    <SafeMarkdown v-if="body.bodyFormat === 'MARKDOWN'" :text="body.responsibilities" />
    <div v-else>{{ body.responsibilities }}</div>
    <h4>{{ $ui('任职要求') }}</h4>
    <SafeMarkdown v-if="body.bodyFormat === 'MARKDOWN'" :text="body.requirements" />
    <div v-else>{{ body.requirements }}</div>
  </section>
</template>

<style scoped>
  .content { overflow-wrap: anywhere; white-space: pre-wrap; }
  h4 { margin: 12px 0 6px; }
</style>
