<!--
  * 角色 树形结构
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
  *
-->
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import { computed, onScopeDispose, shallowRef, watch } from 'vue';
  import { message } from 'ant-design-vue';
  import { useSelectedRoleId } from '../../composables/use-selected-role-id';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import RoleTreeCheckbox from './role-tree-checkbox.vue';
  import { roleMenuApi } from '/@/api/permission/role-menu-api';
  import { useRoleStore } from '/@/store/permission/role-store';
  import { errorReporter } from '/@/utils/error-reporting-utils';

  const roleStore = useRoleStore();
  const selectRoleId = useSelectedRoleId();
  const canWrite = computed(() => hasWebPermission('system:role:menu:update'));
  const saving = shallowRef(false);
  const { data, loading, ready, capture, refresh } = useAuthorizedQuery(
    () => hasWebPermission('system:role:menu:query') ? selectRoleId.value : null,
    async (roleId) => {
      const result = (await roleMenuApi.getSelectedMenus(roleId)).data;
      if (String(result.roleId) !== String(roleId)) throw new Error('角色与菜单信息不一致');
      return result;
    }
  );

  watch(data, (value) => {
    roleStore.$reset();
    if (value) {
      roleStore.initTreeMap(value.menuTreeList);
      roleStore.initCheckedData(value.selectedMenuId);
    }
  }, { immediate: true, flush: 'sync' });
  onScopeDispose(() => roleStore.$reset());

  async function saveChange() {
    const roleId = selectRoleId.value;
    if (!roleId || !ready.value || !canWrite.value || saving.value) return;
    if (!roleStore.checkedData.length) {
      message.error(ui('还未选择任何权限'));
      return;
    }
    const current = capture();
    saving.value = true;
    try {
      await roleMenuApi.update({ roleId, menuIdList: [...roleStore.checkedData] });
      if (current()) message.success(ui('保存成功'));
    } catch (error) {
      errorReporter.captureError(error);
    } finally {
      saving.value = false;
    }
  }
</script>
<template>
  <div>
    <div class="tree-header">
      <p>{{ $ui('设置角色对应的功能操作、后台管理权限') }}</p>
      <a-button v-if="canWrite" type="primary" :disabled="!ready" :loading="saving" @click="saveChange">{{ $ui('保存') }}</a-button>
    </div>
    <a-spin v-if="loading" />
    <RoleTreeCheckbox v-else-if="data" :tree="data.menuTreeList" :disabled="!canWrite || saving" />
    <a-button v-else @click="refresh">{{ $ui('重新加载') }}</a-button>
  </div>
</template>
<style scoped lang="less">
  @import './role-tree.less';
</style>
