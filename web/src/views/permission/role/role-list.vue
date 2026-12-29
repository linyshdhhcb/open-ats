<!--
  * 角色 管理
  * 
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
  *
-->
<template>
  <a-result v-if="!canRead" status="403" :title="$ui('无权查看角色列表')" />
  <div v-else-if="active" class="height100">
    <a-row :gutter="10" type="flex" class="height100">
      <a-col flex="200px">
        <RoleListPanel ref="roleList" />
      </a-col>
      <a-col flex="1" class="role-setting">
        <RoleSetting v-if="selectRoleId" />
        <a-empty v-else :description="$ui('请选择角色')" />
      </a-col>
    </a-row>
  </div>
</template>
<script setup lang="ts">
  import { selectedRoleKey } from './composables/use-selected-role-id';
  import { computed, onActivated, onDeactivated, provide, shallowRef, useTemplateRef } from 'vue';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import RoleListPanel from './components/role-list-panel.vue';
  import RoleSetting from './components/role-setting.vue';
  const canRead = computed(() => hasWebPermission('system:role:query'));
  const active = shallowRef(true);
  onActivated(() => { active.value = true; });
  onDeactivated(() => { active.value = false; });
  const roleList = useTemplateRef('roleList');
  const selectRoleId = computed(() => (canRead.value && active.value ? roleList.value?.selectRoleId ?? null : null));
  provide(selectedRoleKey, selectRoleId);
</script>
<style scoped lang="less">
  .height100 {
    height: 100%;
    flex-wrap: nowrap;
  }
  .role-setting {
    width: calc(100% - 250px);
  }
</style>
