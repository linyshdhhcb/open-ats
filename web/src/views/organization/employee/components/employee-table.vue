<!--
  *  员工 列表
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <a-card class="employee-container">
    <div class="header">
      <a-typography-title :level="5">{{ $ui('部门人员') }}</a-typography-title>
      <div class="query-operate">
        <a-radio-group v-model:value="params.disabledFlag" style="margin: 8px; flex-shrink: 0" @change="queryEmployeeByKeyword(false)">
          <a-radio-button :value="undefined">{{ $ui('全部') }}</a-radio-button>
          <a-radio-button :value="false">{{ $ui('启用') }}</a-radio-button>
          <a-radio-button :value="true">{{ $ui('禁用') }}</a-radio-button>
        </a-radio-group>
        <a-input-search v-model:value.trim="params.keyword" :placeholder="$ui('姓名/手机号/登录账号')" @search="queryEmployeeByKeyword(true)">
          <template #enterButton>
            <a-button type="primary">
              <template #icon>
                <SearchOutlined />
              </template>
              {{ $ui('查询') }}
            </a-button>
          </template>
        </a-input-search>
        <a-button @click="reset" class="ats-margin-left10">
          <template #icon>
            <ReloadOutlined />
          </template>
          {{ $ui('重置') }}
        </a-button>
      </div>
    </div>
    <div class="btn-group">
      <a-button class="btn" type="primary" @click="showDrawer()" v-privilege="'system:employee:add'">{{ $ui('添加成员') }}</a-button>
      <a-button class="btn" @click="updateEmployeeDepartment" v-privilege="'system:employee:department:update'">{{ $ui('调整部门') }}</a-button>
      <a-button class="btn" @click="batchDelete" v-privilege="'system:employee:delete'">{{ $ui('批量删除') }}</a-button>

      <span class="table-column-operate">
        <TableOperator :key="Number(canReadRoles)" v-model="columns" :tableId="TABLE_ID_CONST.SYSTEM.EMPLOYEE" :refresh="queryEmployee" />
      </span>
    </div>

    <a-table
      :row-selection="{ selectedRowKeys: selectedRowKeys, onChange: onSelectChange }"
      size="small"
      :columns="columns"
      :data-source="tableData"
      :pagination="false"
      :loading="tableLoading"
      :scroll="{ x: 1500 }"
      row-key="employeeId"
      bordered
    >
      <template #bodyCell="{ text, record, column }">
        <template v-if="column.dataIndex === 'administratorFlag'">
          <a-tag color="error" v-if="text">{{ $ui('超管') }}</a-tag>
        </template>
        <template v-if="column.dataIndex === 'disabledFlag'">
          <a-tag :color="text ? 'error' : 'processing'">{{ text ? $ui('禁用') : $ui('启用') }}</a-tag>
        </template>
        <template v-else-if="column.dataIndex === 'gender'">
          <span>{{ $enumPlugin.getDescByValue('GENDER_ENUM', text) }}</span>
        </template>
        <template v-else-if="column.dataIndex === 'operate'">
          <div class="ats-table-operate">
            <a-button v-privilege="'system:employee:update'" type="link" size="small" @click="showDrawer(record)">{{ $ui('编辑') }}</a-button>
            <a-button
              v-privilege="'system:employee:password:reset'"
              type="link"
              size="small"
              @click="resetPassword(record.employeeId, record.loginName)"
              >{{ $ui('重置密码') }}</a-button
            >
            <a-button v-privilege="'system:employee:disabled'" type="link" @click="updateDisabled(record.employeeId, record.disabledFlag)">{{
              record.disabledFlag ? $ui('启用') : $ui('禁用')
            }}</a-button>
          </div>
        </template>
      </template>
    </a-table>
    <div class="ats-query-table-page">
      <a-pagination
        showSizeChanger
        showQuickJumper
        show-less-items
        :pageSizeOptions="PAGE_SIZE_OPTIONS"
        :defaultPageSize="params.pageSize"
        v-model:current="params.pageNum"
        v-model:pageSize="params.pageSize"
        :total="total"
        @change="queryEmployee"
        :show-total="showTableTotal"
      />
    </div>
    <EmployeeFormModal ref="employeeFormModal" @refresh="queryEmployee" @show-account="showAccount" />
    <EmployeeDepartmentModal ref="employeeDepartmentFormModal" @refresh="queryEmployee" />
    <EmployeePasswordModal ref="employeePasswordDialog" />
  </a-card>
</template>
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import type { Employee, EmployeeQuery } from '/@/types/organization/employee-types';
  import { ExclamationCircleOutlined } from '@ant-design/icons-vue';
  import { message, Modal } from 'ant-design-vue';
  import join from 'lodash/join.js';
  import { computed, createVNode, reactive, ref, watch } from 'vue';
  import { employeeApi } from '/@/api/organization/employee-api';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { PAGE_SIZE } from '/@/constants/common-constants';
  import { useLoading } from '/@/composables/use-loading';
  import EmployeeFormModal from './employee-form-modal.vue';
  import EmployeeDepartmentModal from './employee-department-modal.vue';
  import EmployeePasswordModal from './employee-password-modal.vue';
  import { PAGE_SIZE_OPTIONS, showTableTotal } from '/@/constants/common-constants';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import TableOperator from '/@/components/system/table-operator/table-operator.vue';
  import { TABLE_ID_CONST } from '/@/constants/system/table-id-constants';

  const pageLoading = useLoading();

  // ----------------------- 以下是字段定义 emits props ---------------------

  const props = defineProps({
    departmentId: Number,
    breadcrumb: Array,
  });

  //-------------回显账号密码信息----------
  let employeePasswordDialog = ref<InstanceType<typeof EmployeePasswordModal>>();
  function showAccount(accountName: string, passWord: string) {
    employeePasswordDialog.value?.showModal(accountName, passWord);
  }

  // ----------------------- 表格/列表/ 搜索 ---------------------
  //字段
  const canReadRoles = computed(() => hasWebPermission('system:employee:role:query'));
  const baseColumns = [
    {
      get title() { return ui('姓名'); },
      dataIndex: 'actualName',
      width: 85,
    },
    {
      get title() { return ui('性别'); },
      dataIndex: 'gender',
      width: 70,
    },
    {
      get title() { return ui('登录账号'); },
      dataIndex: 'loginName',
      width: 100,
    },
    {
      get title() { return ui('手机号'); },
      dataIndex: 'phone',
      width: 85,
    },
    {
      get title() { return ui('邮箱'); },
      dataIndex: 'email',
      width: 100,
      ellipsis: true,
    },
    {
      get title() { return ui('超管'); },
      dataIndex: 'administratorFlag',
      width: 60,
    },
    {
      get title() { return ui('状态'); },
      dataIndex: 'disabledFlag',
      width: 60,
    },
    {
      get title() { return ui('职务'); },
      dataIndex: 'positionName',
      width: 100,
      ellipsis: true,
    },
    {
      get title() { return ui('角色'); },
      dataIndex: 'roleNameList',
      customRender: ({ record }: { record: Employee }) => record.roleNameList?.join(',') ?? '',
      width: 100,
    },
    {
      get title() { return ui('部门'); },
      dataIndex: 'departmentName',
      ellipsis: true,
      width: 200,
    },
    {
      get title() { return ui('操作'); },
      dataIndex: 'operate',
      width: 140,
    },
  ];
  const columns = ref(baseColumns);
  watch(canReadRoles, (allowed) => {
    columns.value = baseColumns.filter((column) => allowed || column.dataIndex !== 'roleNameList');
  }, { immediate: true, flush: 'sync' });
  const tableData = ref<Employee[]>([]);

  let defaultParams = {
    departmentId: undefined,
    disabledFlag: false,
    keyword: undefined,
    searchCount: undefined,
    pageNum: 1,
    pageSize: PAGE_SIZE,
    sortItemList: undefined,
  };
  const params = reactive<EmployeeQuery>({ ...defaultParams });
  const total = ref(0);

  // 搜索重置
  function reset() {
    Object.assign(params, defaultParams);
    queryEmployee();
  }

  const tableLoading = ref(false);
  // 查询
  async function queryEmployee() {
    tableLoading.value = true;
    try {
      params.departmentId = props.departmentId;
      let res = await employeeApi.getPage(params);
      tableData.value = res.data.list;
      total.value = res.data.total;
      // 清除选中
      selectedRowKeys.value = [];
      selectedRows.value = [];
    } catch (error) {
      errorReporter.captureError(error);
    } finally {
      tableLoading.value = false;
    }
  }

  // 根据关键字 查询
  async function queryEmployeeByKeyword(allDepartment = false) {
    tableLoading.value = true;
    try {
      params.pageNum = 1;
      params.departmentId = allDepartment ? undefined : props.departmentId;
      let res = await employeeApi.getPage(params);
      tableData.value = res.data.list;
      total.value = res.data.total;
      // 清除选中
      selectedRowKeys.value = [];
      selectedRows.value = [];
    } catch (error) {
      errorReporter.captureError(error);
    } finally {
      tableLoading.value = false;
    }
  }

  watch(
    () => props.departmentId,
    () => {
      if (props.departmentId !== params.departmentId) {
        params.pageNum = 1;
        queryEmployee();
      }
    },
    { immediate: true }
  );

  // ----------------------- 多选操作 ---------------------

  let selectedRowKeys = ref<number[]>([]);
  let selectedRows = ref<Employee[]>([]);
  // 是否有选中：用于 批量操作按钮的禁用
  const hasSelected = computed(() => selectedRowKeys.value.length > 0);

  function onSelectChange(keyArray: number[], selectRows: Employee[]) {
    selectedRowKeys.value = keyArray;
    selectedRows.value = selectRows;
  }

  // 批量删除员工
  function batchDelete() {
    if (!hasSelected.value) {
      message.warning(ui('请选择要删除的员工'));
      return;
    }
    const actualNameArray = selectedRows.value.map((e) => e.actualName);
    const employeeIdArray = selectedRows.value.map((e) => e.employeeId);
    Modal.confirm({
      get title() { return ui('确定要删除如下员工吗?'); },
      icon: createVNode(ExclamationCircleOutlined),
      content: join(actualNameArray, ','),
      okText: '删除',
      okType: 'danger',
      async onOk() {
        pageLoading.show();
        try {
          await employeeApi.batchRemove(employeeIdArray);
          message.success(ui('删除成功'));
          queryEmployee();
          selectedRowKeys.value = [];
          selectedRows.value = [];
        } catch (error) {
          errorReporter.captureError(error);
        } finally {
          pageLoading.hide();
        }
      },
      cancelText: '取消',
      onCancel() {},
    });
  }

  // 批量更新员工部门
  const employeeDepartmentFormModal = ref<InstanceType<typeof EmployeeDepartmentModal>>();

  function updateEmployeeDepartment() {
    if (!hasSelected.value) {
      message.warning(ui('请选择要调整部门的员工'));
      return;
    }
    const employeeIdArray = selectedRows.value.map((e) => e.employeeId);
    employeeDepartmentFormModal.value?.showModal(employeeIdArray);
  }

  // ----------------------- 添加、修改、禁用、重置密码 ------------------------------------

  const employeeFormModal = ref<InstanceType<typeof EmployeeFormModal>>(); //组件

  // 展示编辑弹窗
  function showDrawer(rowData?: Employee) {
    employeeFormModal.value?.showDrawer(rowData, props.departmentId);
  }

  // 重置密码
  function resetPassword(id: number, name: string) {
    Modal.confirm({
      get title() { return ui('提醒'); },
      icon: createVNode(ExclamationCircleOutlined),
      content: '确定要重置密码吗?',
      okText: '确定',
      okType: 'danger',
      async onOk() {
        pageLoading.show();
        try {
          let { data: passWord } = await employeeApi.resetPassword(id);
          message.success(ui('重置成功'));
          employeePasswordDialog.value?.showModal(name, passWord);
          queryEmployee();
        } catch (error) {
          errorReporter.captureError(error);
        } finally {
          pageLoading.hide();
        }
      },
      cancelText: '取消',
      onCancel() {},
    });
  }

  // 禁用 / 启用
  function updateDisabled(id: number, disabledFlag: boolean) {
    Modal.confirm({
      get title() { return ui('提醒'); },
      icon: createVNode(ExclamationCircleOutlined),
      content: `确定要${disabledFlag ? '启用' : '禁用'}吗?`,
      okText: '确定',
      okType: 'danger',
      async onOk() {
        pageLoading.show();
        try {
          await employeeApi.toggleDisabled(id);
          message.success(`${disabledFlag ? '启用' : '禁用'}成功`);
          queryEmployee();
        } catch (error) {
          errorReporter.captureError(error);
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
  }
  .query-operate {
    margin-left: auto;
    display: flex;
    align-items: center;
  }

  .btn-group {
    margin: 10px 0;
    .btn {
      margin-right: 8px;
    }
  }
</style>
