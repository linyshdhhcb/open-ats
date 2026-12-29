<!--
  * 角色 列表
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
  *
-->
<template>
  <a-card :title="$ui('角色列表')" class="role-container" style="padding: 0">
    <template #extra>
      <a-button type="primary" size="small" @click="showRoleFormModal()" v-if="hasWebPermission('system:role:add')" :disabled="!ready">{{ $ui('添加') }}</a-button>
    </template>
    <a-spin v-if="loading" />
    <a-button v-else-if="!ready" @click="queryAllRole">{{ $ui('重新加载') }}</a-button>
    <a-menu v-else mode="vertical" v-model:selectedKeys="selectedKeys">
      <a-menu-item v-for="item in roleList" :key="item.roleId">
        <a-popover placement="right">
          <template #content>
            <div style="display: flex; flex-direction: column">
              <a-button type="text" @click="deleteRole(item.roleId)" v-if="hasWebPermission('system:role:delete')">{{ $ui('删除') }}</a-button>
              <a-button type="text" @click="showRoleFormModal(item)" v-if="hasWebPermission('system:role:update')">{{ $ui('编辑') }}</a-button>
            </div>
          </template>
          {{ item.roleName }}
        </a-popover>
      </a-menu-item>
    </a-menu>
  </a-card>
  <RoleFormModal v-if="ready" ref="roleFormModal" @refresh="queryAllRole" />
</template>
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import type { Role } from '/@/types/permission/role-types';
  import { message, Modal } from 'ant-design-vue';
  import { computed, ref, watch } from 'vue';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { roleApi } from '/@/api/permission/role-api';
  import { useLoading } from '/@/composables/use-loading';
  import RoleFormModal from './role-form-modal.vue';
  import { errorReporter } from '/@/utils/error-reporting-utils';

  const pageLoading = useLoading();

  // ----------------------- 角色列表显示 ---------------------
  const selectedKeys = ref<number[]>([]);
  const { data: roleList, ready, loading, refresh: queryAllRole, capture } = useAuthorizedQuery(
    () => hasWebPermission('system:role:query') ? true : null,
    async () => (await roleApi.getList()).data
  );
  watch(roleList, (roles) => {
    selectedKeys.value = roles?.length ? [roles[0].roleId] : [];
  }, { flush: 'sync' });
  const selectRoleId = computed(() => ready.value ? selectedKeys.value[0] ?? null : null);

  // ----------------------- 添加、修改、删除 ---------------------------------
  const roleFormModal = ref<InstanceType<typeof RoleFormModal>>();

  // 显示表单框
  function showRoleFormModal(role?: Role) {
    if (ready.value && hasWebPermission(role ? 'system:role:update' : 'system:role:add')) roleFormModal.value?.showModal(role);
  }

  // 删除角色
  function deleteRole(roleId: number) {
    if (!roleId) {
      return;
    }
    const current = capture();
    Modal.confirm({
      get title() { return ui('提示'); },
      content: '确定要删除该角色么？',
      okText: '确定',
      okType: 'danger',
      async onOk() {
        if (!current() || !ready.value || !hasWebPermission('system:role:delete')) return;
        pageLoading.show();
        try {
          await roleApi.remove(roleId);
          if (!current()) return;
          message.info(ui('删除成功'));
          queryAllRole();
        } catch (e) {
          errorReporter.captureError(e);
        } finally {
          pageLoading.hide();
        }
      },
      cancelText: '取消',
      onCancel() {},
    });
  }

  // ----------------------- 以下是暴露的方法内容 ----------------------------
  defineExpose({
    selectRoleId,
  });
</script>
<style scoped lang="less">
  .role-container {
    height: 100%;
    overflow-y: auto;

    :deep(.ant-card-body) {
      padding: 5px;
    }
  }
  .ant-menu-inline,
  .ant-menu-vertical,
  .ant-menu-vertical-left {
    border-right: none;
  }
</style>
