<!--
  * 角色
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
  *
-->
<template>
  <div style="overflow: auto">
    <a-checkbox-group :value="roleStore.checkedData" :disabled="props.disabled">
      <div class="checked-box">
        <ul>
          <!--li 菜单模块 start-->
          <RoleTreeMenu :tree="props.tree" :index="0" />
          <!--li 菜单模块 end-->
        </ul>
      </div>
    </a-checkbox-group>
  </div>
</template>
<script setup lang="ts">
  import type { RoleMenuNode } from '/@/types/permission/role-types';
  import { useRoleStore } from '/@/store/permission/role-store';
  import RoleTreeMenu from './role-tree-menu.vue';

  const props = defineProps<{ tree: RoleMenuNode[]; disabled: boolean }>();
  const roleStore = useRoleStore();
</script>
<style scoped lang="less">
  @import './role-tree.less';
</style>
