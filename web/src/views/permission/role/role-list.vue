<!--
  * 角色 管理
  * 
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
  *
-->
<template>
  <div class="height100">
    <a-row :gutter="10" type="flex" class="height100">
      <a-col flex="200px">
        <RoleListPanel ref="roleList" />
      </a-col>
      <a-col flex="1" class="role-setting">
        <RoleSetting />
      </a-col>
    </a-row>
  </div>
</template>
<script setup lang="ts">
  import { selectedRoleKey } from './composables/use-selected-role-id';
  import { computed, provide, ref } from 'vue';
  import RoleListPanel from './components/role-list-panel.vue';
  import RoleSetting from './components/role-setting.vue';
  defineProps({
    value: Object,
  });
  defineEmits(['update:value']);

  const roleList = ref<InstanceType<typeof RoleListPanel>>();
  const selectRoleId = computed(() => {
    if (!roleList.value) {
      return null;
    }
    return roleList.value.selectRoleId;
  });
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
