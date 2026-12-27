<!--
  * 递归菜单
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <div class="recursion-container" v-show="topMenu.children && topMenu.children.length > 0">
    <!-- 顶部logo区域 -->
    <div class="logo" @click="onGoHome" :style="{ width: sideMenuWidth + 'px' }" v-if="!collapsed">
      <span aria-hidden="true" style="font-weight: 700; margin-inline: 8px; color: #4385ed">OA</span>
      <div class="title" >{{ websiteName }}</div>
    </div>
    <div class="min-logo" @click="onGoHome" v-if="collapsed">
      <span aria-hidden="true" style="font-weight: 700; margin-inline: 8px; color: #4385ed">OA</span>
    </div>
    <!-- 次级菜单展示 -->
    <a-menu :selectedKeys="selectedKeys" theme="light" :openKeys="openKeys" mode="inline">
      <template v-for="item in topMenu.children" :key="item.menuId">
        <template v-if="item.visibleFlag">
          <template v-if="$lodash.isEmpty(item.children)">
            <a-menu-item :key="item.menuId.toString()" @click="turnToPage(item)">
              <template #icon v-if="item.icon">
                <component :is="$antIcons[item.icon ?? '']" />
              </template>
              {{ item.menuName }}
            </a-menu-item>
          </template>
          <template v-else>
            <SubMenu :menu-info="item" :key="item.menuId" @turnToPage="turnToPage" />
          </template>
        </template>
      </template>
    </a-menu>
  </div>
</template>
<script setup lang="ts">
  import { ref, computed, watch } from 'vue';
  import { HOME_PAGE_NAME } from '/@/constants/home-constants';
  import SubMenu from './sub-menu.vue';
  import { router } from '/@/router';
  import { useRoute } from 'vue-router';
  import map from 'lodash/map.js';
  import type { MenuEntry } from '/@/types/permission/menu-types';
  import menuEmitter from './top-expand-menu-mitt';
  import { useAppConfigStore } from '/@/store/system/app-config-store';
  import { useUserStore } from '/@/store/auth/user-store';

  const websiteName = computed(() => useAppConfigStore().websiteName);

  defineProps({
    collapsed: {
      type: Boolean,
      default: false,
    },
  });

  //菜单宽度
  const sideMenuWidth = computed(() => useAppConfigStore().$state.sideMenuWidth);

  // 选中的顶级菜单
  const topMenu = ref<Pick<MenuEntry, 'children'>>({});
  menuEmitter.on('selectTopMenu', onSelectTopMenu);

  //动态通知顶部菜单栏侧边栏状态
  watch(
    topMenu,
    (value) => {
      const hasSideMenu = (value.children?.length ?? 0) > 0;
      menuEmitter.emit('sideMenuChange', hasSideMenu);
    },
    { immediate: true, deep: true }
  );

  // 监听选中顶级菜单事件
  function onSelectTopMenu(selectedTopMenu: MenuEntry) {
    topMenu.value = selectedTopMenu;
    if (selectedTopMenu.children && selectedTopMenu.children.length > 0) {
      openKeys.value = map(selectedTopMenu.children, 'menuId').map((e) => e.toString());
    } else {
      openKeys.value = [];
    }
    selectedKeys.value = [];
  }

  //展开的菜单
  let currentRoute = useRoute();
  const selectedKeys = ref<string[]>([]);
  const openKeys = ref<string[]>([]);

  function updateSelectKeyAndOpenKey(parentList: { name: string }[], currentSelectKey: string) {
    if (!parentList) {
      return;
    }
    //获取需要展开的menu key集合
    openKeys.value = map(parentList, 'name');
    selectedKeys.value = [currentSelectKey];
  }

  watch(
    currentRoute,
    (value) => {
      selectedKeys.value = typeof value.name === 'string' ? [value.name] : [];
    },
    {
      immediate: true,
    }
  );
  // 页面跳转
  function turnToPage(route: MenuEntry) {
    useUserStore().deleteKeepAliveIncludes(route.menuId.toString());
    router.push({ name: route.menuId.toString() });
  }

  function onGoHome() {
    router.push({ name: HOME_PAGE_NAME });
  }

  defineExpose({ updateSelectKeyAndOpenKey });

  const logoHeight = computed(() => {
    if (useAppConfigStore().$state.compactFlag) {
      return '40px';
    } else {
      return '46px';
    }
  });
</script>
<style scoped lang="less">
  .recursion-container {
    height: 100%;
  }

  .min-logo {
    height: v-bind(logoHeight);
    line-height: v-bind(logoHeight);
    padding: 0px 15px 0px 15px;

    width: 80px;
    z-index: 21;
    display: flex;
    justify-content: center;
    align-items: center;
  }
  .top-menu {
    overflow: hidden;
    display: flex;
    align-items: center;
    justify-content: center;
    height: v-bind(logoHeight);
    font-size: 16px;
    color: #515a6e;
    border-bottom: 1px solid #f3f3f3;
    border-right: 1px solid #f3f3f3;
  }
  .logo {
    height: v-bind(logoHeight);
    line-height: v-bind(logoHeight);
    padding: 0px 15px 0px 15px;
    width: 100%;
    z-index: 100;
    display: flex;
    justify-content: space-between;
    align-items: center;
    cursor: pointer;
    background-color: #001529;

    .title {
      font-size: 16px;
      font-weight: 600;
      overflow: hidden;
      word-wrap: break-word;
      white-space: nowrap;
      color: #ffffff;
    }
  }
</style>
