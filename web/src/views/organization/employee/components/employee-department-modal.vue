<!--
  * 部门 员工 弹窗
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <a-modal v-model:open="visible" :title="$ui('调整部门')" :footer="null" destroyOnClose>
    <DepartmentTree ref="departmentTree" :height="400" />
    <div class="footer">
      <a-button style="margin-right: 8px" @click="closeModal">{{ $ui('取消') }}</a-button>
      <a-button type="primary" @click="handleOk">{{ $ui('提交') }}</a-button>
    </div>
  </a-modal>
</template>
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import { message } from 'ant-design-vue';
  import isEmpty from 'lodash/isEmpty.js';
  import { ref } from 'vue';
  import DepartmentTree from './department-tree.vue';
  import { employeeApi } from '/@/api/organization/employee-api';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import { useLoading } from '/@/composables/use-loading';

  const pageLoading = useLoading();

  // ----------------------- 以下是字段定义 emits props ---------------------

  const emit = defineEmits(['refresh']);

  // ----------------------- 显示/隐藏 ------------------------

  const departmentTree = ref<InstanceType<typeof DepartmentTree>>();
  const visible = ref(false);
  const employeeIdList = ref<number[]>([]);

  //显示
  async function showModal(selectEmployeeId: number[]) {
    employeeIdList.value = selectEmployeeId;
    visible.value = true;
  }

  //隐藏
  function closeModal() {
    visible.value = false;
  }

  // ----------------------- form操作 ---------------------------------
  async function handleOk() {
    pageLoading.show();
    try {
      if (isEmpty(employeeIdList.value)) {
        message.warning(ui('请选择要调整的员工'));
        return;
      }
      if (!departmentTree.value || !departmentTree.value.selectedKeys.length) {
        message.warning(ui('请选择要调整的部门'));
        return;
      }
      let departmentId = departmentTree.value.selectedKeys[0];
      let params = {
        employeeIdList: employeeIdList.value,
        departmentId: departmentId,
      };
      await employeeApi.batchUpdateDepartment(params);
      message.success(ui('操作成功'));
      emit('refresh');
      closeModal();
    } catch (error) {
      errorReporter.captureError(error);
    } finally {
      pageLoading.hide();
    }
  }

  // ----------------------- 以下是暴露的方法内容 ----------------------------
  defineExpose({
    showModal,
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
</style>
