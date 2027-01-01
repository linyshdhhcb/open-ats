<script setup lang="ts">
  import { ui, uiDateTime } from '/@/i18n/ui';
  import { computed, onMounted, reactive, ref } from 'vue';
  import { message, Popconfirm } from 'ant-design-vue';
  import { openingApi } from '/@/api/opening/opening-api';
  import type { OpeningDetail } from '/@/types/opening/opening-types';
  import { categories, fields, periods, type Publication, type PublicationContent } from '/@/types/opening/publication-types';
  import ApplicationFormPreview from './application-form-preview.vue';
  import PublicJob from './public-job.vue';

  const props = defineProps<{ opening: OpeningDetail }>();
  const emit = defineEmits<{ saved: [] }>();
  const opening = props.opening;
  const publicLink = (id: number) => new URL('/careers.html?id=' + id, window.location.origin).href;
  function selectLink(event: FocusEvent) { (event.target as HTMLInputElement).select(); }
  const current = ref<Publication>();
  const busy = ref(false);
  const ready = ref(false);
  const editing = ref(false);
  const preview = ref(false);
  const lang = ref(0);
  const previous = ref<PublicationContent>();
  const differences = computed(() => {
    if (!previous.value) return [];
    const before = previous.value.requiredFields;
    const after = content.requiredFields;
    const changes = after.filter(key => !before.includes(key)).map(key => '新增必填 ' + fields[key][0]);
    for (const key of before) {
      if (!after.includes(key)) changes.push('取消必填 ' + fields[key][0]);
    }
    if (content.resumeOptional !== previous.value.resumeOptional) {
      changes.push(content.resumeOptional ? '简历改为选填' : '简历改为必填');
    }
    return changes;
  });
  const jd = opening.jdHistory?.find(row => row.revisionNo === opening.jdRevisionNo);
  const content = reactive<PublicationContent>({
    title: opening.title, englishTitle: '', location: opening.location,
    description: jd ? jd.responsibilities + '\n\n' + jd.requirements : '',
    englishDescription: '', category: 'SOCIAL', requiredFields: ['EXPERIENCE'], resumeOptional: false,
    disclosePay: !!opening.payRequired, currency: 'CNY', payPeriod: 'MONTH',
  });
  const selectedForm = computed(() => opening.publishedForms?.find(row => row.code === content.category));
  const local = (date: Date) => new Date(date.getTime() - date.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
  const timezone = Intl.DateTimeFormat().resolvedOptions().timeZone;
  const start = ref(local(new Date()));
  const end = ref(local(new Date(Date.now() + 30 * 86400000)));
  const valid = computed(() => [content.title, content.englishTitle, content.location, content.description, content.englishDescription]
    .every(value => value.trim()) && content.description.length <= 10000 && start.value && end.value > start.value && new Date(end.value).getTime() > Date.now()
    && (!content.disclosePay || (Number(content.minimum) > 0 && Number(content.maximum) >= Number(content.minimum))));
  onMounted(async () => {
    const row = (await openingApi.publication(opening.openingId)).data;
    if (row) {
      current.value = row;
      const prior = JSON.parse(row.content);
      previous.value = prior;
      if (row.revisionNo === opening.jdRevisionNo) Object.assign(content, prior);
    }
    if (opening.payRequired) content.disclosePay = true;
    ready.value = true;
  });
  function changeCategory() {
    content.requiredFields = content.category === 'HOURLY' ? [] : content.category === 'SOCIAL' ? ['EXPERIENCE'] : ['EDUCATION'];
    content.resumeOptional = content.category === 'HOURLY';
    preview.value = false;
  }
  async function save(withdraw: boolean) {
    if (busy.value || (!withdraw && !valid.value)) return;
    busy.value = true;
    try {
      if (withdraw) {
        await openingApi.withdrawPublication(opening.openingId, opening.version);
      } else {
        await openingApi.publish({
          openingId: opening.openingId, expectedVersion: opening.version,
          startsAt: new Date(start.value).toISOString(), endsAt: new Date(end.value).toISOString(),
          content: { ...content, minimum: content.disclosePay ? content.minimum : undefined,
            maximum: content.disclosePay ? content.maximum : undefined },
        });
      }
      message.success(ui(withdraw ? '已下架' : '已保存发布版本'));
      emit('saved');
    } finally {
      busy.value = false;
    }
  }
</script>

<template>
  <section v-if="ready">
    <h3>{{ $ui('招聘官网') }}</h3>
    <label v-if="current">{{ $ui('公开链接') }}
      <input readonly :value="publicLink(current.publicationId)" @focus="selectLink" style="width:100%;margin-bottom:12px" />
    </label>
    <a-space wrap>
      <template v-if="current">
        <a :href="'/careers.html?id=' + current.publicationId" target="_blank" rel="noopener">{{ $ui('发布 #') }}{{ current.publicationId }} · JD v{{ current.revisionNo }}</a>
        <span>{{ uiDateTime(current.startsAt) }} {{ $ui('至') }} {{ uiDateTime(current.endsAt) }}</span>
        <Popconfirm :title="$ui('下架后原链接将失效')" @confirm="save(true)"><a-button :loading="busy">{{ $ui('下架') }}</a-button></Popconfirm>
      </template>
      <a-button v-if="jd && !opening.confidential && opening.intakeStatus === 'ACCEPTING'" @click="editing = !editing">
        {{ editing ? $ui('收起') : current ? $ui('发布新版本') : $ui('发布到官网') }}
      </a-button>
      <span v-else>{{ $ui('普通职位开放收件并填写 JD 后可发布') }}</span>
    </a-space>
    <a-form v-if="editing" layout="vertical" @input="preview = false" @submit.prevent>
      <a-form-item :label="$ui('中文标题')"><a-input v-model:value="content.title" :maxlength="120" /></a-form-item>
      <a-form-item :label="$ui('英文标题')"><a-input v-model:value="content.englishTitle" :maxlength="120" /></a-form-item>
      <a-form-item :label="$ui('工作地')"><a-input v-model:value="content.location" :maxlength="160" /></a-form-item>
      <a-form-item :label="$ui('中文职位说明 · Markdown')"><a-textarea v-model:value="content.description" :rows="5" :maxlength="10000" /></a-form-item>
      <a-form-item :label="$ui('英文职位说明 · Markdown')"><a-textarea v-model:value="content.englishDescription" :rows="5" :maxlength="10000" /></a-form-item>
      <a-form-item :label="$ui('招聘类型')">
        <a-radio-group v-model:value="content.category" @change="changeCategory">
          <a-radio v-for="(names, key) in categories" :key="key" :value="key">{{ $ui(names[0]) }}</a-radio>
        </a-radio-group>
      </a-form-item>
      <a-form-item :label="$ui('申请表必填项 · 姓名和联系方式始终必填')">
        <a-checkbox-group v-model:value="content.requiredFields">
          <a-checkbox v-for="(names, key) in fields" :key="key" :value="key">{{ $ui(names[0]) }}</a-checkbox>
        </a-checkbox-group>
      </a-form-item>
      <a-space wrap>
        <a-checkbox v-model:checked="content.resumeOptional">{{ $ui('允许免简历') }}</a-checkbox>
        <a-checkbox v-model:checked="content.disclosePay" :disabled="opening.payRequired">{{ $ui('公开薪资') }}</a-checkbox>
      </a-space>
      <p v-if="opening.payRequired">{{ $ui('该职位必须公开薪资范围') }}</p>
      <a-space v-if="content.disclosePay" wrap>
        <a-input-number v-model:value="content.minimum" :precision="0" :min="1" :placeholder="$ui('下限')" />
        <a-input-number v-model:value="content.maximum" :precision="0" :min="1" :placeholder="$ui('上限')" />
        <a-select v-model:value="content.currency" :options="['CNY','USD','EUR'].map(value => ({ value }))" />
        <a-select v-model:value="content.payPeriod" :options="Object.entries(periods).map(([value, label]) => ({ value, label: $ui(label[0]) }))" />
      </a-space>
      <a-form-item :label="$ui('有效期 · 本地时间')">
        <p>{{ $ui('当前设备时间') }} · {{ timezone }}</p>
        <a-space wrap>
          <input v-model="start" type="datetime-local" :aria-label="$ui('开始时间')" />
          <input v-model="end" type="datetime-local" :aria-label="$ui('结束时间')" />
        </a-space>
      </a-form-item>
      <a-alert v-if="differences.length" type="warning" :message="differences.join('，')" />
      <p v-if="!valid">{{ $ui('请填写双语标题、职位说明和工作地，并核对有效期与薪资上下限。') }}</p>
      <a-space wrap>
        <a-button @click="preview = true; lang = 0">{{ $ui('中文预览') }}</a-button>
        <a-button @click="preview = true; lang = 1">English</a-button>
        <a-button type="primary" :disabled="!valid || !preview" :loading="busy" @click="save(false)">
          {{ current ? $ui('替换原发布并使旧链接失效') : $ui('确认发布') }}
        </a-button>
      </a-space>
      <PublicJob v-if="preview" :job="content" :lang="lang" />
    </a-form>
    <ApplicationFormPreview v-if="editing && preview" :key="JSON.stringify([content.category, content.requiredFields, content.resumeOptional, selectedForm?.revision])"
      :job="content" :lang="lang" :published="selectedForm" />
  </section>
</template>
<style scoped>
  h3 { margin: 24px 0 12px; color: inherit; font-weight: 600; }
  form { margin-top: 16px; }
  form > .ant-space { display: flex; margin-bottom: 16px; }
</style>
