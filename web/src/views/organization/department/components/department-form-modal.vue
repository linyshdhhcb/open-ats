<!--
  * 部门表单 弹窗
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <a-modal v-model:open="visible" :title="formState.departmentId ? $ui('编辑部门') : $ui('添加部门')" @ok="handleOk" destroyOnClose>
    <a-form ref="formRef" :model="formState" :rules="rules" layout="vertical">
      <a-form-item :label="$ui('上级部门')" name="parentId" v-if="formState.parentId != 0">
        <DepartmentTreeSelect v-model:value="formState.parentId" :defaultValueFlag="false"
          width="100%" />
      </a-form-item>
      <a-form-item :label="$ui('部门名称')" name="departmentName">
        <a-input v-model:value.trim="formState.departmentName" :placeholder="$ui('请输入部门名称')" />
      </a-form-item>
      <a-form-item :label="$ui('部门负责人')" name="managerId">
        <EmployeeSelect :placeholder="$ui('请选择部门负责人')" width="100%" v-model:value="formState.managerId"
          :leaveFlag="false" />
      </a-form-item>
      <a-form-item :label="$ui('部门排序 （值越大越靠前！）')" name="sort">
        <a-input-number style="width: 100%" v-model:value="formState.sort" :min="0" :placeholder="$ui('请输入部门排序')" />
      </a-form-item>
    </a-form>
  </a-modal>
</template>
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import type { FormInstance } from 'ant-design-vue';
  import type { Department } from '/@/types/organization/department-types';
  import { message } from 'ant-design-vue';
  import { nextTick, reactive, ref } from 'vue';
  import { departmentApi } from '/@/api/organization/department-api';
  import DepartmentTreeSelect from '/@/components/organization/department-tree-select.vue';
  import EmployeeSelect from '/@/components/organization/employee-select.vue';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import { useLoading } from '/@/composables/use-loading';

  const pageLoading = useLoading();

  // ----------------------- 对外暴漏 ---------------------

  defineExpose({
    showModal,
  });

  // ----------------------- modal 的显示与隐藏 ---------------------
  const emits = defineEmits(['refresh']);

  const visible = ref(false);
  function showModal(data?: Partial<Department>) {
    visible.value = true;
    updateFormData(data);
    nextTick(() => {
      // 解决弹窗错误信息显示,没有可忽略
      const domArr = document.getElementsByClassName('ant-modal');
      if (domArr && domArr.length > 0) {
        Array.from(domArr).forEach((item) => {
          if (item.childNodes && item.childNodes.length > 0) {
            Array.from(item.childNodes).forEach((child) => {
              if (child instanceof Element) {
                child.setAttribute('aria-hidden', 'false');
              }
            });
          }
        });
      }
    });
  }
  function closeModal() {
    visible.value = false;
    resetFormData();
  }

  // ----------------------- form 表单操作 ---------------------
  const formRef = ref<FormInstance>();
  const defaultDepartmentForm = {
    departmentId: undefined,
    managerId: undefined, //部门负责人
    departmentName: undefined,
    parentId: undefined,
    sort: 0,
  };

  const formState = reactive<Partial<Department>>({
    ...defaultDepartmentForm,
  });
  // 表单校验规则
  const rules = {
    parentId: [{ required: true, get message() { return ui('上级部门不能为空'); } }],
    departmentName: [
      { required: true, get message() { return ui('部门名称不能为空'); } },
      { max: 50, get message() { return ui('部门名称不能大于20个字符'); }, trigger: 'blur' },
    ],
  };
  // 更新表单数据
  function updateFormData(data?: Partial<Department>) {
    Object.assign(formState, defaultDepartmentForm);
    if (data) {
      Object.assign(formState, data);
    }
    visible.value = true;
  }
  // 重置表单数据
  function resetFormData() {
    Object.assign(formState, defaultDepartmentForm);
  }

  async function handleOk() {
    try {
      if (!formRef.value) return;
      await formRef.value?.validate();
      if (formState.departmentId) {
        updateDepartment();
      } else {
        addDepartment();
      }
    } catch (error) {
      message.error(ui('参数验证错误，请仔细填写表单数据!'));
    }
  }

  // ----------------------- form 表单  ajax 操作 ---------------------
  //添加部门ajax请求
  async function addDepartment() {
    pageLoading.show();
    try {
      await departmentApi.create(formState);
      emits('refresh');
      closeModal();
    } catch (error) {
      errorReporter.captureError(error);
    } finally {
      pageLoading.hide();
    }
  }

  //更新部门ajax请求
  async function updateDepartment() {
    pageLoading.show();
    try {
      if (formState.parentId == formState.departmentId) {
        message.warning(ui('上级菜单不能为自己'));
        return;
      }
      await departmentApi.update(formState);
      emits('refresh');
      closeModal();
    } catch (error) {
      errorReporter.captureError(error);
    } finally {
      pageLoading.hide();
    }
  }
</script>
