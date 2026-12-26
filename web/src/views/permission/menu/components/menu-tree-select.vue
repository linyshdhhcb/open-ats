<!--
  * 菜单 表单 树形下拉框
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <a-tree-select
    :value="props.value"
    :treeData="treeData"
    :fieldNames="{ label: 'menuName', key: 'menuId', value: 'menuId' }"
    show-search
    style="width: 100%"
    :dropdown-style="{ maxHeight: '400px', overflow: 'auto' }"
    placeholder="请选择菜单"
    allow-clear
    tree-default-expand-all
    treeNodeFilterProp="menuName"
    @change="treeSelectChange"
  />
</template>
<script setup lang="ts">
  import type { MenuEntry } from '/@/types/permission/menu-types';
  import { onMounted, ref } from 'vue';
  import { menuApi } from '/@/api/permission/menu-api';

  const props = defineProps({
    value: Number,
  });

  let treeData = ref<MenuEntry[]>([]);
  async function queryMenuTree() {
    let res = await menuApi.getTree(true);
    treeData.value = res.data;
  }

  onMounted(queryMenuTree);

  const emit = defineEmits(['update:value']);
  function treeSelectChange(e?: number) {
    emit('update:value', e);
  }

  defineExpose({
    queryMenuTree,
  });
</script>
