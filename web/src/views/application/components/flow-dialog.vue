<script setup lang="ts">
  import { uiDateTime } from '/@/i18n/ui';
  import { vFocusError } from '/@/directives/focus-error-directive';
  import { computed, onScopeDispose, ref, shallowRef } from 'vue';
  import { message } from 'ant-design-vue';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { requestId } from '/@/utils/recruiting-id-utils';
  import { flowApi } from '/@/api/application/flow-api';
  import type { Flow, FlowDefinition, FlowResult } from '/@/types/application/flow-types';
  import { validateFlow, operationLabels, flowStatuses, flowWarning, type FlowOperation } from '../flow-policy';
  import FlowEditor from './flow-editor.vue';

  const props = defineProps<{ row: Flow; operation: FlowOperation; current: () => boolean }>();
  const emit = defineEmits<{ saved: []; close: []; denied: [] }>();
  const { row, operation } = props;
  const editable = ['new', 'copy', 'edit'].includes(operation);
  const name = ref('');
  const definition = ref<FlowDefinition>();
  const query = computed(() => ({ companyId: row.companyId, flowRevisionId: row.flowRevisionId }));
  const { data, loading, refresh, capture } = useAuthorizedQuery(() => query.value, async key => {
    const detail = (await flowApi.detail(key)).data;
    if (detail.companyId !== key.companyId || detail.flowRevisionId !== key.flowRevisionId ||
      detail.status !== row.status || detail.version !== row.version || !detail.definition || !props.current())
      throw new Error('流程已变化，请刷新列表');
    name.value = operation === 'new' ? '' : detail.name;
    definition.value = detail.definition;
    return detail;
  }, () => emit('denied'));
  const busy = ref(false);
  const errorText = ref('');
  const retry = shallowRef<() => Promise<{ data: FlowResult }>>();
  let disposed = false;
  onScopeDispose(() => { disposed = true; });

  function prepare(draft: FlowDefinition) {
    const key = { companyId: row.companyId, expectedVersion: row.version, flowRevisionId: row.flowRevisionId, requestId: requestId() };
    if (operation === 'retire') return () => flowApi.retire(key);
    if (!name.value.trim() || name.value.trim().length > 100) return '请填写 1 至 100 字的流程名称';
    const error = validateFlow(draft, operation === 'publish');
    if (error) return error;
    if (operation === 'publish') return () => flowApi.publish(key);
    const input = {
      companyId: row.companyId, name: name.value.trim(), definition: JSON.parse(JSON.stringify(draft)) as FlowDefinition,
      requestId: key.requestId, expectedVersion: operation === 'edit' ? row.version : 0,
      flowRevisionId: operation === 'edit' ? row.flowRevisionId : undefined,
      sourceRevisionId: operation === 'copy' ? row.flowRevisionId : undefined,
    };
    return () => flowApi.save(input);
  }
  async function save() {
    if (operation === 'view') return emit('close');
    if (disposed || busy.value || !data.value || !definition.value || !props.current()) return;
    const valid = capture();
    const send = retry.value ?? prepare(definition.value);
    if (typeof send === 'string') {
      errorText.value = send;
      return;
    }
    busy.value = true;
    errorText.value = '';
    try {
      const result = await send();
      if (!valid() || !props.current()) return;
      message.success((editable ? '已保存草稿' : '已' + operationLabels[operation]) + ' · v' + result.data.flowVersion);
      emit('saved');
    } catch (error) {
      if (!valid() || !props.current()) return;
      const response = error as { data?: { code?: number; msg?: string }; response?: { status?: number } };
      if (response?.data?.code === 30005 || response?.response?.status === 403) return emit('denied');
      if (typeof response?.data?.code === 'number') {
        retry.value = undefined;
        errorText.value = response.data.msg || '操作未完成，请重新核对流程版本';
      } else {
        retry.value = send;
        errorText.value = '结果未知，请按原请求重试。关闭后请核实流程状态。';
      }
    } finally {
      if (!disposed) busy.value = false;
    }
  }
</script>

<template>
  <a-modal :open="true" :title="operationLabels[operation] + ' · ' + row.name + ' v' + row.flowVersion" :width="910"
    :mask-closable="false" :closable="!busy" :keyboard="!busy" :cancel-button-props="{ disabled: busy }"
    :confirm-loading="busy" :ok-button-props="{ disabled: !data, danger: operation === 'retire' }"
    :ok-text="retry ? '按原请求重试' : editable ? '保存草稿' : operation === 'view' ? '关闭' : '确认' + operationLabels[operation]"
    @ok="save" @cancel="!busy && emit('close')">
    <a-spin v-if="loading" />
    <a-result v-else-if="!data || !definition" status="warning" :title="$ui('无法读取当前版本，请刷新列表')">
      <template #extra><a-button @click="refresh">{{ $ui('重试') }}</a-button></template>
    </a-result>
    <template v-else>
      <p>{{ flowStatuses[data.status] }} {{ $ui('· 版本 v') }}{{ data.flowVersion }} {{ $ui('· 并发版') }} {{ data.version }}</p>
      <p v-if="data.publishedAt">{{ $ui('发布人 #') }}{{ data.publishedBy }} · {{ uiDateTime(data.publishedAt) }}</p>
      <p v-if="data.retiredAt">{{ $ui('停用人 #') }}{{ data.retiredBy }} · {{ uiDateTime(data.retiredAt) }}</p>
      <a-alert v-if="operation === 'retire'" type="warning" :message="$ui('停用后不能再绑定此版本。收件中的职位须先换版，在途应聘继续办理。')" />
      <a-alert v-if="operation === 'publish'" type="warning" :message="$ui('发布后此版本只读。')" :description="flowWarning" />
      <a-input v-if="editable" v-model:value="name" :disabled="busy || !!retry" :placeholder="$ui('流程名称')" :aria-label="$ui('流程名称')" :maxlength="100" show-count />
      <FlowEditor :definition="definition" :editable="editable && !busy && !retry" />
      <a-alert v-if="errorText" v-focus-error="errorText" role="alert" type="error" :message="errorText" />
    </template>
  </a-modal>
</template>
