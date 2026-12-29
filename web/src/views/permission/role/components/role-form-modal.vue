<!--
  * 角色 表单
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
  *
-->
<template>
  <a-modal :title="form.roleId ? $ui('编辑角色') : $ui('添加角色')" :width="600" :open="modalVisible" @cancel="onClose" :footer="null">
    <a-form ref="formRef" :model="form" :rules="rules" :labelCol="{ span: 4 }">
      <a-form-item :label="$ui('角色名称')" name="roleName">
        <a-input style="width: 100%" :placeholder="$ui('请输入角色名称')" v-model:value="form.roleName" />
      </a-form-item>
      <a-form-item :label="$ui('角色编码')" name="roleCode">
        <a-input style="width: 100%" :placeholder="$ui('请输入角色编码')" v-model:value="form.roleCode" />
      </a-form-item>
      <a-form-item :label="$ui('角色备注')">
        <a-input style="width: 100%" :placeholder="$ui('请输入角色备注')" v-model:value="form.remark" />
      </a-form-item>
    </a-form>

    <div class="footer">
      <a-button style="margin-right: 8px" @click="onClose">{{ $ui('取消') }}</a-button>
      <a-button type="primary" :disabled="!canSubmit" @click="submitForm">{{ $ui('提交') }}</a-button>
    </div>
  </a-modal>
</template>

<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import type { FormInstance } from 'ant-design-vue';
  import type { Role } from '/@/types/permission/role-types';
  import { message } from 'ant-design-vue';
  import { computed, onScopeDispose, reactive, ref, watch } from 'vue';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { roleApi } from '/@/api/permission/role-api';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import { useLoading } from '/@/composables/use-loading';

  const pageLoading = useLoading();
  // ----------------------- 以下是字段定义 emits props ---------------------
  let emits = defineEmits(['refresh']);

  defineExpose({
    showModal,
  });

  // ----------------------- modal 显示与隐藏 ---------------------
  const modalVisible = ref(false);

  function showModal(role?: Role) {
    Object.assign(form, formDefault);
    if (role) {
      Object.assign(form, role);
    }
    modalVisible.value = true;
  }

  function onClose() {
    Object.assign(form, formDefault);
    modalVisible.value = false;
  }

  // ----------------------- 表单 ---------------------

  const formRef = ref<FormInstance>();

  const formDefault: Partial<Role> = {
    roleId: undefined,
    remark: undefined,
    roleCode: undefined,
    roleName: undefined,
  };

  const form = reactive({ ...formDefault });
  const canSubmit = computed(() => modalVisible.value && hasWebPermission('system:role:query') &&
    hasWebPermission(form.roleId ? 'system:role:update' : 'system:role:add'));
  watch(canSubmit, (allowed) => { if (!allowed) onClose(); });
  onScopeDispose(() => { modalVisible.value = false; });

  // 表单规则
  const rules = {
    roleName: [{ required: true, get message() { return ui('请输入角色名称'); } }],
    roleCode: [{ required: true, get message() { return ui('请输入角色编码'); } }],
  };

  // 提交表单
  async function submitForm() {
    if (!canSubmit.value) return;
    formRef.value
      ?.validate()
      .then(async () => {
        if (!canSubmit.value) return;
        pageLoading.show();
        try {
          if (form.roleId) {
            await roleApi.update(form);
          } else {
            await roleApi.create(form);
          }
          message.info(`${form.roleId ? '编辑' : '添加'}成功`);
          emits('refresh');
          onClose();
        } catch (e) {
          errorReporter.captureError(e);
        } finally {
          pageLoading.hide();
        }
      })
      .catch(() => {
        message.error(ui('参数验证错误，请仔细填写表单数据!'));
      });
  }
</script>

<style scoped lang="less">
  .footer {
    width: 100%;
    border-top: 1px solid #e9e9e9;
    padding: 10px 16px;
    background: #fff;
    text-align: right;
    z-index: 1;
  }
</style>
