<script setup lang="ts">
  import { vFocusError } from '/@/directives/focus-error-directive';
  import { computed, onScopeDispose, reactive, ref, shallowRef } from 'vue';
  import { message } from 'ant-design-vue';
  import { openingApi } from '/@/api/opening/opening-api';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import type { JdTemplate } from '/@/types/opening/jd-types';
  import type { OpeningDetail } from '/@/types/opening/opening-types';
  import type { RecruitingCompany } from '/@/types/recruiting/assignment-types';
  import { requestId } from '/@/utils/recruiting-id-utils';
  import { copyBody, revisionBody, templateBody, type TemplateDraft } from '../jd-policy';
  import JdEditor from './jd-editor.vue';
  import JdPicker from './jd-picker.vue';
  import JdContent from './jd-content.vue';

  const props = defineProps<{
    company: RecruitingCompany;
    target: { opening: OpeningDetail; row?: never; disable?: never } | { opening?: never; row?: JdTemplate; disable?: boolean };
    current: () => boolean;
  }>();
  const emit = defineEmits<{ close: []; saved: []; denied: [] }>();
  const { opening, row, disable } = props.target;
  const title = opening ? '修订职位说明' : disable ? '停用模板' : row ? '修订模板' : '新建模板';
  const fields = reactive<TemplateDraft>({
    name: row?.name ?? '', scope: row ? (row.departmentId == null ? 'COMPANY' : 'DEPARTMENT') : undefined,
    departmentId: row?.departmentId ?? undefined,
  });
  const options = computed(() => props.company.departmentIds.map(value => ({
    title: props.company.departmentNames?.[value] || '部门 ' + value, value,
  })));
  const body = ref(copyBody(row ?? opening?.jdHistory?.find(r => r.revisionNo === opening.jdRevisionNo)));
  const picker = ref(false);
  const source = shallowRef<JdTemplate>();
  const loading = ref(false);
  const errorText = ref('');
  const retry = shallowRef<() => Promise<{ data: { revisionNo: number } }>>();
  let disposed = false;
  onScopeDispose(() => { disposed = true; });

  function apply(item: JdTemplate) {
    if (!props.current() || !hasWebPermission('opening:templateQuery')) return emit('denied');
    source.value = item;
    body.value = copyBody(item);
    picker.value = false;
  }

  function prepare() {
    if (opening) {
      const data = revisionBody(opening, body.value, source.value, requestId());
      return typeof data === 'string' ? data : () => openingApi.reviseJD(data);
    }
    const data = templateBody(props.company, fields, body.value, row, !!disable, requestId());
    return typeof data === 'string' ? data : () => openingApi.saveTemplate(data);
  }

  async function save() {
    if (loading.value || picker.value || disposed) return;
    if (!props.current() || (source.value && !hasWebPermission('opening:templateQuery'))) return emit('denied');
    const send = retry.value ?? prepare();
    if (typeof send === 'string') {
      errorText.value = send;
      return;
    }
    loading.value = true;
    errorText.value = '';
    try {
      const result = await send();
      if (disposed || !props.current()) return;
      message.success(title + '成功 · v' + result.data.revisionNo);
      emit('saved');
    } catch (error) {
      if (disposed || !props.current()) return;
      const response = error as { data?: { code?: number }; response?: { status?: number } };
      if (response?.data?.code === 30005 || response?.response?.status === 403) return emit('denied');
      if (typeof response?.data?.code === 'number') {
        retry.value = undefined;
        errorText.value = '提交失败，请核对内容。若版本、权限或模板状态已变化，请关闭并刷新。';
      } else {
        retry.value = send;
        errorText.value = '结果未知，请按原请求重试。关闭后请先核实最新版本。';
      }
    } finally {
      if (!disposed) loading.value = false;
    }
  }
</script>

<template>
  <a-modal :open="true" :title="title" :width="710" :mask-closable="false" :closable="!loading" :keyboard="!loading"
    :cancel-button-props="{ disabled: loading }" :confirm-loading="loading" :ok-button-props="{ danger: !!disable }"
    :ok-text="retry ? '按原请求重试' : disable ? '确认停用' : '保存并生效'" @ok="save" @cancel="!loading && emit('close')">
    <a-form layout="vertical" :disabled="loading || !!retry" @submit.prevent>
      <template v-if="opening">
        <h3>{{ opening.title }} · {{ opening.confidential ? $ui('保密职位') : $ui('普通职位') }}</h3>
        <a-space wrap>
          <a-button v-if="hasWebPermission('opening:templateQuery')" @click="picker = true">{{ $ui('选用模板') }}</a-button>
          <span v-if="source">{{ source.name }} · v{{ source.revisionNo }}</span>
          <span v-else>{{ $ui('独立修订，不影响原模板') }}</span>
        </a-space>
        <a-divider />
      </template>
      <template v-else>
        <a-form-item :label="$ui('模板名称')" required>
          <a-input v-model:value="fields.name" :maxlength="100" show-count :disabled="disable || loading || !!retry" />
        </a-form-item>
        <a-form-item :label="company.companyName + $ui(' · 适用范围')" required>
          <a-radio-group v-model:value="fields.scope" :disabled="!!row || loading || !!retry" @change="fields.departmentId = undefined">
            <a-radio value="DEPARTMENT">{{ $ui('指定部门') }}</a-radio><a-radio value="COMPANY">{{ $ui('全公司') }}</a-radio>
          </a-radio-group>
          <a-tree-select v-if="fields.scope === 'DEPARTMENT'" v-model:value="fields.departmentId" show-search
            tree-node-filter-prop="title" :tree-data="options" :disabled="!!row || loading || !!retry" :placeholder="$ui('选择部门')" />
        </a-form-item>
      </template>
      <template v-if="disable">
        <a-alert type="warning" :message="$ui('停用后该范围内的职位将无法新套用此模板，现有职位说明保持不变。')" />
        <JdContent :body="body" />
      </template>
      <JdEditor v-else v-model="body" />
    </a-form>
    <a-alert v-if="errorText" v-focus-error="errorText" role="alert" type="error" :message="errorText" />
    <JdPicker v-if="picker && opening" :opening="opening" :draft="body" @close="picker = false" @apply="apply" @denied="emit('denied')" />
  </a-modal>
</template>
