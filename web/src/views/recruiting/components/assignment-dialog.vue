<template>
  <a-modal :open="true" :width="mode === 'grant' ? 720 : 520" :body-style="{ maxHeight: '65vh', overflowY: 'auto', paddingInline: '3px' }" :title="titles[mode]" :mask-closable="false" :closable="!saving"
    :keyboard="!saving" :confirm-loading="saving" :cancel-button-props="{ disabled: saving }"
    :ok-button-props="{ danger: revoke, disabled: mode === 'grant' && !options.actions.length }" :ok-text="unknown ? '按原请求重试' : revoke ? '确认撤销' : titles[mode]"
    @cancel="!saving && emit('close')" @ok="save">
    <a-form layout="vertical" :disabled="saving || unknown" class="form" @submit.prevent>
      <a-alert v-if="mode === 'initialize'" type="info" show-icon :message="$ui('请按企业核准名单填写。任命生效后请保留回执。')" />
      <a-alert v-else-if="mode === 'receipt'" type="warning" show-icon :message="$ui('仅用于撤销首位招聘管理员任命，请逐项核对初始化回执。')" />
      <a-alert v-else-if="target" type="warning" show-icon
        :message="$ui('确认撤销 ') + target.employeeName + $ui(' 的招聘分工？')"
        :description="company?.companyName + ' · ' + (target.departmentId == null ? $ui('全公司') : $ui('部门 ') + target.departmentId) + $ui(' · 分工编号 ') + target.assignmentId" />
      <a-alert v-else type="info" show-icon :message="company?.companyName + $ui(' · 新增分工')" :description="$ui('按核准范围授权。操作权限与敏感字段分别设置。')" />

      <template v-if="mode === 'initialize'">
        <a-form-item :label="$ui('公司名称')" required>
          <a-input :value="name" readonly :placeholder="$ui('先填写下方核准引用并加载名单')" />
        </a-form-item>
        <a-form-item :label="$ui('核准部门')" required>
          <a-select mode="multiple" disabled :value="approvedNames" />
        </a-form-item>
      </template>
      <template v-if="!revoke">
        <a-form-item v-if="mode === 'grant'" :label="$ui('招聘角色')" required>
          <a-radio-group v-model:value="roleCode">
            <a-radio value="R04">{{ $ui('招聘 HR') }}</a-radio>
            <a-radio value="R11">{{ $ui('录用审批人') }}</a-radio>
            <a-radio value="R09">{{ $ui('面试官') }}</a-radio>
            <a-radio value="R03">{{ $ui('招聘负责人') }}</a-radio>
          </a-radio-group>
          <div v-if="roleCode === 'R09'" class="role-tip">{{ $ui('仅可指定核准的面试官。兼任招聘 HR 时需单独授予此分工。') }}</div>
          <div v-if="roleCode === 'R03'" class="role-tip">{{ $ui('仅可指定核准的负责人。保密职位与办理权限需分别核验。') }}</div>
        </a-form-item>
        <a-form-item :label="mode === 'initialize' ? $ui('招聘管理员') : $ui('员工')" required>
          <StaffPicker v-if="mode === 'grant'" v-model:value="employee" :purpose="roleCode" :company-id="company?.companyId" @scope="setScope" />
          <a-input v-else readonly :value="adminName" />
        </a-form-item>
        <a-form-item :label="$ui('核准引用编号')" required>
          <a-input v-model:value="reference" :maxlength="64" :placeholder="$ui('企业核准名单的引用编号')" />
          <a-button v-if="mode === 'initialize'" :loading="lookup" @click="loadApproval">{{ $ui('加载核准名单') }}</a-button>
        </a-form-item>
      </template>

      <template v-if="mode === 'grant'">
        <a-form-item :label="$ui('授权范围')" required>
          <a-select v-model:value="department" :placeholder="$ui('选择全公司或指定部门')">
            <a-select-option value="all">{{ $ui('全公司') }}</a-select-option>
            <a-select-option v-for="id in company?.departmentIds" :key="id" :value="id">{{ company?.departmentNames?.[id] || $ui("部门 ") + id }}</a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item :label="$ui('操作权限')" required>
          <span v-if="!scope" class="role-tip">{{ $ui('需先加载该角色的核准名单。') }}</span>
          <a-alert v-else-if="!options.actions.length" type="warning" :message="$ui('当前角色没有获准操作，请核对公司核准范围。')" />
          <template v-else>
            <div class="role-tip" aria-live="polite">{{ $ui('已选') }} {{ actions.length }} / {{ options.actions.length }} {{ $ui('项 · 仅显示本角色获准操作') }}</div>
            <a-checkbox-group v-model:value="actions" class="actions">
              <fieldset v-for="group in options.sections" :key="group.title">
                <legend>{{ group.title }}</legend>
                <div class="action-grid">
                  <a-checkbox v-for="code in group.codes" :key="code" :value="code"
                    :disabled="saving || unknown || code === 'INTERVIEW_RESULT'">{{ $ui(actionLabels[code]) }}</a-checkbox>
                </div>
              </fieldset>
            </a-checkbox-group>
          </template>
        </a-form-item>
        <a-form-item v-if="fieldOptions.length" :label="$ui('敏感字段')">
          <a-checkbox-group v-model:value="fields" :options="fieldOptions" />
        </a-form-item>
        <a-form-item :label="$ui('截止时间（本地时间）')">
          <a-date-picker v-model:value="expiry" show-time style="width: 100%" :placeholder="$ui('留空表示不设截止时间')" />
        </a-form-item>
      </template>

      <template v-if="mode === 'receipt'">
        <a-form-item :label="$ui('公司编号')" required><a-input v-model:value="companyNumber" inputmode="numeric" /></a-form-item>
        <a-form-item :label="$ui('分工编号')" required><a-input v-model:value="assignmentNumber" inputmode="numeric" /></a-form-item>
        <a-form-item :label="$ui('分工版本')" required><a-input v-model:value="version" inputmode="numeric" /></a-form-item>
      </template>
      <a-form-item v-if="revoke" :label="$ui('撤销原因')" required>
        <a-textarea v-model:value="reason" :maxlength="200" :rows="3" show-count :placeholder="$ui('填写核准的撤销原因')" />
      </a-form-item>
    </a-form>
    <a-alert v-if="problem" v-focus-error="problem" type="error" show-icon :message="problem" role="alert" />
  </a-modal>
</template>

<script setup lang="ts">
  import { vFocusError } from '/@/directives/focus-error-directive';
  import StaffPicker from '/@/views/recruiting/components/staff-picker.vue';
  import { computed, onScopeDispose, ref, shallowRef, watch } from 'vue';
  import type { Dayjs } from 'dayjs';
  import type { Assignment, AssignmentReceipt, GrantRole, GrantScope, RecruitingAction, RecruitingCompany, RecruitingField } from '/@/types/recruiting/assignment-types';
  import { useUserStore } from '/@/store/auth/user-store';
  import { assignmentApi } from '/@/api/recruiting/assignment-api';
  import { positiveId, requestId, departmentIds } from '/@/utils/recruiting-id-utils';
  import { actionLabels, fieldLabels, grantOptions, validateGrant } from '../assignment-policy';

  const titles = { initialize: '初始化公司', grant: '新增分工', receipt: '撤销管理员任命', revoke: '撤销招聘分工' };
  const props = defineProps<{
    mode: keyof typeof titles;
    company?: RecruitingCompany;
    target?: Assignment;
    receipt: AssignmentReceipt | null;
    canSubmit: () => boolean;
  }>();
  const emit = defineEmits<{ close: []; saved: [result: AssignmentReceipt]; denied: [] }>();
  const user = useUserStore();
  const revoke = props.mode === 'receipt' || props.mode === 'revoke';
  const roleCode = shallowRef<GrantRole>('R04');
  const scope = shallowRef<GrantScope>();
  const options = computed(() => grantOptions(roleCode.value, scope.value));
  const fieldOptions = computed(() => options.value.fields.map(value => ({ value, label: fieldLabels[value] })));
  const name = ref('');
  const departments = ref('');
  const employee = ref('');
  const reference = ref('');
  const approvedNames = ref<string[]>([]);
  const adminName = ref('');
  const lookup = ref(false);
  watch(reference, () => {
    if (props.mode !== 'initialize') return;
    employee.value = name.value = departments.value = adminName.value = '';
    approvedNames.value = [];
  });
  async function loadApproval() {
    const approvalRef = reference.value.trim();
    if (!approvalRef || lookup.value) return;
    employee.value = name.value = departments.value = adminName.value = '';
    approvedNames.value = [];
    lookup.value = true;
    problem.value = '';
    try {
      const { data } = await assignmentApi.choices({ purpose: 'initialize', approvalRef });
      if (reference.value.trim() !== approvalRef) return;
      if (!data.people.length || !data.companyName) throw new Error();
      name.value = data.companyName;
      departments.value = Object.keys(data.departments).join(',');
      approvedNames.value = Object.values(data.departments);
      employee.value = String(data.people[0].id);
      adminName.value = data.people[0].name;
    } catch {
      problem.value = '核准名单不可用，请核对引用编号';
    } finally {
      lookup.value = false;
    }
  }
  const actions = ref<RecruitingAction[]>([]);
  const fields = ref<RecruitingField[]>([]);
  function setScope(value?: GrantScope) {
    scope.value = value;
    actions.value = roleCode.value === 'R09' && options.value.actions.includes('INTERVIEW_RESULT') ? ['INTERVIEW_RESULT'] : [];
    fields.value = [];
    if (roleCode.value === 'R11') {
      actions.value = [...options.value.actions];
      fields.value = [...options.value.fields];
    }
  }
  watch(roleCode, () => {
    setScope();
    employee.value = '';
    department.value = undefined;
    problem.value = '';
  }, { flush: 'sync' });
  const department = ref<number | 'all'>();
  const expiry = ref<Dayjs>();
  const companyNumber = ref(String(props.receipt?.companyId ?? ''));
  const assignmentNumber = ref(String(props.receipt?.assignmentId ?? ''));
  const version = ref(String(props.receipt?.version ?? ''));
  const reason = ref('');
  const saving = ref(false);
  const unknown = ref(false);
  const problem = ref('');
  let disposed = false;
  onScopeDispose(() => { disposed = true; });

  // Keep an immutable snapshot while delivery is uncertain. A retry cannot pick up edited form values.
  let send: (() => ReturnType<typeof assignmentApi.grant>) | undefined;
  function prepare() {
    const id = requestId();
    if (revoke) {
      const companyId = props.target?.companyId ?? positiveId(companyNumber.value);
      const assignmentId = props.target?.assignmentId ?? positiveId(assignmentNumber.value);
      const expectedVersion = props.target?.version ?? positiveId(version.value);
      if (!companyId || !assignmentId || !expectedVersion) return '请核对公司编号、分工编号和版本，均须为正整数';
      if (!reason.value.trim()) return '请填写撤销原因';
      const data = { requestId: id, companyId, assignmentId, expectedVersion, reason: reason.value.trim() };
      return () => assignmentApi.revoke(data);
    }
    const employeeId = positiveId(employee.value);
    const approvalRef = reference.value.trim();
    if (!employeeId) return '请从核准名单选择员工';
    if (employeeId === user.employeeId) return '不能给自己追加招聘权限';
    if (!approvalRef) return '请填写核准引用编号';
    if (props.mode === 'initialize') {
      const companyName = name.value.trim();
      const ids = departmentIds(departments.value);
      if (!companyName || !ids.length) return '请核对公司名称和部门编号';
      if (ids.length > 500) return '最多可绑定 500 个部门';
      const data = { requestId: id, approvalRef, companyName, departmentIds: ids, adminEmployeeId: employeeId };
      return () => assignmentApi.initialize(data);
    }
    if (!props.company || department.value == null) return '请选择授权范围';
    if (department.value !== 'all' && !props.company.departmentIds.includes(department.value)) return '请重新选择有效的授权范围';
    const invalid = validateGrant(roleCode.value, scope.value, actions.value, fields.value);
    if (invalid) return invalid;
    if (expiry.value && (!expiry.value.isValid() || expiry.value.valueOf() <= Date.now())) return '截止时间须晚于当前时间';
    const data = {
      requestId: id, approvalRef, employeeId, roleCode: roleCode.value, companyId: props.company.companyId,
      departmentId: department.value === 'all' ? null : department.value,
      actions: [...actions.value], fields: [...fields.value], validUntil: expiry.value?.toISOString() ?? null,
    };
    return () => assignmentApi.grant(data);
  }

  async function save() {
    if (disposed || saving.value || !props.canSubmit()) return;
    const operation = send ?? prepare();
    if (typeof operation === 'string') {
      problem.value = operation;
      return;
    }
    saving.value = true;
    problem.value = '';
    try {
      const result = await operation();
      if (!disposed && props.canSubmit()) emit('saved', result.data);
    } catch (error) {
      if (disposed || !props.canSubmit()) return;
      // The shared HTTP client rejects known business errors with the response object.
      if (error && typeof error === 'object' && 'data' in error && error.data &&
          typeof error.data === 'object' && 'code' in error.data && typeof error.data.code === 'number') {
        if (error.data.code === 30005) {
          emit('denied');
          return;
        }
        send = undefined;
        unknown.value = false;
        problem.value = '操作未完成。请核对核准信息，或关闭弹窗后刷新分工。';
      } else {
        send = operation;
        unknown.value = true;
        problem.value = '结果尚未确认。请使用原请求重试，关闭后请先核实结果再操作。';
      }
    } finally {
      if (!disposed) saving.value = false;
    }
  }
</script>

<style scoped lang="less">
  .actions { display: block; width: 100%; }
  .actions fieldset { margin: 10px 0 0; padding: 0; min-width: 0; border: 0; }
  .actions legend { margin: 0 0 4px; font-size: 13px; font-weight: 600; color: inherit; border: 0; }
  .action-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(148px, 1fr)); gap: 6px 10px; }
  .action-grid :deep(.ant-checkbox-wrapper) { margin-inline-start: 0; }
  .role-tip { margin-top: 6px; font-size: 12px; opacity: .75; }
  .form { margin: 16px 0; }
  .form :deep(.ant-alert) { margin-bottom: 18px; }
  .form :deep(.ant-form-item) { margin-bottom: 16px; }
</style>
