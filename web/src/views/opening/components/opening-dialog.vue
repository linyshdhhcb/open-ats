<script setup lang="ts">
  import { vFocusError } from '/@/directives/focus-error-directive';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import type { Flow } from '/@/types/application/flow-types';
  import { flowWarning, selectable } from '/@/views/application/flow-policy';
  import FlowSelector from './flow-selector.vue';
  import StaffPicker from '/@/views/recruiting/components/staff-picker.vue';
  import { computed, onScopeDispose, shallowRef, watch } from 'vue';
  import { useUserStore } from '/@/store/auth/user-store';
  import { openingApi } from '/@/api/opening/opening-api';
  import type { ChangePreview, Opening, OpeningCommand, OpeningReceipt } from '/@/types/opening/opening-types';
  import type { RecruitingCompany } from '/@/types/recruiting/assignment-types';
  import { positiveId, requestId } from '/@/utils/recruiting-id-utils';
  import { allowedDepartments, canChooseFlow, canCreateConfidential, commandLabels } from '../opening-policy';

  const props = defineProps<{
    company: RecruitingCompany;
    departments: number[];
    target?: Opening;
    command?: OpeningCommand;
    canSubmit: () => boolean;
  }>();
  const emit = defineEmits<{ saved: [receipt: OpeningReceipt]; close: []; denied: [] }>();
  const user = useUserStore();
  const title = shallowRef('');
  const department = shallowRef<number>(props.departments[0]);
  const flow = shallowRef<Flow>();
  const chooseFlow = computed(() => hasWebPermission('opening:bindFlow') && hasWebPermission('application:flowRead') &&
    canChooseFlow(props.company, user.employeeId, department.value));
  const location = shallowRef('');
  const owner = shallowRef('');
  const count = shallowRef(1);
  const targetDate = shallowRef<string>();
  const reason = shallowRef('');
  const confidential = shallowRef(false);
  const confidentialAllowed = computed(() => canCreateConfidential(props.company, user.employeeId, department.value));
  const transfer = computed(() => props.command === 'reassign');
  const preview = shallowRef<ChangePreview>();
  const needsPreview = computed(() => transfer.value || props.command === 'setConfidentiality');
  const label = computed(() => props.command === 'setConfidentiality'
    ? (props.target?.confidential ? '取消保密' : '设为保密') : props.command ? commandLabels[props.command] : '新建职位');
  const impact = computed(() => {
    switch (props.command) {
      case 'reassign': return '名额负责人将同步更新，原负责人可能无法再查看此职位。';
      case 'setConfidentiality': return props.target?.confidential
        ? '取消保密后，授权范围内的主管可查看此职位。' : '保密后，仅按任务和保密授权开放访问。';
      case 'stopIntake': return '停止接收新投递，在途应聘继续办理。';
      case 'resumeIntake': return '重新接收新投递，发放 Offer 仍须有可用名额。';
    }
  });
  watch(department, () => { flow.value = undefined; confidential.value = false; });
  watch([owner, reason], () => { preview.value = undefined; });
  const options = computed(() => props.departments.map(value => ({ value, label: props.company.departmentNames?.[value] || '部门 ' + value })));
  const problem = shallowRef('');
  const submitting = shallowRef(false);
  const uncertain = shallowRef(false);
  let retry: (() => ReturnType<typeof openingApi.create>) | undefined;
  let disposed = false;
  onScopeDispose(() => { disposed = true; });

  function prepare() {
    const ownerEmployeeId = confidential.value ? user.employeeId : positiveId(owner.value);
    const target = props.target;
    if (target) {
      if (!reason.value.trim()) return '请填写操作原因';
      const change = { openingId: target.openingId, expectedVersion: target.version, reason: reason.value.trim(), requestId: requestId() };
      if (props.command === 'stopIntake') return () => openingApi.stopIntake(change);
      if (props.command === 'resumeIntake') return () => openingApi.resumeIntake(change);
      if (props.command === 'setConfidentiality') {
        const body = { ...change, confidential: !target.confidential };
        return () => openingApi.setConfidentiality(body);
      }
      if (!ownerEmployeeId) return '请选择负责人';
      if (ownerEmployeeId === user.employeeId) return '不能将职位改派给自己';
      if (ownerEmployeeId === target.ownerEmployeeId) return '请指定另一位负责人';
      const body = { ...change, ownerEmployeeId, previousAssignmentId: target.ownerAssignmentId };
      return () => openingApi.reassign(body);
    }

    if (!ownerEmployeeId) return '请选择负责人';
    if (confidential.value && !confidentialAllowed.value) return '无权创建保密职位';
    if (flow.value && (!chooseFlow.value || !selectable(flow.value, props.company.companyId))) return '请核对所选流程';
    if (!title.value.trim() || !location.value.trim()) return '请填写职位名称和工作地';
    if (!props.departments.includes(department.value)) return '请选择获准的部门';
    if (!Number.isInteger(count.value) || count.value < 1 || count.value > 100) return '请填写 1 至 100 的整数名额';
    if (ownerEmployeeId === user.employeeId && !allowedDepartments(props.company, user.employeeId, 'OPENING_READ').includes(department.value)) {
      return '负责本职位需要对应部门的职位查看权';
    }
    const body = {
      companyId: props.company.companyId, departmentId: department.value, title: title.value.trim(),
      flowRevisionId: flow.value?.flowRevisionId, confidential: confidential.value, location: location.value.trim(), ownerEmployeeId, seatCount: count.value,
      targetDate: targetDate.value || undefined, requestId: requestId(),
    };
    return () => openingApi.create(body);
  }

  async function save() {
    if (submitting.value || disposed || !props.canSubmit()) return;
    const send = retry ?? prepare();
    if (typeof send === 'string') {
      problem.value = send;
      return;
    }
    submitting.value = true;
    problem.value = '';
    const checking = props.target && needsPreview.value && !preview.value?.allowed && !retry;
    try {
      if (checking && props.target) {
        const target = props.target;
        const key = { openingId: target.openingId, expectedVersion: target.version };
        const nextOwner = owner.value;
        const nextReason = reason.value;
        const { data } = await openingApi.changePreview(transfer.value
          ? { ...key, ownerEmployeeId: Number(nextOwner), previousAssignmentId: target.ownerAssignmentId }
          : { ...key, confidential: !target.confidential });
        if (!disposed && props.canSubmit() && owner.value === nextOwner && reason.value === nextReason) preview.value = data;
        return;
      }
      const result = await send();
      if (!disposed && props.canSubmit()) emit('saved', result.data);
    } catch (error) {
      if (disposed || !props.canSubmit()) return;
      if (!uncertain.value) preview.value = undefined;
      if (error && typeof error === 'object' && 'data' in error && error.data &&
          typeof error.data === 'object' && 'code' in error.data && typeof error.data.code === 'number') {
        if (error.data.code === 30005) return emit('denied');
        retry = undefined;
        uncertain.value = false;
        preview.value = undefined;
        problem.value = '操作未完成，请核对填写信息。若负责人已变更，请关闭窗口并刷新。';
      } else if (checking) {
        problem.value = '预览失败，请重试。';
      } else {
        retry = send;
        uncertain.value = true;
        problem.value = '提交结果未知，请按原请求重试。关闭后请先核实结果。';
      }
    } finally {
      if (!disposed) submitting.value = false;
    }
  }
</script>

<template>
  <a-modal :open="true" :title="label" :width="530" :mask-closable="false"
    :closable="!submitting" :keyboard="!submitting" :cancel-button-props="{ disabled: submitting }"
    :ok-text="uncertain ? '按原请求重试' : needsPreview && !preview?.allowed ? '预览影响' : target ? '确认' + label : '创建职位'" :confirm-loading="submitting"
    @cancel="!submitting && emit('close')" @ok="save">
    <a-form layout="vertical" :disabled="submitting || uncertain" @submit.prevent>
      <a-alert v-if="target" type="warning" show-icon :message="target.title"
        :description="company.companyName + ' · ' + (company.departmentNames?.[target.departmentId] || $ui('部门 ') + target.departmentId) + $ui(' · 原负责人 #') + target.ownerEmployeeId + '。' + impact" />
      <template v-else>
        <a-form-item :label="$ui('职位名称')" required><a-input v-model:value="title" :maxlength="100" :placeholder="$ui('请输入职位名称')" /></a-form-item>
        <a-form-item :label="company.companyName + $ui(' · 所属部门')" required>
          <a-select v-model:value="department" :options="options" />
        </a-form-item>
        <a-form-item v-if="chooseFlow" :label="$ui('招聘流程')" :extra="$ui('留空使用默认流程 v1')">
          <FlowSelector :key="department" v-model="flow" :company-id="company.companyId" :department-id="department"
            :disabled="submitting || uncertain" @denied="emit('denied')" />
          <a-alert v-if="flow && flow.flowVersion !== 1" type="warning" :message="flowWarning" />
        </a-form-item>
        <a-form-item :label="$ui('工作地')" required><a-input v-model:value="location" :maxlength="100" :placeholder="$ui('城市、办公地点或门店')" /></a-form-item>
      </template>
      <a-form-item v-if="!target && confidentialAllowed" :label="$ui('保密范围')">
        <a-checkbox v-model:checked="confidential">{{ $ui('保密职位，仅限本人负责并按任务授权') }}</a-checkbox>
      </a-form-item>
      <a-form-item v-if="!target || transfer" :label="target ? $ui('新负责人') : $ui('负责人')" required :extra="$ui('负责人须有该部门的职位查看权。')">
        <span v-if="confidential">{{ $ui('本人 #') }}{{ user.employeeId }}</span>
        <StaffPicker v-else v-model:value="owner" :purpose="target ? 'transfer' : 'create'" :company-id="company.companyId"
          :department-id="target?.departmentId ?? department" :exclude="target?.ownerEmployeeId" />
      </a-form-item>
      <a-form-item v-if="target" :label="label + $ui('原因')" required>
        <a-textarea v-model:value="reason" :maxlength="200" :rows="3" show-count />
      </a-form-item>
      <a-row v-else :gutter="16">
        <a-col :span="10">
          <a-form-item :label="$ui('招聘名额')" required>
            <a-input-number v-model:value="count" :min="1" :max="100" :step="1" class="control" />
          </a-form-item>
        </a-col>
        <a-col :span="14">
          <a-form-item :label="$ui('目标到岗日')">
            <a-date-picker v-model:value="targetDate" value-format="YYYY-MM-DD" :placeholder="$ui('可选')" class="control" />
          </a-form-item>
        </a-col>
      </a-row>
    </a-form>
    <a-alert v-if="preview" :type="preview.allowed ? 'info' : 'warning'" show-icon
      :message="preview.allowed ? $ui('预览通过，请确认变更') : $ui('暂时无法变更')"
      :description="preview.allowed ? $ui('变更后负责人 #') + preview.ownerEmployeeId + (preview.confidential ? $ui(' · 保密职位') : $ui(' · 普通职位')) : preview.blockers.join('；')" />
    <a-alert v-if="problem" v-focus-error="problem" role="alert" type="error" show-icon :message="problem" />
  </a-modal>
</template>

<style scoped lang="less">
  .control { width: 100%; }
  .ant-form { margin-top: 20px; }
  .ant-form-item, .ant-alert { margin-bottom: 16px; }
</style>
