<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import { vFocusError } from '/@/directives/focus-error-directive';
  import { onScopeDispose, shallowRef, watch } from 'vue';
  import { message } from 'ant-design-vue';
  import type { Opening, ChangePreview } from '/@/types/opening/opening-types';
  import type { Flow } from '/@/types/application/flow-types';
  import { flowWarning, selectable } from '/@/views/application/flow-policy';
  import { openingApi } from '/@/api/opening/opening-api';
  import { requestId } from '/@/utils/recruiting-id-utils';
  import FlowSelector from './flow-selector.vue';

  const props = defineProps<{ opening: Opening; current: () => boolean }>();
  const emit = defineEmits<{ close: []; saved: []; denied: [] }>();
  const selection = shallowRef<Flow>();
  const preview = shallowRef<ChangePreview>();
  const busy = shallowRef(false);
  const errorText = shallowRef('');
  const retry = shallowRef<Parameters<typeof openingApi.bindFlow>[0]>();
  let disposed = false;
  onScopeDispose(() => { disposed = true; });
  watch(selection, () => { preview.value = undefined; errorText.value = ''; });
  async function save() {
    const flow = selection.value;
    const row = props.opening;
    if (busy.value || disposed || !props.current() || !flow || !selectable(flow, row.companyId) || flow.flowRevisionId === row.flowRevisionId) return;
    const change = { openingId: row.openingId, expectedVersion: row.version, flowRevisionId: flow.flowRevisionId };
    const command = retry.value ?? (preview.value?.allowed ? { ...change, requestId: requestId() } : undefined);
    busy.value = true;
    errorText.value = '';
    try {
      if (!command) {
        const result = await openingApi.changePreview(change);
        if (!disposed && props.current() && flow === selection.value) preview.value = result.data;
        return;
      }
      await openingApi.bindFlow(command);
      if (disposed || !props.current()) return;
      message.success(ui('已绑定流程 v') + flow.flowVersion);
      emit('saved');
    } catch (error) {
      if (disposed || !props.current()) return;
      const response = error as { data?: { code?: number; msg?: string }; response?: { status?: number } };
      if (response?.data?.code === 30005 || response?.response?.status === 403) return emit('denied');
      if (command && typeof response?.data?.code !== 'number') {
        retry.value = command;
        errorText.value = '结果未知，请按原请求重试。关闭后请先核实绑定结果。';
      } else {
        retry.value = undefined;
        preview.value = undefined;
        errorText.value = response?.data?.msg || '请刷新后重试';
      }
    } finally {
      if (!disposed) busy.value = false;
    }
  }
</script>

<template>
  <a-modal :open="true" :title="$ui('切换招聘流程')" :mask-closable="false" :closable="!busy" :keyboard="!busy"
    :cancel-button-props="{ disabled: busy }" :ok-button-props="{ disabled: !selection }" :confirm-loading="busy"
    :ok-text="retry ? '按原请求重试' : preview?.allowed ? '确认换版' : '预览影响'" @cancel="!busy && emit('close')" @ok="save">
    <p>{{ opening.title }} {{ $ui('· 当前') }} {{ opening.flowName === '默认招聘流程' ? $ui('默认招聘流程') : opening.flowName }} v{{ opening.flowVersion }}</p>
    <a-form layout="vertical">
      <a-form-item :label="$ui('目标流程')" required>
        <FlowSelector v-model="selection" :company-id="opening.companyId" :opening-id="opening.openingId"
          :exclude="opening.flowRevisionId" :disabled="busy || !!retry" @denied="emit('denied')" />
      </a-form-item>
    </a-form>
    <p v-if="selection">{{ $ui('换版后 ·') }} {{ selection.name }} v{{ selection.flowVersion }}</p>
    <a-alert type="warning" :message="flowWarning" />
    <a-alert v-if="preview" :type="preview.allowed ? 'success' : 'warning'"
      :message="preview.allowed ? $ui('可切换，既有应聘和访问记录不迁移。') : preview.blockers.join('；')" />
    <a-alert v-if="errorText" v-focus-error="errorText" type="error" :message="errorText" />
  </a-modal>
</template>
