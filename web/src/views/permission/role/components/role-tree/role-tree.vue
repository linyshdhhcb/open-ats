<!--
  * 角色 树形结构
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
  *
-->
<template>
  <div>
    <div class="tree-header">
      <p>设置角色对应的功能操作、后台管理权限</p>
      <a-button v-if="selectRoleId" type="primary" @click="saveChange" v-privilege="'system:role:menu:update'"> 保存 </a-button>
    </div>
    <!-- 功能权限勾选部分 -->
    <RoleTreeCheckbox :tree="tree" />
  </div>
</template>
<script setup lang="ts">
  import type { RoleMenuNode } from '/@/types/permission/role-types';
  import { useSelectedRoleId } from '../../composables/use-selected-role-id';
  import { ref, watch } from 'vue';
  import { message } from 'ant-design-vue';
  import isEmpty from 'lodash/isEmpty.js';
  import RoleTreeCheckbox from './role-tree-checkbox.vue';
  import { roleMenuApi } from '/@/api/permission/role-menu-api';
  import { useRoleStore } from '/@/store/permission/role-store';
  import { useLoading } from '/@/composables/use-loading';
  import { errorReporter } from '/@/utils/error-reporting-utils';

  const pageLoading = useLoading();

  let roleStore = useRoleStore();
  const tree = ref<RoleMenuNode[]>([]);
  const selectRoleId = useSelectedRoleId();

  watch(selectRoleId, () => getRoleSelectedMenu(), {
    immediate: true,
  });

  async function getRoleSelectedMenu() {
    if (!selectRoleId.value) {
      return;
    }
    let res = await roleMenuApi.getSelectedMenus(selectRoleId.value);
    let data = res.data;
    if (isEmpty(roleStore.treeMap)) {
      roleStore.initTreeMap(data.menuTreeList || []);
    }
    roleStore.initCheckedData(data.selectedMenuId || []);
    tree.value = data.menuTreeList;
  }
  async function saveChange() {
    if (!selectRoleId.value) return;
    let checkedData = roleStore.checkedData;
    if (isEmpty(checkedData)) {
      message.error('还未选择任何权限');
      return;
    }
    let params = {
      roleId: selectRoleId.value,
      menuIdList: checkedData,
    };
    pageLoading.show();
    try {
      await roleMenuApi.update(params);
      message.success('保存成功');
    } catch (error) {
      errorReporter.captureError(error);
    } finally {
      pageLoading.hide();
    }
  }
</script>
<style scoped lang="less">
  @import './role-tree.less';
</style>
