<!--
  *  员工 表单 弹窗
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <a-drawer
    :title="form.employeeId ? $ui('编辑') : $ui('添加')"
    :width="600"
    :open="visible"
    :body-style="{ paddingBottom: '80px' }"
    @close="onClose"
    destroyOnClose
  >
    <a-alert :message="$ui('超管需要直接在数据库表 t_employee修改哦')" type="error" closable />
    <br />
    <a-form ref="formRef" :model="form" :rules="rules" layout="vertical">
      <a-form-item :label="$ui('姓名')" name="actualName">
        <a-input v-model:value.trim="form.actualName" :placeholder="$ui('请输入姓名')" />
      </a-form-item>
      <a-form-item :label="$ui('手机号')" name="phone">
        <a-input v-model:value.trim="form.phone" :placeholder="$ui('请输入手机号')" />
      </a-form-item>
      <a-form-item :label="$ui('部门')" name="departmentId">
        <DepartmentTreeSelect width="100%" :init="false" v-model:value="form.departmentId" />
      </a-form-item>
      <a-form-item :label="$ui('登录名')" name="loginName">
        <a-input v-model:value.trim="form.loginName" :placeholder="$ui('请输入登录名')" />
        <p class="hint">{{ $ui('初始密码默认为：随机') }}</p>
      </a-form-item>
      <a-form-item :label="$ui('邮箱')" name="email">
        <a-input v-model:value.trim="form.email" :placeholder="$ui('请输入邮箱')" />
      </a-form-item>
      <a-form-item :label="$ui('性别')" name="gender">
        <enum-select style="width: 100%" v-model:value="form.gender" :placeholder="$ui('请选择性别')" enum-name="GENDER_ENUM" />
      </a-form-item>
      <a-form-item :label="$ui('状态')" name="disabledFlag">
        <a-select v-model:value="form.disabledFlag" :placeholder="$ui('请选择状态')">
          <a-select-option :value="0">{{ $ui('启用') }}</a-select-option>
          <a-select-option :value="1">{{ $ui('禁用') }}</a-select-option>
        </a-select>
      </a-form-item>
      <a-form-item :label="$ui('职务')" name="positionId">
        <PositionSelect v-model:value="form.positionId" :placeholder="$ui('请选择职务')" />
      </a-form-item>

      <a-form-item v-if="showRoles" :label="$ui('角色')">
        <a-select
          v-model:value="selectedRoleIds"
          mode="multiple"
          :options="roleOptions"
          optionFilterProp="label"
          :loading="loadingRoles"
          :disabled="!canAddRole && !canRemoveRole"
          :placeholder="$ui('暂不分配角色')"
        />
        <span v-if="roleLoadFailed">{{ $ui('可分配角色加载失败，仍可保存员工资料。') }}</span>
        <span v-else-if="form.disabledFlag || initiallyDisabled">{{ $ui('禁用员工不能新增角色，请先启用并保存。') }}</span>
      </a-form-item>
    </a-form>
    <div class="footer">
      <a-button style="margin-right: 8px" @click="onClose">{{ $ui('取消') }}</a-button>
      <a-button type="primary" style="margin-right: 8px" @click="onSubmit(false)">{{ $ui('保存') }}</a-button>
      <a-button v-if="!form.employeeId" type="primary" @click="onSubmit(true)">{{ $ui('保存并继续添加') }}</a-button>
    </div>
  </a-drawer>
</template>
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import type { FormInstance } from 'ant-design-vue';
  import type { Employee, EmployeeForm, EmployeeRoleOption } from '/@/types/organization/employee-types';
  import { message } from 'ant-design-vue';
  import { computed, reactive, ref, shallowRef, watch } from 'vue';
  import { employeeApi } from '/@/api/organization/employee-api';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { useUserStore } from '/@/store/auth/user-store';
  import { employeeRoles, roleChanges } from './employee-role-selection';
  import DepartmentTreeSelect from '/@/components/organization/department-tree-select.vue';
  import EnumSelect from '/@/components/common/enum-select.vue';
  import PositionSelect from '/@/components/organization/position-select.vue';
  import { GENDER_ENUM } from '/@/constants/common-constants';
  import { regular } from '/@/constants/validation-constants';
  import { useLoading } from '/@/composables/use-loading';
  import { errorReporter } from '/@/utils/error-reporting-utils';

  const pageLoading = useLoading();
  // ----------------------- 以下是字段定义 emits props ---------------------
  // emit
  const emit = defineEmits(['refresh', 'show-account']);

  // ----------------------- 显示/隐藏 ---------------------

  const visible = ref(false); // 是否展示抽屉
  // 隐藏
  function onClose() {
    visible.value = false;
    reset();
  }
  // 显示
  function showDrawer(row?: Employee, departmentId?: number) {
    Object.assign(form, formDefault);
    if (row) {
      const { employeeId, actualName, departmentId, gender, loginName, phone, positionId, email, remark } = row;
      Object.assign(form, { employeeId, actualName, departmentId, gender, loginName, phone, positionId, email, remark, disabledFlag: Number(row.disabledFlag) });
    } else {
      form.departmentId = departmentId;
    }
    initiallyDisabled.value = !!row?.disabledFlag;
    initialRoles.value = employeeRoles(row, canReadRoles.value);
    selectedRoleIds.value = initialRoles.value?.map((role) => role.roleId) ?? [];
    visible.value = true;
  }

  // ----------------------- 表单显示 ---------------------

  const formRef = ref<FormInstance>(); // 组件ref
  const formDefault = {
    employeeId: undefined,
    actualName: undefined,
    departmentId: undefined,
    disabledFlag: 0,
    leaveFlag: 0,
    gender: GENDER_ENUM.MAN.value,
    loginName: undefined,
    phone: undefined,
    remark: undefined,
    positionId: undefined,
    email: undefined,
  };

  const form = reactive<Partial<EmployeeForm>>({ ...formDefault });
  const user = useUserStore();
  const initiallyDisabled = shallowRef(false);
  const initialRoles = shallowRef<EmployeeRoleOption[]>();
  const assignable = shallowRef<EmployeeRoleOption[]>([]);
  const selectedRoleIds = ref<number[]>([]);
  const canReadRoles = computed(() => hasWebPermission('system:employee:role:query'));
  const showRoles = computed(() => form.employeeId
    ? canReadRoles.value && initialRoles.value !== undefined
    : hasWebPermission('system:role:employee:add'));
  const canAddRole = computed(() => showRoles.value && !form.disabledFlag && !initiallyDisabled.value
    && form.employeeId !== user.employeeId && hasWebPermission('system:role:employee:add'));
  const canRemoveRole = computed(() => !!form.employeeId && showRoles.value && hasWebPermission('system:role:employee:delete'));
  const roleOptions = computed(() => {
    const current = initialRoles.value ?? [];
    const assigned = new Set(current.map((role) => role.roleId));
    const additions = canAddRole.value ? assignable.value.filter((role) => !assigned.has(role.roleId)) : [];
    return [
      ...current.map((role) => ({ value: role.roleId, label: role.roleName || '未命名角色', disabled: !canRemoveRole.value || !role.roleName })),
      ...additions.map((role) => ({ value: role.roleId, label: role.roleName })),
    ];
  });
  const loadingRoles = shallowRef(false);
  const roleLoadFailed = shallowRef(false);
  watch([visible, canAddRole, () => form.employeeId], async ([open, allowed], _, onCleanup) => {
    assignable.value = [];
    roleLoadFailed.value = false;
    loadingRoles.value = false;
    if (!open) return;
    if (!allowed) {
      const current = new Set(initialRoles.value?.map((role) => role.roleId));
      selectedRoleIds.value = selectedRoleIds.value.filter((id) => current.has(id));
      return;
    }
    let active = true;
    onCleanup(() => { active = false; });
    loadingRoles.value = true;
    try {
      const result = await employeeApi.getAssignableRoles();
      if (active) assignable.value = result.data;
    } catch (error) {
      if (active) {
        roleLoadFailed.value = true;
        errorReporter.captureError(error);
      }
    } finally {
      if (active) loadingRoles.value = false;
    }
  });

  function reset() {
    formRef.value?.resetFields();
    Object.assign(form, formDefault);
    selectedRoleIds.value = [];
    initialRoles.value = [];
    initiallyDisabled.value = false;
  }

  function employeePayload() {
    return { ...form, ...roleChanges({
      initial: initialRoles.value,
      assignable: assignable.value,
      selected: selectedRoleIds.value,
      canAdd: canAddRole.value,
      canRemove: canRemoveRole.value,
    }) };
  }

  // ----------------------- 表单提交 ---------------------
  // 表单规则
  const rules = {
    actualName: [
      { required: true, get message() { return ui('姓名不能为空'); } },
      { max: 30, get message() { return ui('姓名不能大于30个字符'); }, trigger: 'blur' },
    ],
    phone: [
      { required: true, get message() { return ui('手机号不能为空'); } },
      { pattern: regular.phone, get message() { return ui('请输入正确的手机号码'); }, trigger: 'blur' },
    ],
    loginName: [
      { required: true, get message() { return ui('登录账号不能为空'); } },
      { max: 30, get message() { return ui('登录账号不能大于30个字符'); }, trigger: 'blur' },
    ],
    gender: [{ required: true, get message() { return ui('性别不能为空'); } }],
    departmentId: [{ required: true, get message() { return ui('部门不能为空'); } }],
    disabledFlag: [{ required: true, get message() { return ui('状态不能为空'); } }],
    leaveFlag: [{ required: true, get message() { return ui('在职状态不能为空'); } }],
    email: [{ required: true, get message() { return ui('请输入邮箱'); } }],
  };

  // 校验表单
  function validateForm(formRef: FormInstance) {
    return new Promise((resolve) => {
      formRef
        .validate()
        .then(() => {
          resolve(true);
        })
        .catch(() => {
          resolve(false);
        });
    });
  }

  // 提交数据
  async function onSubmit(keepAdding = false) {
    if (!formRef.value) return;
    const validateFormRes = await validateForm(formRef.value);
    if (!validateFormRes) {
      message.error(ui('参数验证错误，请仔细填写表单数据!'));
      return;
    }
    pageLoading.show();
    if (form.employeeId) {
      await updateEmployee(keepAdding);
    } else {
      await addEmployee(keepAdding);
    }
  }

  async function addEmployee(keepAdding: boolean) {
    try {
      let { data } = await employeeApi.create(employeePayload());
      message.success(ui('添加成功'));
      emit('show-account', form.loginName, data);
      if (keepAdding) {
        reset();
      } else {
        onClose();
      }
      emit('refresh');
    } catch (error) {
      errorReporter.captureError(error);
    } finally {
      pageLoading.hide();
    }
  }
  async function updateEmployee(keepAdding: boolean) {
    try {
      await employeeApi.update(employeePayload());
      message.success(ui('更新成功'));
      if (keepAdding) {
        reset();
      } else {
        onClose();
      }
      emit('refresh');
    } catch (error) {
      errorReporter.captureError(error);
    } finally {
      pageLoading.hide();
    }
  }

  // ----------------------- 以下是暴露的方法内容 ----------------------------
  defineExpose({
    showDrawer,
  });
</script>
<style scoped lang="less">
  .footer {
    position: absolute;
    right: 0;
    bottom: 0;
    width: 100%;
    border-top: 1px solid #e9e9e9;
    padding: 10px 16px;
    background: #fff;
    text-align: right;
    z-index: 1;
  }
  .hint {
    margin-top: 5px;
    color: #bfbfbf;
  }
</style>
