<script setup lang="ts">
  import { computed, ref } from 'vue';
  import { careersBase } from '/@/api/application/portal-api';
  import PublicJob from './components/public-job.vue';
  import { categories, type Publication, type PublicationContent } from '/@/types/opening/publication-types';

  const params = new URLSearchParams(location.search);
  const id = params.get('id');
  const lang = ref(params.get('lang') === 'en' ? 1 : 0);
  const keyword = ref('');
  const category = ref('');
  const jobs = ref<(Publication & { job: PublicationContent })[]>([]);
  const loading = ref(false);
  const failed = ref(false);
  const visible = computed(() => jobs.value.filter(({ job }) =>
    (!category.value || job.category === category.value) &&
    [job.location, job.title, job.englishTitle].some(value => value.toLowerCase().includes(keyword.value.trim().toLowerCase()))));

  function link(publication?: number) {
    const query = new URLSearchParams({ lang: lang.value ? 'en' : 'zh' });
    if (publication) query.set('id', String(publication));
    return '?' + query;
  }
  async function load() {
    loading.value = true;
    failed.value = false;
    try {
      const response = await fetch(careersBase + '/careers/jobs' + (id ? '?id=' + encodeURIComponent(id) : ''),
        { credentials: 'omit', cache: 'no-store' });
      const result = await response.json();
      if (!response.ok || result.code !== 0) throw new Error();
      jobs.value = result.data.map((row: Publication) => ({ ...row, job: JSON.parse(row.content) }));
    } catch {
      failed.value = true;
    } finally {
      loading.value = false;
    }
  }
  load();
  window.addEventListener('pageshow', event => { if (event.persisted) load(); });
</script>

<template>
  <main :lang="lang ? 'en' : 'zh-CN'">
    <header>
      <a :href="link()">{{ jobs[0]?.companyName || 'OpenATS' }}</a>
      <a href="?portal">{{ lang ? 'Candidate access' : '候选人自助' }}</a>
      <button @click="lang = 1 - lang">{{ lang ? '中文' : 'English' }}</button>
    </header>
    <h1>{{ lang ? 'Open positions' : '招聘职位' }}</h1>
    <nav v-if="!id">
      <input v-model="keyword" type="search" :aria-label="lang ? 'Find jobs' : '搜索职位'" :placeholder="lang ? 'Job title or location' : '搜索职位或工作地'" />
      <select v-model="category" :aria-label="lang ? 'Category' : '招聘类型'">
        <option value="">{{ lang ? 'All categories' : '全部类型' }}</option>
        <option v-for="(label, key) in categories" :key="key" :value="key">{{ label[lang] }}</option>
      </select>
    </nav>
    <a v-else :href="link()">{{ lang ? '← All positions' : '← 全部职位' }}</a>
    <p v-if="loading" role="status">{{ lang ? 'Loading…' : '加载中…' }}</p>
    <button v-else-if="failed" @click="load">{{ lang ? 'Retry' : '加载失败，重试' }}</button>
    <p v-else-if="!visible.length" role="status">{{ lang ? 'No open positions found' : '暂无符合条件的在招职位' }}</p>
    <section v-for="row in visible" v-else :key="row.publicationId">
      <template v-if="id">
        <PublicJob :job="row.job" :lang="lang" />
        <a :href="'?draft=' + row.publicationId">{{ lang ? 'Apply' : '申请职位' }}</a>
      </template>
      <a v-else class="job" :href="link(row.publicationId)">
        <b>{{ lang ? row.job.englishTitle : row.job.title }}</b>
        <span>{{ categories[row.job.category][lang] }} · {{ row.job.location }} →</span>
      </a>
    </section>
  </main>
</template>

<style scoped>
  main { max-width: 880px; margin: auto; padding: 24px 4vw; color: #182944; font: 16px/1.6 system-ui, sans-serif; }
  header, nav, .job { display: flex; flex-wrap: wrap; gap: 12px; align-items: center; justify-content: space-between; }
  header { border-bottom: 1px solid #dae2ed; padding-bottom: 16px; font-weight: 650; }
  h1 { margin: 44px 0 24px; }
  input, select, button { font: inherit; padding: 9px 16px; border: 1px solid #bbc8d8; background: white; color: inherit; border-radius: 8px; }
  input { flex: 1; min-width: 0; }
  button { cursor: pointer; }
  section { margin-top: 20px; padding: 24px; border-radius: 12px; background: #f5f8fc; overflow-wrap: anywhere; }
  a { text-decoration: none; color: #154d98; }
  a:hover { text-decoration: underline; }
  b { font-size: 20px; }
  span { color: #465975; }
</style>
