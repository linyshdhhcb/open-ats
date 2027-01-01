<script setup lang="ts">
  import LanguageSelect from '/@/i18n/language-select.vue';
  import { useI18n } from 'vue-i18n';
  import { messages } from '/@/i18n';
  import { ui } from '/@/i18n/ui';
  import { computed, ref, nextTick, onUnmounted, watchEffect } from 'vue';
  import { EnvironmentOutlined, ArrowRightOutlined, CloseOutlined } from '@ant-design/icons-vue';
  import { careersBase, post } from '/@/api/application/portal-api';
  import CareerAction from '/@/components/opening/career-action.vue';
  import { ConfigProvider, Select as LocationSelect } from 'ant-design-vue';
  import CareerSearch from './components/career-search.vue';
  import PublicJob from './components/public-job.vue';
  import CandidateAccount from './components/candidate-account.vue';
  import GuestApplication from '../application/guest-application.vue';
  import CandidatePortal from '../application/candidate-portal.vue';
  import { categories, type Publication, type PublicationContent } from '/@/types/opening/publication-types';
  import { publicUrl, brandColor, displayText, type DisplayField, type Site } from './site-brand';
  import './careers.css';

  const query = () => new URLSearchParams(location.search);
  const { locale } = useI18n();
  const componentLocale = computed(() => messages[locale.value as keyof typeof messages].antdLocale);
  const lang = computed(() => locale.value === 'en_US' ? 1 : 0);
  const en = computed(() => !!lang.value);
  const id = ref(query().get('id'));
  const mode = ref(query().has('guest') ? 'guest' : query().has('portal') || query().has('draft') ? 'application' : query().has('login') ? 'account' : 'jobs');
  const token = ref('');
  const keyword = ref('');
  const category = ref('');
  const city = ref('');
  const site = ref<Site & { testCandidateEmail?: string; portalDisabled?: string; mailDisabled?: string; manualReview?: string }>({});
  const defaultLogo = '/brand/openats.svg';
  const failedLogo = ref('');
  const logo = computed(() => {
    const configured = publicUrl(site.value.logo?.trim());
    return configured && configured !== failedLogo.value ? configured : defaultLogo;
  });
  const text = (field: DisplayField) => displayText(site.value, field, locale.value);
  const name = computed(() => text('name') || 'OpenATS');
  const heroFailed = ref(false);
  const jobs = ref<(Publication & { job: PublicationContent })[]>([]);
  const current = computed(() => jobs.value.find((row) => String(row.publicationId) === id.value));
  const tabs = { home: ['首页', 'Home'], jobs: ['全部职位', 'All jobs'], campus: ['校园招聘', 'Graduates'], about: ['关于我们', 'About us'] };
  type Page = keyof typeof tabs;
  const page = ref<Page>('home');
  const campus = computed(() => page.value === 'campus');
  const scopedJobs = computed(() => (campus.value ? jobs.value.filter(({ job }) => job.category === 'CAMPUS') : jobs.value));
  const cities = computed(() => Array.from(new Set(scopedJobs.value.map(({ job }) => job.location))));
  const loading = ref(true);
  const failed = ref(false);
  const visible = computed(() =>
    scopedJobs.value.filter(
      ({ job }) =>
        (!category.value || job.category === category.value) &&
        (!city.value || job.location === city.value) &&
        [job.location, job.title, job.englishTitle].some((value) => value.toLowerCase().includes(keyword.value.trim().toLowerCase()))
    )
  );

  function path(target: Page, publication?: number, login = false, term = '') {
    const params = new URLSearchParams();
    if (target !== 'home') params.set('page', target);
    params.set('lang', locale.value === 'en_US' ? 'en' : locale.value === 'zh_TW' ? 'zh-TW' : 'zh-CN');
    if (term) params.set('q', term);
    if (target === 'jobs' || target === 'campus') {
      if (city.value) params.set('city', city.value);
      if (category.value && target === 'jobs') params.set('category', category.value);
    }
    if (publication) params.set('id', String(publication));
    if (login) params.set('login', '1');
    return location.pathname + (params.size ? '?' + params : '');
  }
  const guestView = ref<InstanceType<typeof GuestApplication>>();
  let previousUrl = location.href;
  function back() {
    if (guestView.value && !guestView.value.canLeave()) {
      history.pushState(null, '', previousUrl);
      return;
    }
    restore();
  }
  function visit(href: string) {
    if (guestView.value && !guestView.value.canLeave()) return;
    if (location.pathname + location.search !== href) history.pushState(null, '', href);
    restore();
  }
  function follow(event: MouseEvent, href: string) {
    if (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey || event.button !== 0) return;
    event.preventDefault();
    visit(href);
  }
  function navigate(publication?: number, login = false) {
    const list = campus.value ? 'campus' : 'jobs';
    if (publication && !id.value) history.replaceState(null, '', path(list, undefined, false, keyword.value.trim()));
    visit(path(list, publication, login, keyword.value.trim()));
  }
  function guest(publication?: number) {
    visit(path(campus.value ? 'campus' : 'jobs', publication, false, keyword.value.trim()) + '&guest=1');
  }
  function restore() {
    previousUrl = location.href;
    const previous = id.value;
    const fromList = mode.value === 'jobs' && !previous;
    const params = query();
    const target = params.get('page');
    id.value = params.get('id');
    mode.value = params.has('guest') ? 'guest' : params.has('login') ? 'account' : params.has('portal') || params.has('draft') ? 'application' : 'jobs';
    page.value = target === 'campus' ? 'campus' : id.value || target === 'jobs' ? 'jobs' : target === 'about' ? 'about' : 'home';
    const requested = params.get('lang');
    if (requested === 'en' || requested === 'zh-TW' || requested === 'zh-CN') {
      locale.value = requested === 'en' ? 'en_US' : requested === 'zh-TW' ? 'zh_TW' : 'zh_CN';
    }
    keyword.value = params.get('q') || '';
    category.value = Object.hasOwn(categories, params.get('category') || '') ? params.get('category')! : '';
    city.value = params.get('city') || '';
    window.scrollTo(0, 0);
    void nextTick(() => {
      if (mode.value !== 'jobs') return;
      if (previous && !id.value && /^\d+$/.test(previous)) {
        document.getElementById('job-' + previous)?.focus();
      } else if (fromList && id.value) document.querySelector<HTMLElement>('.detail')?.focus();
    });
  }
  function search() {
    visit(path(campus.value ? 'campus' : 'jobs', undefined, false, keyword.value.trim()));
  }
  function reset() {
    category.value = city.value = keyword.value = '';
    visit(path(page.value));
  }
  function switchLanguage(value: string) {
    const params = query();
    params.set('lang', value === 'en_US' ? 'en' : value === 'zh_TW' ? 'zh-TW' : 'zh-CN');
    history.replaceState(null, '', location.pathname + '?' + params + location.hash);
    previousUrl = location.href;
  }
  restore();
  watchEffect(() => {
    const title =
      mode.value !== 'jobs'
        ? en.value
          ? 'Candidate center'
          : '候选人中心'
        : current.value
        ? en.value
          ? current.value.job.englishTitle || current.value.job.title
          : current.value.job.title
        : tabs[page.value][lang.value];
    const favicon = document.querySelector<HTMLLinkElement>('link[rel="icon"]');
    if (favicon) favicon.href = logo.value;
    document.title = ui(title) + ' · ' + name.value;
  });
  // A page restored from the browser cache must not accept results from its previous account or application.
  const accessGeneration = ref(0);
  function clear() {
    token.value = '';
    accessGeneration.value++;
  }
  window.addEventListener('popstate', back);
  window.addEventListener('pagehide', clear);
  onUnmounted(() => {
    window.removeEventListener('popstate', back);
    window.removeEventListener('pagehide', clear);
  });
  async function load() {
    loading.value = true;
    failed.value = false;
    try {
      const response = await fetch(careersBase + '/careers/jobs', { credentials: 'omit', cache: 'no-store' });
      const result = await response.json();
      if (!response.ok || result.code !== 0) throw new Error();
      jobs.value = result.data.map((row: Publication) => ({ ...row, job: JSON.parse(row.content) }));
    } catch {
      failed.value = true;
    } finally {
      loading.value = false;
    }
  }
  void post<Site>('account/site', {})
    .then((data) => {
      site.value = data;
    })
    .catch(() => {
      site.value = {};
    });
  void load();
</script>

<template>
  <ConfigProvider :locale="componentLocale">
  <div class="careers" :lang="locale.replace('_', '-')" :style="{ '--brand': brandColor(site.accent) }">
    <header class="mast">
      <div class="frame">
        <a class="brand" :href="path('home')" @click="follow($event, path('home'))">
          <img :src="logo" @error="failedLogo = ($event.currentTarget as HTMLImageElement).src" alt="" referrerpolicy="no-referrer" />
          <strong>{{ name }}</strong>
        </a>
        <nav>
          <a
            v-for="(labels, key) in tabs"
            :key="key"
            :href="path(key)"
            @click="follow($event, path(key))"
            :class="{ selected: mode === 'jobs' && page === key }"
            :aria-current="mode === 'jobs' && page === key ? 'page' : undefined"
            >{{ $ui(labels[lang]) }}</a
          >
          <button type="button" @click="guest()">{{ $ui('续填与回执') }}</button>
        </nav>
        <LanguageSelect @change="switchLanguage" />
        <CareerAction class="sign" @click="navigate(undefined, true)">{{ token ? (en ? 'My applications' : $ui('我的申请')) : en ? 'Log in' : $ui('登录') }}</CareerAction>
      </div>
    </header>
    <div v-if="mode !== 'jobs'" :key="accessGeneration" class="access-bg">
      <GuestApplication ref="guestView" v-if="mode === 'guest'" :key="id || 'resume'" :publication="current?.publicationId"
        :title="(en && current?.job.englishTitle) || current?.job.title" :loading="loading"
        :unavailable="!!id && !current" @leave="navigate()" />
      <main v-else-if="site.portalDisabled" role="status">{{ $ui('自助已停用，请联系招聘人员') }}</main>
      <CandidatePortal v-else-if="mode === 'application'" :manual-review="!!site.manualReview" />
      <main v-else-if="site.mailDisabled && !token" role="status">{{ $ui('邮件已停用，请联系招聘人员') }}</main>
      <CandidateAccount
        v-else
        :key="id || 'home'"
        :publication="current?.publicationId"
        :title="(en && current?.job.englishTitle) || current?.job.title"
        :token="token"
        :test-email="site.testCandidateEmail"
        @login="token = $event"
        @logout="
          clear();
          navigate();
        "
        @jobs="navigate()"
      />
    </div>
    <main v-else-if="page === 'about'" class="frame about">
      <div>
        <h1>{{ $ui(tabs.about[lang]) }}</h1>
        <h2>{{ name }}</h2>
        <p>{{ text('about') || text('intro') }}</p>
        <CareerAction class="more" :href="path('jobs')" @click="follow($event, path('jobs'))"
          >{{ en ? 'Explore positions' : $ui('查看在招职位') }} <ArrowRightOutlined aria-hidden="true"
        /></CareerAction>
      </div>
      <img v-if="!heroFailed && publicUrl(site.hero)" @error="heroFailed = true" :src="publicUrl(site.hero)" alt="" referrerpolicy="no-referrer" />
    </main>
    <main v-else-if="page === 'home'" class="landing">
      <section class="hero">
        <img v-if="!heroFailed && publicUrl(site.hero)" @error="heroFailed = true" :src="publicUrl(site.hero)" alt="" fetchpriority="high" referrerpolicy="no-referrer" />
        <div class="frame">
          <h1>{{ text('headline') || name }}</h1>
          <p>{{ text('intro') }}</p>
          <CareerSearch v-model="keyword" :en="en" @search="search" />
        </div>
      </section>
      <div class="frame shortcuts">
        <a v-for="key in ['jobs', 'campus', 'about'] as const" :key="key" :href="path(key)" @click="follow($event, path(key))"
          >{{ $ui(tabs[key][lang]) }} <ArrowRightOutlined aria-hidden="true"
        /></a>
      </div>
    </main>
    <main v-else-if="!id">
      <section id="positions" class="frame positions">
        <div class="list-head">
          <h2>
            {{ $ui(tabs[page][lang]) }} <small>{{ visible.length }}</small>
          </h2>
        </div>
        <div class="job-tools">
          <CareerSearch class="listing-search" v-model="keyword" :en="en" @search="search" />
          <div class="location-filter">
            <EnvironmentOutlined aria-hidden="true" />
            <LocationSelect v-model:value="city" :aria-label="en ? 'Location' : $ui('工作地点')"
              :options="[{ value: '', label: en ? 'All locations' : $ui('全部工作地点') }, ...cities.map(value => ({value, label: value}))]"
              :virtual="false" :get-popup-container="element => element.parentElement"
              popup-class-name="career-locations" />
          </div>
        </div>
        <div v-if="!campus" class="filters" role="group" :aria-label="en ? 'Categories' : $ui('招聘类型')">
          <button :aria-pressed="!category" @click="category = ''">{{ en ? 'All' : $ui('全部') }}</button>
          <button v-for="(label, key) in categories" :key="key" :aria-pressed="category === key" @click="category = key">{{ $ui(label[lang]) }}</button>
        </div>
        <p v-if="loading" role="status">{{ en ? 'Loading…' : $ui('加载中…') }}</p>
        <button v-else-if="failed" @click="load">{{ en ? 'Retry' : $ui('加载失败，重试') }}</button>
        <p v-else-if="!visible.length" class="career-empty" role="status">
          {{ en ? 'No open positions found' : $ui('暂无符合条件的在招职位') }}
          <button v-if="keyword || city || category" @click="reset"><CloseOutlined /> {{ en ? 'Clear filters' : $ui('清除筛选') }}</button>
        </p>
        <a
          v-for="row in visible"
          v-else
          :key="row.publicationId"
          :id="'job-' + row.publicationId"
          class="job"
          :href="path(page, row.publicationId, false, keyword)"
          @click.prevent="navigate(row.publicationId)"
        >
          <div>
            <b>{{ en ? row.job.englishTitle || row.job.title : row.job.title }}</b>
            <span><EnvironmentOutlined /> {{ row.job.location }}　/　{{ $ui(categories[row.job.category][lang]) }}</span>
          </div>
          <span class="view">{{ en ? 'View job' : $ui('查看详情') }} <ArrowRightOutlined aria-hidden="true" /></span>
        </a>
      </section>
    </main>
    <main v-else class="frame detail" tabindex="-1">
      <button @click="navigate()">← {{ $ui(tabs[page][lang]) }}</button>
      <p v-if="loading">{{ en ? 'Loading…' : $ui('加载中…') }}</p>
      <button v-else-if="failed" @click="load">{{ en ? 'Retry' : $ui('重新加载') }}</button>
      <template v-else-if="current">
        <p class="window">{{ $ui('发布编号') }} #{{ current.publicationId }} · {{ $ui('截止时间') }}
          <time :datetime="current.endsAt">{{ new Date(current.endsAt).toLocaleString(locale.replace('_','-'), {timeZoneName:'short'}) }}</time>
        </p>
        <PublicJob :job="current.job" :lang="lang" />
        <CareerAction class="direct" @click="guest(current.publicationId)">{{ $ui('免注册申请') }} <ArrowRightOutlined aria-hidden="true" /></CareerAction>
        <CareerAction class="apply" @click="navigate(current.publicationId, true)">{{ token ? $ui('使用当前账号申请') : $ui('登录后申请') }} <ArrowRightOutlined aria-hidden="true" /></CareerAction>
      </template>
      <p v-else>{{ en ? 'Position no longer available' : $ui('职位已下架或暂未开放') }}</p>
    </main>
    <footer>
      <div class="frame">
        <strong>{{ name }}</strong>
        <a v-if="publicUrl(site.website)" :href="publicUrl(site.website)" rel="noreferrer">{{ en ? 'Website' : $ui('企业官网') }}</a>
        <a v-if="publicUrl(site.privacy)" :href="publicUrl(site.privacy)" rel="noreferrer">{{ en ? 'Privacy' : $ui('隐私政策') }}</a>
        <a v-if="site.contact" :href="'mailto:' + encodeURIComponent(site.contact)">{{ site.contact }}</a>
        <button @click="navigate(undefined, true)">{{ en ? 'Candidate center' : $ui('候选人中心') }}</button>
        <small>{{ text('footer') || '© ' + new Date().getFullYear() + ' ' + name }}　{{ site.registration }}</small>
      </div>
    </footer>
  </div>
  </ConfigProvider>
</template>
