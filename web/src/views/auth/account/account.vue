<template>
  <div class="account-container">
    <!--菜单列-->
    <div class="account-menu-list">
      <a-menu v-model:selectedKeys="selectedKeys" mode="inline" @click="selectMenu($event.key)">
        <a-menu-item v-for="item in menuList" :key="item.menuId">
          <span v-if="item.menuId === 'message'">
            {{ $ui(item.menuName) }}
            <a-badge :count="unreadMessageCount" style="margin-left: 10px" />
          </span>
          <span v-if="item.menuId !== 'message'">{{ $ui(item.menuName) }} </span>
        </a-menu-item>
      </a-menu>
    </div>
    <!--内容区域-->
    <div class="account-content">
      <component :is="selectedMenu.components" />
    </div>
  </div>
</template>
<script setup lang="ts">
  import { computed, onMounted, ref, watch } from 'vue';
  import isEmpty from 'lodash/isEmpty.js';
  import values from 'lodash/values.js';
  import { ACCOUNT_MENU } from '/@/config/account-menu-config';
  import { useRoute } from 'vue-router';
  import { useUserStore } from '/@/store/auth/user-store';
  import { theme as antDesignTheme } from 'ant-design-vue';

  // 菜单展示
  let menuList = computed(() => {
    return values(ACCOUNT_MENU);
  });
  // 选中的菜单
  const selectedMenu = ref(menuList.value[0]);
  const selectedKeys = ref<string[]>([menuList.value[0].menuId]);
  watch(
    () => selectedMenu.value,
    () => {
      selectedKeys.value = isEmpty(selectedMenu.value) ? [] : [selectedMenu.value.menuId];
    }
  );

  function selectMenu(menuId: string | (typeof route.query)[string]) {
    selectedMenu.value = menuList.value.find((e) => e.menuId === menuId) ?? menuList.value[0];
  }

  // ------------------------- 未读消息数量  -------------------------
  const unreadMessageCount = computed(() => {
    return useUserStore().unreadMessageCount;
  });

  // ------------------------- 绑定路由参数  -------------------------
  const route = useRoute();
  onMounted(() => {
    if (isEmpty(menuList.value)) {
      return;
    }
    let menuId;
    if (route.query.menuId) {
      menuId = route.query.menuId;
    } else {
      let firstMenu = menuList.value[0];
      menuId = firstMenu.menuId;
    }
    selectMenu(menuId);
  });

  watch(
    () => route.query,
    () => {
      let menuId;
      if (route.query.menuId) {
        menuId = route.query.menuId;
      } else {
        let firstMenu = menuList.value[0];
        menuId = firstMenu.menuId;
      }
      selectMenu(menuId);
    }
  );
  const { useToken } = antDesignTheme;
  const { token } = useToken();
</script>
<style lang="less" scoped>
  @color-bg-container: v-bind('token.colorBgContainer');

  .account-container {
    display: flex;
    height: 100%;

    .account-menu-list {
      width: 180px;
      height: calc(100% - 100);
    }

    .account-content {
      flex: 1;
      margin-left: 10px;
      padding: 20px;
      border-radius: 8px;
      background-color: @color-bg-container;
    }
  }
</style>
