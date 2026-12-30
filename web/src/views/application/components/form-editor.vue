<script setup lang="ts">
  import { computed, onScopeDispose, ref, watch } from 'vue';
  import { useI18n } from 'vue-i18n';
  import { message } from 'ant-design-vue';
  import { ui } from '/@/i18n/ui';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { formApi } from '/@/api/application/form-api';
  import { requestId } from '/@/utils/recruiting-id-utils';
  import { categories } from '/@/types/opening/publication-types';
  import type { RecruitingCompany } from '/@/types/recruiting/assignment-types';
  import type { Definition, FormAnswers, Field, FieldType, FormCode, FormKind, Revision, Translation, Language } from '/@/types/application/form-types';
  import FormFields from '/@/components/application/form-fields.vue';

  const props = defineProps<{ company: RecruitingCompany }>();
  const emit = defineEmits<{ close: []; denied: [] }>();
  const { locale } = useI18n();
  const permissions = computed(() => props.company.configActions ?? []);
  const editable = computed(() => permissions.value.includes('FORM_EDIT') && hasWebPermission('application:formEdit'));
  const publishable = computed(() => permissions.value.includes('FORM_PUBLISH') && hasWebPermission('application:formPublish'));
  const codes = computed(() => [
    ...Object.entries(categories).map(([value, labels]) => ({ value, label: ui('申请表') + ' · ' + ui(labels[0]) })),
    { value: 'DEFAULT', label: ui('面评表') },
  ]);
  const languages = { zh_CN: '简体中文', zh_TW: '繁體中文', en_US: 'English' };
  const statusLabels = { DRAFT: '草稿', PUBLISHED: '已发布', RETIRED: '已停用' };
  const types = { SHORT: '短文本', LONG: '长文本', NUMBER: '数字', DATE: '日期', SINGLE: '单选', MULTI: '多选' };
  const typeOptions = computed(() => Object.entries(types).map(([value, label]) => ({ value, label: ui(label) })));
  const language = ref<Language>(locale.value as Language);
  const code = ref<FormCode>('SOCIAL');
  const kind = computed<FormKind>(() => code.value === 'DEFAULT' ? 'INTERVIEW' : 'APPLICATION');
  const catalog = () => ({ companyId: props.company.companyId, code: code.value, kind: kind.value });
  const history = ref<Revision[]>([]);
  const more = ref(false);
  const source = ref<Revision>();
  const definition = ref<Definition>({ fields: [] });
  const latest = computed(() => history.value[0]?.revision ?? 0);
  const unchanged = computed(() => source.value && JSON.stringify(source.value.definition) === JSON.stringify(definition.value));
  const busy = ref(false);
  const loaded = ref(false);
  const preview = ref(false);
  const mobile = ref(false);
  const sample = ref<FormAnswers>({});
  let generation = 0;
  let retry = { fingerprint: '', id: '' };
  onScopeDispose(() => { generation++; });
  const translation = (): Translation => ({ zh_CN: '', zh_TW: '', en_US: '' });
  function select(row?: Revision) {
    source.value = row;
    definition.value = row ? JSON.parse(JSON.stringify(row.definition)) :
      { fields: [], ...(kind.value === 'APPLICATION' && { notice: translation() }) };
    sample.value = {};
  }
  async function load(append = false) {
    const id = ++generation;
    busy.value = true;
    if (!append) loaded.value = false;
    try {
      const { data } = await formApi.history({ ...catalog(), before: append ? history.value.at(-1)?.revision : undefined });
      if (generation !== id) return;
      history.value = append ? [...history.value, ...data] : data;
      more.value = data.length === 20;
      if (!append) select(data[0]);
      loaded.value = true;
    } catch (error) {
      if (id === generation && (error as { code?: number })?.code === 30005) emit('denied');
    } finally {
      if (id === generation) busy.value = false;
    }
  }
  watch(code, () => { history.value = []; select(); void load(); }, { immediate: true });
  const historyOptions = computed(() => history.value.map(row => ({ value: row.formRevisionId,
    label: 'v' + row.revision + ' · ' + ui(statusLabels[row.status]) })));
  function setType(field: Field, type: FieldType) {
    field.type = type;
    if (type === 'SHORT' || type === 'LONG') field.maxLength = type === 'SHORT' ? 120 : 1000;
    else delete field.maxLength;
    if (type === 'SINGLE' || type === 'MULTI') field.options = [{ key: '', label: translation() }];
    else delete field.options;
  }
  function addField() {
    definition.value.fields.push({ key: '', type: 'SHORT', maxLength: 120, required: false, label: translation() });
  }
  const parents = (field: Field) => definition.value.fields.filter(other => other !== field && other.key && other.options?.length)
    .map(other => ({ label: other.key, value: other.key }));
  const conditions = (field: Field) => definition.value.fields.find(other => other.key === field.when?.key)
    ?.options?.filter(item => item.key && !item.disabled).map(item => ({ label: item.key, value: item.key }));
  const translated = (text: Translation) => Object.values(text).every(value => value.trim());
  const validKey = (value: string) => /^[A-Z][A-Z0-9_]{0,31}$/.test(value);
  const ready = computed(() => {
    const rows = definition.value.fields;
    if (new Set(rows.map(row => row.key)).size !== rows.length) return false;
    return (!definition.value.notice || translated(definition.value.notice)) &&
      rows.every(row => validKey(row.key) && translated(row.label) &&
        (!row.when || conditions(row)?.some(opt => opt.value === row.when?.is)) &&
        (!row.options || row.options.some(item => !item.disabled) &&
          new Set(row.options.map(item => item.key)).size === row.options.length &&
          row.options.every(item => validKey(item.key) && translated(item.label))));
  });
  const canPublish = computed(() => publishable.value && source.value?.status === 'DRAFT' &&
    latest.value === source.value.revision && unchanged.value);
  async function save(publish: boolean) {
    if (busy.value || !loaded.value || (publish ? !canPublish.value : !editable.value || !ready.value)) return;
    const id = generation;
    const fingerprint = JSON.stringify([catalog(), publish, source.value?.formRevisionId, latest.value, definition.value]);
    if (fingerprint !== retry.fingerprint) retry = { fingerprint, id: requestId() };
    busy.value = true;
    try {
      if (publish && source.value) {
        await formApi.publish({ companyId: props.company.companyId, formRevisionId: source.value.formRevisionId,
          expectedVersion: source.value.version, requestId: retry.id });
      } else {
        await formApi.save({ ...catalog(), expectedRevision: latest.value, sourceRevisionId: source.value?.formRevisionId,
          definition: definition.value, requestId: retry.id });
      }
      if (id !== generation) return;
      message.success(ui(publish ? '已发布' : '已保存草稿'));
      retry = { fingerprint: '', id: '' };
      await load();
    } catch (error) {
      if (id === generation && (error as { code?: number })?.code === 30005) emit('denied');
    } finally {
      if (id === generation) busy.value = false;
    }
  }
</script>

<template>
  <a-drawer open width="min(840px, 100vw)" :title="$ui('招聘表单') + ' · ' + company.companyName" :closable="!busy"
    :mask-closable="!busy" @close="emit('close')">
    <a-space wrap>
      <a-select v-model:value="code" :options="codes" :disabled="busy" :aria-label="$ui('表单类别')" style="width: 220px" />
      <a-select v-if="history.length" :value="source?.formRevisionId" :options="historyOptions" :disabled="busy"
        :aria-label="$ui('历史版本')" style="width: 160px"
        @change="(id: number) => select(history.find(row => row.formRevisionId === id))" />
      <a-button v-if="more" :disabled="busy" @click="load(true)">{{ $ui('更早版本') }}</a-button>
      <a-button :disabled="busy" @click="load()">{{ $ui('重新加载') }}</a-button>
    </a-space>
    <a-spin v-if="busy && !loaded" />
    <template v-if="loaded">
      <p class="hint">{{ $ui('保存会新增修订。发布只更新本类别的在架申请表或之后安排的面试。') }}</p>
      <a-tabs v-model:active-key="language">
        <a-tab-pane v-for="(label, lang) in languages" :key="lang" :tab="label" />
      </a-tabs>
      <a-form layout="vertical" :disabled="busy || !editable">
        <a-form-item v-if="definition.notice" :label="$ui('本人告知文本')" required>
          <a-textarea v-model:value="definition.notice[language]" :rows="3" :maxlength="2000" show-count />
        </a-form-item>
        <p>{{ $ui('编号使用大写字母、数字和下划线，以字母开头。改变含义或类型须另设编号。') }}</p>
        <section v-for="(field, index) in definition.fields" :key="index" class="field">
          <div class="line">
            <a-input v-model:value="field.key" :placeholder="$ui('字段编号')" :aria-label="$ui('字段编号')" :maxlength="32" />
            <a-select :value="field.type" :options="typeOptions" :aria-label="$ui('字段类型')" @change="(value: FieldType) => setType(field, value)" />
            <a-input-number v-if="field.maxLength !== undefined" v-model:value="field.maxLength" :min="1" :precision="0"
              :max="field.type === 'SHORT' ? 250 : 4000" :aria-label="$ui('最大长度')" />
            <a-checkbox v-model:checked="field.required">{{ $ui('必填') }}</a-checkbox>
            <a-button danger type="text" @click="definition.fields.splice(index, 1)">{{ $ui('移除') }}</a-button>
          </div>
          <a-input v-model:value="field.label[language]" :placeholder="$ui('字段名称')" :aria-label="$ui('字段名称')" :maxlength="120" />
          <template v-if="field.options">
            <div v-for="(item, order) in field.options" :key="order" class="line">
              <a-input v-model:value="item.key" :placeholder="$ui('选项编号')" :aria-label="$ui('选项编号')" :maxlength="32" />
              <a-input v-model:value="item.label[language]" :placeholder="$ui('选项名称')" :aria-label="$ui('选项名称')" :maxlength="120" />
              <a-checkbox v-model:checked="item.disabled">{{ $ui('停用') }}</a-checkbox>
              <a-button danger type="text" @click="field.options.splice(order, 1)">{{ $ui('移除') }}</a-button>
            </div>
            <a-button :disabled="!editable || busy || field.options.length >= 40" @click="field.options.push({ key: '', label: translation() })">
              {{ $ui('添加选项') }}
            </a-button>
          </template>
          <div class="line">
            <a-select :value="field.when?.key" :placeholder="$ui('显示条件（可选）')" :aria-label="$ui('显示条件（可选）')"
              :options="parents(field)" allow-clear @change="(key?: string) => field.when = key ? { key, is: '' } : undefined" />
            <a-select v-if="field.when" v-model:value="field.when.is" :aria-label="$ui('父项选值')" :options="conditions(field)" />
          </div>
        </section>
        <a-button v-if="editable" type="dashed" block :disabled="busy || definition.fields.length >= 40" @click="addField">{{ $ui('添加字段') }}</a-button>
      </a-form>
      <p v-if="!ready" role="alert">{{ $ui('请补齐三语文本，核对编号、选项和联动。') }}</p>
    </template>
    <template #footer>
      <a-space wrap>
        <a-button :disabled="!loaded" @click="sample = {}; preview = true">{{ $ui('预览') }}</a-button>
        <a-button v-if="editable" :disabled="!ready || !loaded || busy" @click="save(false)">{{ $ui('保存为新草稿') }}</a-button>
        <a-popconfirm v-if="publishable" :title="$ui('确认发布此版表单？')" :disabled="!canPublish || busy" @confirm="save(true)">
          <a-button type="primary" :disabled="!canPublish || busy">{{ $ui('发布表单') }}</a-button>
        </a-popconfirm>
      </a-space>
    </template>
    <a-drawer :open="preview" :width="mobile ? 'min(390px, 100vw)' : 'min(760px, 100vw)'"  :title="$ui('表单预览')" @close="preview = false">
      <a-switch v-model:checked="mobile" :checked-children="$ui('手机')" :un-checked-children="$ui('桌面')" />
      <FormFields v-if="preview" v-model="sample" :definition="definition" :language="language" />
      <p v-if="definition.notice">{{ definition.notice[language] }}</p>
    </a-drawer>
  </a-drawer>
</template>

<style scoped>
  .hint { margin: 16px 0; }
  .field { margin: 16px 0; padding: 16px; background: rgba(128, 128, 128, .07); display: grid; gap: 12px; }
  .line { display: flex; flex-wrap: wrap; align-items: center; gap: 10px; }
  .line :is(.ant-select, .ant-input) { min-width: 125px; flex: 1 1 150px; }
</style>
