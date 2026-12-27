<!--
  * 角色 员工 列表
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
  *
-->
<template>
  <div>
    <div class="header">
      <div>
        关键字：
        <a-input style="width: 250px" v-model:value="queryForm.keywords" placeholder="姓名/手机号/登录账号" />
        <a-button class="button-style" v-if="selectRoleId" type="primary" @click="onSearch">搜索</a-button>
        <a-button class="button-style" v-if="selectRoleId" type="default" @click="resetQueryRoleEmployee">重置</a-button>
      </div>

      <div>
        <a-button class="button-style" v-if="selectRoleId" type="primary" @click="addRoleEmployee" v-privilege="'system:role:employee:add'"
          >添加员工</a-button
        >
        <a-button
          class="button-style"
          v-if="selectRoleId"
          type="primary"
          danger
          @click="batchDelete"
          v-privilege="'system:role:employee:batch:delete'"
          >批量移除</a-button
        >
      </div>
    </div>

    <a-table
      :loading="tableLoading"
      :dataSource="tableData"
      :columns="columns"
      :pagination="false"
      :scroll="{ y: 400 }"
      rowKey="employeeId"
      :row-selection="{ selectedRowKeys: selectedRowKeyList, onChange: onSelectChange }"
      size="small"
      bordered
    >
      <template #bodyCell="{ text, record, column }">
        <template v-if="column.dataIndex === 'disabledFlag'">
          <a-tag :color="text ? 'error' : 'processing'">{{ text ? '禁用' : '启用' }}</a-tag>
        </template>
        <template v-else-if="column.dataIndex === 'gender'">
          <span>{{ $enumPlugin.getDescByValue('GENDER_ENUM', text) }}</span>
        </template>
        <template v-if="column.dataIndex === 'operate'">
          <a @click="deleteEmployeeRole(record.employeeId)" v-privilege="'system:role:employee:delete'">移除</a>
        </template>
      </template>
    </a-table>
    <div class="ats-query-table-page">
      <a-pagination
        showSizeChanger
        showQuickJumper
        show-less-items
        :pageSizeOptions="PAGE_SIZE_OPTIONS"
        :defaultPageSize="queryForm.pageSize"
        v-model:current="queryForm.pageNum"
        v-model:pageSize="queryForm.pageSize"
        :total="total"
        @change="queryRoleEmployee"
        :show-total="showTableTotal"
      />
    </div>
    <EmployeeTableSelectModal ref="selectEmployeeModal" @selectData="selectData" />
  </div>
</template>
<script setup lang="ts">
  import type { Employee } from '/@/types/organization/employee-types';
  import { useSelectedRoleId } from '../composables/use-selected-role-id';
  import { message, Modal } from 'ant-design-vue';
  import isEmpty from 'lodash/isEmpty.js';
  import { computed, onMounted, reactive, ref, watch } from 'vue';
  import { roleApi } from '/@/api/permission/role-api';
  import { PAGE_SIZE, showTableTotal, PAGE_SIZE_OPTIONS } from '/@/constants/common-constants';
  import { useLoading } from '/@/composables/use-loading';
  import EmployeeTableSelectModal from '/@/components/organization/employee-table-select-modal.vue';
  import { errorReporter } from '/@/utils/error-reporting-utils';

  const pageLoading = useLoading();

  // ----------------------- 以下是字段定义 emits props ---------------------
  const selectRoleId = useSelectedRoleId();

  // ----------------------- 员工列表：显示和搜索 ------------------------
  watch(
    () => selectRoleId.value,
    () => queryRoleEmployee()
  );

  onMounted(queryRoleEmployee);

  const defaultQueryForm: { pageNum: number; pageSize: number; roleId?: number; keywords?: string } = {
    pageNum: 1,
    pageSize: PAGE_SIZE,
    roleId: undefined,
    keywords: undefined,
  };
  // 查询表单
  const queryForm = reactive({ ...defaultQueryForm });
  // 总数
  const total = ref(0);
  // 表格数据
  const tableData = ref<Employee[]>([]);
  // 表格loading效果
  const tableLoading = ref(false);

  function resetQueryRoleEmployee() {
    queryForm.keywords = '';
    queryRoleEmployee();
  }

  function onSearch() {
    queryForm.pageNum = 1;
    queryRoleEmployee();
  }

  async function queryRoleEmployee() {
    const roleId = selectRoleId.value;
    if (!roleId) return;
    try {
      tableLoading.value = true;
      queryForm.roleId = roleId;
      let res = await roleApi.getEmployeePage(queryForm);
      tableData.value = res.data.list;
      total.value = res.data.total;
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      tableLoading.value = false;
    }
  }

  const columns = reactive([
    {
      title: '姓名',
      dataIndex: 'actualName',
    },
    {
      title: '手机号',
      dataIndex: 'phone',
    },
    {
      title: '登录账号',
      dataIndex: 'loginName',
    },
    {
      title: '部门',
      dataIndex: 'departmentName',
    },
    {
      title: '状态',
      dataIndex: 'disabledFlag',
    },
    {
      title: '操作',
      dataIndex: 'operate',
      width: 60,
    },
  ]);

  // ----------------------- 添加成员 ---------------------------------
  const selectEmployeeModal = ref<InstanceType<typeof EmployeeTableSelectModal>>();

  async function addRoleEmployee() {
    const roleId = selectRoleId.value;
    if (!roleId) return;
    let res = await roleApi.getEmployees(roleId);
    let selectedIdList = res.data.map((e) => e.employeeId) || [];
    selectEmployeeModal.value?.showModal(selectedIdList);
  }

  async function selectData(list: number[]) {
    const roleId = selectRoleId.value;
    if (!roleId) return;
    if (isEmpty(list)) {
      message.warning('请选择角色人员');
      return;
    }
    pageLoading.show();
    try {
      let params = {
        employeeIdList: list,
        roleId,
      };
      await roleApi.batchAddEmployees(params);
      message.success('添加成功');
      await queryRoleEmployee();
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      pageLoading.hide();
    }
  }

  // ----------------------- 移除成员 ---------------------------------
  // 删除角色成员方法
  async function deleteEmployeeRole(employeeId: number) {
    const roleId = selectRoleId.value;
    if (!roleId) return;
    Modal.confirm({
      title: '提示',
      content: '确定要删除该角色成员么？',
      okText: '确定',
      okType: 'danger',
      async onOk() {
        pageLoading.show();
        try {
          await roleApi.removeEmployee(employeeId, roleId);
          message.success('移除成功');
          await queryRoleEmployee();
        } catch (e) {
          errorReporter.captureError(e);
        } finally {
          pageLoading.hide();
        }
      },
      cancelText: '取消',
      onCancel() {},
    });
  }

  // ----------------------- 批量删除 ---------------------------------

  const selectedRowKeyList = ref<number[]>([]);
  const hasSelected = computed(() => selectedRowKeyList.value.length > 0);

  function onSelectChange(selectedRowKeys: number[]) {
    selectedRowKeyList.value = selectedRowKeys;
  }

  // 批量移除
  function batchDelete() {
    const roleId = selectRoleId.value;
    if (!roleId) return;
    if (!hasSelected.value) {
      message.warning('请选择要删除的角色成员');
      return;
    }
    Modal.confirm({
      title: '提示',
      content: '确定移除这些角色成员吗？',
      okText: '确定',
      okType: 'danger',
      async onOk() {
        pageLoading.show();
        try {
          let params = {
            employeeIdList: selectedRowKeyList.value,
            roleId,
          };
          await roleApi.batchRemoveEmployees(params);
          message.success('移除成功');
          selectedRowKeyList.value = [];
          await queryRoleEmployee();
        } catch (e) {
          errorReporter.captureError(e);
        } finally {
          pageLoading.hide();
        }
      },
      cancelText: '取消',
      onCancel() {},
    });
  }
</script>

<style scoped lang="less">
  .header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin: 20px 0;
  }
  .button-style {
    margin: 0 10px;
  }
</style>
