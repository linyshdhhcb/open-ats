<!--
  * 部门 树形选择框

  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
  *
-->
<template>
  <a-tree-select
    :value="props.value"
    :treeData="treeData"
    :fieldNames="{ label: 'departmentName', key: 'departmentId', value: 'departmentId' }"
    show-search
    style="width: 100%"
    :dropdown-style="{ maxHeight: '400px', overflow: 'auto' }"
    placeholder="请选择部门"
    allow-clear
    tree-default-expand-all
    :multiple="props.multiple"
    @change="onChange"
  />
</template>
<script setup lang="ts">
  import type { Department } from '/@/types/organization/department-types';
  import { onMounted, ref } from 'vue';
  import _ from 'lodash';
  import { departmentApi } from '/@/api/organization/department-api';

  const props = defineProps({
    // 绑定值
    value: Number,
    // 单选多选
    multiple: {
      type: Boolean,
      default: false,
    },
  });

  const emit = defineEmits(['update:value']);

  let treeData = ref<Department[]>([]);
  onMounted(queryDepartmentTree);

  async function queryDepartmentTree() {
    let res = await departmentApi.getTree();
    treeData.value = res.data;
  }

  function onChange(e?: number) {
    emit('update:value', e);
  }

  defineExpose({
    queryDepartmentTree,
  });
</script>
