<script setup lang="ts">
  import { categories, fields, periods, type PublicationContent } from '/@/types/opening/publication-types';
  import SafeMarkdown from '../../candidate/components/resume-markdown.vue';
  defineProps<{ job: PublicationContent; lang: number }>();
</script>

<template>
  <article>
    <small>{{ $ui(categories[job.category][lang]) }} · {{ job.location }}</small>
    <h2>{{ (lang && job.englishTitle) || job.title }}</h2>
    <strong v-if="job.disclosePay">{{ job.currency }} {{ job.minimum }} – {{ job.maximum }} / {{ $ui(periods[job.payPeriod][lang]) }}</strong>
    <SafeMarkdown :text="(lang && job.englishDescription) || job.description" />
    <h3>{{ lang ? 'Application requirements' : $ui('申请所需信息') }}</h3>
    <p>{{ lang ? 'Name, contact details' : $ui('姓名、联系方式') }}
      <span v-for="field in job.requiredFields" :key="field"> · {{ $ui(fields[field][lang]) }}</span>
      <span v-if="!job.resumeOptional"> · {{ lang ? 'Resume' : $ui('简历') }}</span>
    </p>
  </article>
</template>

<style scoped>
  article { overflow-wrap: anywhere; }
  small { color: #576680; }
  strong { display: block; color: #126155; margin-bottom: 16px; }
</style>
