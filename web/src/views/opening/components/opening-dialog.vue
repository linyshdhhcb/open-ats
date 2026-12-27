<script setup lang="ts">
  import StaffPicker from '/@/views/recruiting/components/staff-picker.vue';
  import { computed, onScopeDispose, shallowRef } from 'vue';
  import { useUserStore } from '/@/store/auth/user-store';
  import { openingApi } from '/@/api/opening/opening-api';
  import type { Opening, OpeningReceipt } from '/@/types/opening/opening-types';
  import type { RecruitingCompany } from '/@/types/recruiting/assignment-types';
  import { positiveId, requestId } from '/@/utils/recruiting-id-utils';
  import { allowedDepartments } from '../opening-policy';

  const props = defineProps<{
    company: RecruitingCompany;
    departments: number[];
    target?: Opening;
    canSubmit: () => boolean;
  }>();
  const emit = defineEmits<{ saved: [receipt: OpeningReceipt]; close: []; denied: [] }>();
  const user = useUserStore();
  const title = shallowRef('');
  const department = shallowRef<number>(props.departments[0]);
  const location = shallowRef('');
  const owner = shallowRef('');
  const count = shallowRef(1);
  const targetDate = shallowRef<string>();
  const reason = shallowRef('');
  const options = computed(() => props.departments.map(value => ({ value, label: props.company.departmentNames?.[value] || '部门 ' + value })));
  const problem = shallowRef('');
  const submitting = shallowRef(false);
  const uncertain = shallowRef(false);
  let retry: (() => ReturnType<typeof openingApi.create>) | undefined;
  let disposed = false;
  onScopeDispose(() => { disposed = true; });

  function prepare() {
    const ownerEmployeeId = positiveId(owner.value);
    if (!ownerEmployeeId) return '请填写有效的负责人';
    const target = props.target;
    if (target) {
      if (ownerEmployeeId === user.employeeId) return '不能将职位改派给自己';
      if (ownerEmployeeId === target.ownerEmployeeId) return '请指定另一位负责人';
      if (!reason.value.trim()) return '请填写改派原因';
      const body = {
        openingId: target.openingId, ownerEmployeeId, previousAssignmentId: target.ownerAssignmentId,
        expectedVersion: target.version, reason: reason.value.trim(), requestId: requestId(),
      };
      return () => openingApi.reassign(body);
    }

    if (!title.value.trim() || !location.value.trim()) return '请填写职位名称和工作地';
    if (!props.departments.includes(department.value)) return '请选择获准的部门';
    if (!Number.isInteger(count.value) || count.value < 1 || count.value > 100) return '请填写 1 至 100 的整数名额';
    if (ownerEmployeeId === user.employeeId && !allowedDepartments(props.company, user.employeeId, 'OPENING_READ').includes(department.value)) {
      return '负责本职位需要对应部门的职位查看权';
    }
    const body = {
      companyId: props.company.companyId, departmentId: department.value, title: title.value.trim(),
      location: location.value.trim(), ownerEmployeeId, seatCount: count.value,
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
    try {
      const result = await send();
      if (!disposed && props.canSubmit()) emit('saved', result.data);
    } catch (error) {
      if (disposed || !props.canSubmit()) return;
      if (error && typeof error === 'object' && 'data' in error && error.data &&
          typeof error.data === 'object' && 'code' in error.data && typeof error.data.code === 'number') {
        if (error.data.code === 30005) return emit('denied');
        retry = undefined;
        uncertain.value = false;
        problem.value = '操作未完成，请核对填写信息。若负责人已变更，请关闭窗口并刷新。';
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
  <a-modal :open="true" :title="target ? '改派负责人' : '新建职位'" :width="530" :mask-closable="false"
    :closable="!submitting" :keyboard="!submitting" :cancel-button-props="{ disabled: submitting }"
    :ok-text="uncertain ? '按原请求重试' : target ? '确认改派' : '创建职位'" :confirm-loading="submitting"
    @cancel="!submitting && emit('close')" @ok="save">
    <a-form layout="vertical" :disabled="submitting || uncertain" @submit.prevent>
      <a-alert v-if="target" type="warning" show-icon :message="target.title"
        :description="company.companyName + ' · ' + (company.departmentNames?.[target.departmentId] || '部门 ' + target.departmentId) + ' · 原负责人 #' + target.ownerEmployeeId + '。改派将同步更新名额负责人。'" />
      <template v-else>
        <a-form-item label="职位名称" required><a-input v-model:value="title" :maxlength="100" placeholder="请输入职位名称" /></a-form-item>
        <a-form-item :label="company.companyName + ' · 所属部门'" required>
          <a-select v-model:value="department" :options="options" />
        </a-form-item>
        <a-form-item label="工作地" required><a-input v-model:value="location" :maxlength="100" placeholder="城市、办公地点或门店" /></a-form-item>
      </template>
      <a-form-item :label="target ? '新负责人' : '负责人'" required extra="负责人须有该部门的职位查看权。">
        <StaffPicker v-model:value="owner" :purpose="target ? 'transfer' : 'create'" :company-id="company.companyId"
          :department-id="target?.departmentId ?? department" :exclude="target?.ownerEmployeeId" />
      </a-form-item>
      <a-form-item v-if="target" label="改派原因" required>
        <a-textarea v-model:value="reason" :maxlength="200" :rows="3" show-count />
      </a-form-item>
      <a-row v-else :gutter="16">
        <a-col :span="10">
          <a-form-item label="招聘名额" required>
            <a-input-number v-model:value="count" :min="1" :max="100" :step="1" class="control" />
          </a-form-item>
        </a-col>
        <a-col :span="14">
          <a-form-item label="目标到岗日">
            <a-date-picker v-model:value="targetDate" value-format="YYYY-MM-DD" placeholder="可选" class="control" />
          </a-form-item>
        </a-col>
      </a-row>
    </a-form>
    <a-alert v-if="problem" role="alert" type="error" show-icon :message="problem" />
  </a-modal>
</template>

<style scoped lang="less">
  .control { width: 100%; }
  .ant-form { margin-top: 20px; }
  .ant-form-item, .ant-alert { margin-bottom: 16px; }
</style>
