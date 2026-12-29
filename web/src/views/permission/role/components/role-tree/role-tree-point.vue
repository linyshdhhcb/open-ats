<!--
  * 角色 功能点
  * 
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
  *
-->
<template>
  <div class="point">
    <div class="point-label">
      <template v-for="module in props.tree" :key="module.menuId">
        <a-checkbox @change="emits('selectCheckbox', module)" :value="module.menuId">{{ $ui(module.menuName) }} </a-checkbox>
      </template>
    </div>
  </div>
</template>
<script setup lang="ts">
  import type { RoleMenuNode } from '/@/types/permission/role-types';
  const props = withDefaults(defineProps<{ tree?: RoleMenuNode[]; index?: number }>(), {
    tree: () => [],
    index: 0,
  });
  let emits = defineEmits(['selectCheckbox']);
</script>
<style scoped lang="less"></style>
