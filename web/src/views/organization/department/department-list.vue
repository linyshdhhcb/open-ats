<template>
  <a-form class="ats-query-form">
    <a-row class="ats-query-form-row">
      <a-form-item :label="$ui('部门名称')" class="ats-query-form-item">
        <a-input style="width: 300px" v-model:value="keywords" :placeholder="$ui('请输入部门名称')" />
      </a-form-item>

      <a-form-item class="ats-query-form-item ats-margin-left10">
        <a-button-group>
          <a-button type="primary" @click="onSearch">
            <template #icon>
              <SearchOutlined />
            </template>
            {{ $ui('查询') }}
          </a-button>
          <a-button @click="resetQuery">
            <template #icon>
              <ReloadOutlined />
            </template>
            {{ $ui('重置') }}
          </a-button>
        </a-button-group>
        <a-button v-privilege="'system:department:add'" type="primary" @click="addDepartment()" class="ats-margin-left20">
          <template #icon>
            <PlusOutlined />
          </template>
          {{ $ui('新建') }}
        </a-button>
      </a-form-item>
    </a-row>
  </a-form>

  <a-card size="small" :bordered="true">
    <a-table
      size="small"
      bordered
      :loading="tableLoading"
      rowKey="departmentId"
      :columns="columns"
      :data-source="departmentTreeData"
      :defaultExpandAllRows="false"
      :defaultExpandedRowKeys="defaultExpandedRowList"
      :pagination="false"
    >
      <template #bodyCell="{ record, column }">
        <template v-if="column.dataIndex === 'action'">
          <div class="ats-table-operate">
            <a-button @click="addDepartment(record)" v-privilege="'system:department:add'" type="link">{{ $ui('添加下级') }}</a-button>
            <a-button @click="updateDepartment(record)" v-privilege="'system:department:update'" type="link">{{ $ui('编辑') }}</a-button>
            <a-button
              danger
              v-if="record.departmentId !== topDepartmentId"
              v-privilege="'system:department:delete'"
              @click="deleteDepartment(record.departmentId)"
              type="link"
              >{{ $ui('删除') }}</a-button
            >
          </div>
        </template>
      </template>
    </a-table>
    <!-- 添加编辑部门弹窗 -->
    <component :is="formComponent" v-if="formComponent" ref="departmentFormModal" @refresh="queryDepartmentTree" />
  </a-card>
</template>

<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import type { Department } from '/@/types/organization/department-types';
  import { createVNode, nextTick, onBeforeMount, reactive, ref, shallowRef } from 'vue';
  import { departmentApi } from '/@/api/organization/department-api';
  import { message, Modal } from 'ant-design-vue';
  import { ExclamationCircleOutlined } from '@ant-design/icons-vue';
  import { useLoading } from '/@/composables/use-loading';
  import type DepartmentFormModal from './components/department-form-modal.vue';
  import { errorReporter } from '/@/utils/error-reporting-utils';

  const pageLoading = useLoading();

  const DEPARTMENT_PARENT_ID = 0;

  // -----------------------  筛选 ---------------------
  const keywords = ref('');

  // ----------------------- 部门树的展示 ---------------------
  const tableLoading = ref(false);

  const topDepartmentId = ref<number>();
  // 所有部门列表
  const departmentList = shallowRef<Department[]>([]);
  // 部门树形数据
  const departmentTreeData = shallowRef<Department[]>([]);
  // 存放部门id和部门，用于查找
  let departmentsById = new Map<number, Department>();
  // 默认展开的行
  const defaultExpandedRowList = reactive<number[]>([]);

  const columns = ref([
    {
      get title() { return ui('部门名称'); },
      dataIndex: 'departmentName',
      key: 'departmentName',
    },
    {
      get title() { return ui('负责人'); },
      dataIndex: 'managerName',
      key: 'managerName',
      width: 100,
    },
    {
      get title() { return ui('排序'); },
      dataIndex: 'sort',
      key: 'sort',
      width: 100,
    },
    {
      get title() { return ui('创建时间'); },
      dataIndex: 'createTime',
      width: 150,
    },
    {
      get title() { return ui('更新时间'); },
      dataIndex: 'updateTime',
      width: 150,
    },
    {
      get title() { return ui('操作'); },
      dataIndex: 'action',
      fixed: 'right',
      width: 200,
    },
  ]);

  onBeforeMount(queryDepartmentTree);

  // 查询部门列表并构建 部门树
  async function queryDepartmentTree() {
    try {
      tableLoading.value = true;
      const { data } = await departmentApi.getList();
      departmentsById = new Map(data.map((department) => [department.departmentId, department]));

      departmentList.value = data;
      departmentTreeData.value = buildDepartmentTree(data);

      // 默认显示 最顶级ID为列表中返回的第一条数据的ID
      topDepartmentId.value = departmentTreeData.value[0]?.departmentId;
      defaultExpandedRowList.length = 0;
      if (topDepartmentId.value != null) defaultExpandedRowList.push(topDepartmentId.value);
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      tableLoading.value = false;
    }
  }

  // 构建部门树
  function buildDepartmentTree(data: Department[]): Department[] {
    const nodes = new Map<number, Department>();
    for (const department of data) {
      nodes.set(department.departmentId, { ...department, children: undefined });
    }
    const roots: Department[] = [];
    for (const node of nodes.values()) {
      if (node.parentId === DEPARTMENT_PARENT_ID) {
        roots.push(node);
      } else {
        const parent = nodes.get(node.parentId);
        if (parent) {
          parent.children ??= [];
          parent.children.push(node);
        }
      }
    }
    return roots;
  }

  function resetQuery() {
    keywords.value = '';
    onSearch();
  }

  // 搜索
  function onSearch() {
    if (!keywords.value) {
      departmentTreeData.value = buildDepartmentTree(departmentList.value);
      return;
    }
    const matching = new Set<Department>();
    for (const department of departmentList.value) {
      if (!department.departmentName.includes(keywords.value)) continue;
      let node: Department | undefined = department;
      while (node && !matching.has(node)) {
        matching.add(node);
        node = departmentsById.get(node.parentId);
      }
    }
    departmentTreeData.value = buildDepartmentTree([...matching]);
  }

  // ----------------------- 表单操作：添加部门/修改部门/删除部门/上下移动 ---------------------
  const formComponent = shallowRef<typeof DepartmentFormModal>();
  const departmentFormModal = ref<InstanceType<typeof DepartmentFormModal>>();

  async function showDepartmentForm(data: Partial<Department>) {
    try {
      formComponent.value ??= (await import('./components/department-form-modal.vue')).default;
      await nextTick();
      departmentFormModal.value?.showModal(data);
    } catch (error) {
      errorReporter.captureError(error);
      message.error(ui('部门表单加载失败，请刷新页面后重试'));
    }
  }
  // 添加
  function addDepartment(e?: Department) {
    const data = {
      departmentId: 0,
      departmentName: '',
      parentId: e?.departmentId,
    };
    showDepartmentForm(data);
  }
  // 编辑
  function updateDepartment(e: Department) {
    showDepartmentForm(e);
  }

  // 删除
  function deleteDepartment(id: number) {
    Modal.confirm({
      get title() { return ui('提醒'); },
      icon: createVNode(ExclamationCircleOutlined),
      content: '确定要删除该部门吗?',
      okText: '删除',
      okType: 'danger',
      async onOk() {
        pageLoading.show();
        try {
          await departmentApi.remove(id);
          await queryDepartmentTree();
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

<style scoped lang="less"></style>
