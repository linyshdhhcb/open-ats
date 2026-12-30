<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import StaffPicker from '/@/views/recruiting/components/staff-picker.vue';
  import { computed, onScopeDispose, reactive, shallowRef } from 'vue';
  import { message } from 'ant-design-vue';
  import { offerApi } from '/@/api/offer/offer-api';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { requestId } from '/@/utils/recruiting-id-utils';
  import type { Offer, WorkAction, WorkCommand } from '/@/types/offer/offer-types';
  import type { OfferAccess } from '../offer-policy';
  import { actionLabels, beijing, permitted, workCommand, type WorkForm } from '../work-policy';

  const props = defineProps<{ access: OfferAccess; row: Offer; action: WorkAction; current: () => boolean }>();
  const emit = defineEmits<{ close: []; denied: []; refresh: []; list: [] }>();
  const form = reactive<WorkForm>({ evidence: '', employee: '', respondedAt: '', revoked: false });
  const confirmText = { respondOffline: '确认登记', reassign: '确认改派', confirmRelease: '确认释放', confirmArrival: '确认到岗' };
  const retry = shallowRef<WorkCommand>();
  const problem = shallowRef('');
  const sending = shallowRef(false);
  const locked = computed(() => !!retry.value || sending.value);
  let active = true;
  onScopeDispose(() => { active = false; });

  function submit(command: WorkCommand) {
    switch (command.action) {
      case 'respondOffline': return offerApi.respondOffline(command.body);
      case 'confirmRelease': return offerApi.confirmRelease(command.body);
      case 'confirmArrival': return offerApi.confirmArrival(command.body);
      case 'reassign': return offerApi.reassign(command.body);
    }
  }

  async function save() {
    if (sending.value || !props.current()) return;
    if (!hasWebPermission('offer:' + props.action) || !permitted(props.action, props.access, props.row)) return emit('denied');
    const command = retry.value ?? workCommand(props.action, props.access, props.row, form, requestId());
    if (typeof command === 'string') {
      problem.value = command;
      return;
    }
    sending.value = true;
    problem.value = '';
    try {
      const { data } = await submit(command);
      if (!active || !props.current()) return;
      if (data?.offerId !== command.body.offerId || data.occupationId !== command.body.occupationId ||
          data.version !== command.body.expectedVersion + 1) {
        retry.value = command;
        return;
      }
      message.success(actionLabels[command.action] + '成功');
      if (command.action === 'reassign') emit('list');
      else emit('refresh');
    } catch (error) {
      if (!active || !props.current()) return;
      if (!error || typeof error !== 'object' || !('data' in error) || !error.data || typeof error.data !== 'object' ||
          !('code' in error.data) || typeof error.data.code !== 'number') {
        retry.value = command;
      } else if (error.data.code === 30005) emit('denied');
      else {
        message.warning(ui('未完成办理，请核对最新状态和填写内容。'));
        emit('refresh');
      }
    } finally {
      sending.value = false;
    }
  }

  function cancel() {
    if (sending.value) return;
    if (retry.value) emit('refresh');
    else emit('close');
  }
</script>

<template>
  <a-modal open :title="$ui(actionLabels[action])" :confirm-loading="sending" :closable="!sending" :keyboard="!sending"
    :mask-closable="false" :cancel-button-props="{ disabled: sending }" @cancel="cancel" @ok="save"
    :ok-text="$ui(retry ? '按原请求核实' : confirmText[action])" :cancel-text="$ui(retry ? '刷新详情' : '取消')">
    <p>{{ $ui('录用单 #') }}{{ row.offerId }} {{ $ui('· 内容 v') }}{{ row.contentVersion }} {{ $ui('· 占用轮次 #') }}{{ row.occupationId }}</p>
    <p>{{ $ui('应聘 #') }}{{ row.applicationId }} {{ $ui('· 流程 v') }}{{ row.flowVersion }} {{ $ui('· 拟稿访问 #') }}{{ row.visitId }}</p>
    <a-form layout="vertical" :disabled="locked" @submit.prevent>
      <template v-if="action === 'respondOffline'">
        <a-alert v-if="row.withdrawalPending" type="warning" :message="$ui('本人撤回待核实，只能据实登记拒绝，不能接受。')" />
        <a-form-item :label="$ui('本人答复')" required :extra="$ui('请按本人真实意愿登记。提交后不能覆盖，拒绝后仍须核实撤销。')">
          <a-radio-group v-model:value="form.decision">
            <a-radio value="ACCEPT" :disabled="locked || row.withdrawalPending">{{ $ui('接受') }}</a-radio>
            <a-radio value="REJECT">{{ $ui('拒绝') }}</a-radio>
          </a-radio-group>
        </a-form-item>
        <a-form-item :label="$ui('本人答复时间（北京时间）')" required :extra="$ui('格式示例 2026-03-20 09:30:00')">
          <a-input v-model:value="form.respondedAt" :placeholder="$ui('本人答复时间')" :maxlength="19" />
          <a-button type="link" :disabled="locked" @click="form.respondedAt = beijing(Date.now())">{{ $ui('使用当前时间') }}</a-button>
        </a-form-item>
      </template>
      <a-form-item v-else-if="action === 'reassign'" :label="$ui('新经办人')" required :extra="$ui('仅改派本次释放事项，不变更职位负责人。')">
        <StaffPicker v-model:value="form.employee" purpose="release" :company-id="access.companyId" :department-id="row.departmentId" :exclude="row.handlerEmployeeId" />
      </a-form-item>
      <a-form-item v-else-if="action === 'confirmRelease'" :label="$ui('撤销结果')" required :extra="$ui('本次核实将释放原占用名额。')">
        <a-checkbox v-model:checked="form.revoked">{{ $ui('已核实撤销完成') }}</a-checkbox>
      </a-form-item>
      <a-form-item v-else :label="$ui('实际到岗日')" required :extra="$ui('请按核实情况填写。提交后名额将变为已填补。')">
        <a-date-picker v-model:value="form.actualDate" value-format="YYYY-MM-DD" :placeholder="$ui('实际到岗日')" />
      </a-form-item>
      <a-form-item :label="$ui('核验依据')" required :extra="$ui('请填写凭据编号或核实说明，不要输入敏感信息。')">
        <a-textarea v-model:value="form.evidence" :placeholder="$ui('核验依据')" :rows="3" :maxlength="200" show-count />
      </a-form-item>
    </a-form>
    <a-alert v-if="retry" type="warning" show-icon :message="$ui('结果未知，请按原请求核实或刷新详情。若先前未生效，重试可能完成办理。')" />
    <a-alert v-else-if="problem" type="warning" show-icon :message="problem" />
  </a-modal>
</template>
