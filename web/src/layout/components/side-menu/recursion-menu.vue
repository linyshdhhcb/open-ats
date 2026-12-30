<!--
  * 传统菜单-递归菜单
  * 
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <a-menu :open-keys="openKeys" v-model:selectedKeys="selectedKeys" class="ats-menu" mode="inline" :theme="theme" @openChange="onOpenChange">
    <template v-for="item in menuTree" :key="item.menuId">
      <template v-if="item.visibleFlag && !item.disabledFlag">
        <template v-if="$lodash.isEmpty(item.children)">
          <a-menu-item :key="item.menuId" @click="turnToPage(item)">
            <template #icon>
              <component :is="$antIcons[item.icon ?? '']" />
            </template>
            {{ $ui(item.menuName) }}
          </a-menu-item>
        </template>
        <template v-else>
          <SubMenu :menu-info="item" :key="item.menuId" @turnToPage="turnToPage" />
        </template>
      </template>
    </template>
  </a-menu>
</template>
<script setup lang="ts">
  import type { MenuEntry } from '/@/types/permission/menu-types';
  import map from 'lodash/map.js';
  import toNumber from 'lodash/toNumber.js';
  import union from 'lodash/union.js';
  import { computed, ref, watch } from 'vue';
  import { useRoute } from 'vue-router';
  import SubMenu from './sub-menu.vue';
  import { router } from '/@/router/index';
  import { useAppConfigStore } from '/@/store/system/app-config-store';
  import { useUserStore } from '/@/store/auth/user-store';

  const theme = computed(() => useAppConfigStore().$state.sideMenuTheme);
  const menuSingleExpandFlag = computed(() => useAppConfigStore().$state.menuSingleExpandFlag);

  const props = defineProps({
    collapsed: {
      type: Boolean,
      default: false,
    },
  });

  const menuTree = computed(() => useUserStore().getMenuTree || []);
  const rootSubmenuKeys = computed(() => menuTree.value.map((item) => item.menuId));

  //展开的菜单
  let currentRoute = useRoute();
  const selectedKeys = ref<number[]>([]);
  const openKeys = ref<number[]>([]);

  // 页面跳转
  function turnToPage(menu: MenuEntry) {
    useUserStore().deleteKeepAliveIncludes(menu.menuId.toString());
    if (menu.path) router.push({ path: menu.path });
  }

  /**
   * 路由名称使用后端菜单 ID
   * 所以此处可以直接监听路由，根据路由更新菜单的选中和展开
   */
  function updateOpenKeysAndSelectKeys() {
    // 更新选中
    selectedKeys.value = [toNumber(currentRoute.name)];

    /**
     * 更新展开（1、获取新展开的menu key集合；2、保留原有的openkeys，然后把新展开的与之合并）
     */
    //获取需要展开的menu key集合
    let menuParentIdListMap = useUserStore().getMenuParentIdListMap;
    let parentList = menuParentIdListMap.get(String(currentRoute.name)) || [];

    // 如果是折叠菜单的话，则不需要设置openkey
    if (props.collapsed) {
      return;
    }

    const needOpenKeys = map(parentList, 'name').map(Number);
    if (!needOpenKeys.length && menuTree.value.length === 1 && menuTree.value[0].children?.length) {
      needOpenKeys.push(menuTree.value[0].menuId);
    }
    if (menuSingleExpandFlag.value) {
      openKeys.value = [...needOpenKeys];
    } else {
      // 使用lodash的union函数，进行 去重合并两个数组
      openKeys.value = union(openKeys.value, needOpenKeys);
    }
  }

  watch(
    currentRoute,
    () => {
      updateOpenKeysAndSelectKeys();
    },
    {
      immediate: true,
    }
  );

  function onOpenChange(openKeysParams: number[]) {
    if (!menuSingleExpandFlag.value) {
      return;
    }
    const latestOpenKey = openKeysParams.find((key) => openKeys.value.indexOf(key) === -1);
    if (latestOpenKey == null || rootSubmenuKeys.value.indexOf(latestOpenKey) === -1) {
      openKeys.value = openKeysParams;
    } else {
      openKeys.value = latestOpenKey ? [latestOpenKey] : [];
    }
  }
  defineExpose({
    updateOpenKeysAndSelectKeys,
  });
</script>

<style lang="less" scoped>
  .ats-menu {
    position: relative;
  }
</style>
