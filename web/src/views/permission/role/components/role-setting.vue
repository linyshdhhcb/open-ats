<!--
  * 角色 设置
  * 
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
  *
-->
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import { computed, shallowRef, watch } from 'vue';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import RoleDataScope from './role-data-scope.vue';
  import RoleEmployeeList from './role-employee-list.vue';
  import RoleTree from './role-tree/role-tree.vue';

  const tabs = computed(() => [
    { key: 'menu', get title() { return ui('角色-功能权限'); }, action: 'system:role:menu:query', view: RoleTree },
    { key: 'scope', get title() { return ui('角色-数据范围'); }, action: 'system:role:dataScope:query', view: RoleDataScope },
    { key: 'members', get title() { return ui('角色-员工列表'); }, action: 'system:role:employee:query', view: RoleEmployeeList },
  ].filter((tab) => hasWebPermission(tab.action)));
  const activeKey = shallowRef<string>();
  watch(tabs, (available) => {
    if (!available.some((tab) => tab.key === activeKey.value)) activeKey.value = available[0]?.key;
  }, { immediate: true });
</script>
<template>
  <a-card class="role-container">
    <a-tabs v-if="tabs.length" v-model:activeKey="activeKey" destroyInactiveTabPane>
      <a-tab-pane v-for="tab in tabs" :key="tab.key" :tab="tab.title">
        <component v-if="activeKey === tab.key" :is="tab.view" />
      </a-tab-pane>
    </a-tabs>
    <a-empty v-else :description="$ui('暂无可查看的角色设置')" />
  </a-card>
</template>
