<!--
  * 部门树形结构
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <a-card class="tree-container">
    <a-row class="ats-margin-bottom10">
      <a-input v-model:value.trim="keywords" :placeholder="$ui('请输入部门名称')" />
    </a-row>
    <a-tree
      v-if="departmentTreeData.length > 0"
      v-model:selectedKeys="selectedKeys"
      v-model:checkedKeys="checkedKeys"
      class="tree"
      :treeData="departmentTreeData"
      :fieldNames="{ title: 'departmentName', key: 'departmentId', value: 'departmentId' }"
      style="width: 100%; overflow-x: auto"
      :style="[!height ? '' : { height: `${height}px`, overflowY: 'auto' }]"
      :checkable="props.checkable"
      :checkStrictly="props.checkStrictly"
      :selectable="!props.checkable"
      :defaultExpandAll="true"
    >
      <template #title="item">
        <div>{{ item.departmentName }}</div>
      </template>
    </a-tree>
    <div class="no-data" v-else>{{ $ui('暂无结果') }}</div>
  </a-card>
</template>
<script setup lang="ts">
  import { computed, onMounted, ref } from 'vue';
  import { departmentApi } from '/@/api/organization/department-api';

  interface Department {
    departmentId: number;
    parentId: number;
    departmentName: string;
  }

  interface DepartmentNode extends Department {
    children: DepartmentNode[];
  }

  const props = defineProps({
    checkable: Boolean,
    checkStrictly: Boolean,
    height: Number,
  });

  const selectedKeys = ref<number[]>([]);
  const checkedKeys = ref<number[]>([]);
  const keywords = ref('');
  const departments = ref<Department[]>([]);

  // 只构建可见节点，搜索命中子部门时保留从根到该节点的路径。
  const departmentTreeData = computed(() => {
    const byId = new Map(departments.value.map(item => [item.departmentId, item]));
    const visible = new Set<number>();
    if (keywords.value) {
      for (const item of departments.value) {
        if (!item.departmentName.includes(keywords.value)) continue;
        let current: Department | undefined = item;
        while (current && !visible.has(current.departmentId)) {
          visible.add(current.departmentId);
          current = byId.get(current.parentId);
        }
      }
    }

    const nodes = new Map<number, DepartmentNode>();
    for (const item of departments.value) {
      if (!keywords.value || visible.has(item.departmentId)) {
        nodes.set(item.departmentId, { ...item, children: [] });
      }
    }
    const roots: DepartmentNode[] = [];
    for (const node of nodes.values()) {
      if (node.parentId === 0) roots.push(node);
      else nodes.get(node.parentId)?.children.push(node);
    }
    return roots;
  });

  async function queryDepartmentTree() {
    const { data } = await departmentApi.getList();
    departments.value = data ?? [];
    const first = departments.value.find(item => item.parentId === 0);
    selectedKeys.value = first ? [first.departmentId] : [];
  }

  onMounted(queryDepartmentTree);
  defineExpose({ selectedKeys, checkedKeys, keywords, queryDepartmentTree });
</script>
<style scoped lang="less">
  .tree-container {
    height: 100%;
    .tree {
      height: 618px;
      margin-top: 10px;
      overflow-x: hidden;
    }

    .no-data {
      margin: 10px;
    }
  }
</style>
