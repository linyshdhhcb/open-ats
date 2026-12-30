<template>
  <a-layout class="admin-layout" style="min-height: 100%">
    <!-- 侧边菜单 side-menu -->
    <a-drawer v-if="compact" v-model:open="menuOpen" placement="left" :width="sideMenuWidth"
      :closable="false" :body-style="{ padding: 0, background: theme === 'dark' ? token.colorBgBase : token.colorBgContainer }">
      <a-layout-sider :id="LAYOUT_ELEMENT_IDS.menu" class="side-menu" :width="sideMenuWidth" :theme="theme" style="min-height: 100%">
        <SideMenu :collapsed="false" />
      </a-layout-sider>
    </a-drawer>
    <a-layout-sider v-else
      :id="LAYOUT_ELEMENT_IDS.menu"
      class="side-menu"
      :width="sideMenuWidth"
      v-model:collapsed="collapsed"
      :theme="theme"
      v-show="!fullScreenFlag"
    >
      <!-- 左侧菜单 -->
      <SideMenu :collapsed="collapsed" />
    </a-layout-sider>

    <!--中间内容，一共三部分：1、顶部;2、中间内容区域;3、底部（一般是公司版权信息）;-->
    <a-layout :id="LAYOUT_ELEMENT_IDS.main" :style="`height: ${windowHeight}px`" class="admin-layout-main">
      <!-- 顶部头部信息 -->
      <a-layout-header class="layout-header" :id="LAYOUT_ELEMENT_IDS.header" v-show="!fullScreenFlag">
        <a-row class="layout-header-user" justify="space-between">
          <a-col
            class="layout-header-left"
            :style="{
              'max-width': `calc(100% - ${rightWidth}px)`,
            }"
          >
            <div class="layout-header-box">
              <a-button v-if="compact" type="text" class="menu-toggle" :aria-label="$ui('打开导航')" @click="menuOpen = true">
                <template #icon><MenuUnfoldOutlined /></template>
              </a-button>
              <span v-else class="collapsed-button">
                <menu-unfold-outlined v-if="collapsed" class="trigger" @click="() => (collapsed = !collapsed)" />
                <menu-fold-outlined v-else class="trigger" @click="() => (collapsed = !collapsed)" />
              </span>
              <a-tooltip placement="bottom">
                <template #title>{{ $ui('首页') }}</template>
                <span class="home-button" @click="goHome">
                  <home-outlined class="trigger" />
                </span>
              </a-tooltip>
              <span class="location-breadcrumb">
                <PageTag v-if="pageTagLocation === 'top'" />
                <MenuLocationBreadcrumb />
              </span>
            </div>
          </a-col>
          <!---用戶操作区域-->
          <a-col class="layout-header-right">
            <HeaderUserSpace />
          </a-col>
        </a-row>
        <PageTag v-if="pageTagLocation === 'center'" />
      </a-layout-header>

      <!--中间内容-->
      <a-layout-content :id="LAYOUT_ELEMENT_IDS.content" class="admin-layout-content">
        
        <div
          
          style="height: 100%"
          class="admin-content"
        >
          <router-view v-slot="{ Component }">
            <keep-alive :include="keepAliveIncludes">
              <component :is="Component" :key="route.name" />
            </keep-alive>
          </router-view>
        </div>
      </a-layout-content>

      <!-- footer 版权公司信息 -->
      <a-layout-footer class="layout-footer" v-show="footerFlag">
        <app-footer />
      </a-layout-footer>
      <!--- 回到顶部 -->
      <a-back-top :target="backTopTarget" :visibilityHeight="80" />
    </a-layout>
    
  </a-layout>
</template>

<script setup lang="ts">
  import { computed, onBeforeUnmount, onMounted, ref, watch, nextTick } from 'vue';
  import { useAppConfigStore } from '/@/store/system/app-config-store';
  import HeaderUserSpace from './components/header-user-space/header-user-space.vue';
  import MenuLocationBreadcrumb from './components/menu-location-breadcrumb.vue';
  import PageTag from './components/page-tag/page-tag.vue';
  import SideMenu from './components/side-menu/side-menu.vue';
  import AppFooter from './components/app-footer.vue';
  import { useKeepAlive } from '/@/composables/use-keep-alive';
  import watermark from '/@/utils/watermark-utils';
  import { useUserStore } from '/@/store/auth/user-store';
  import { useRouter } from 'vue-router';
  import { HOME_PAGE_NAME } from '/@/constants/home-constants';
  import { LAYOUT_ELEMENT_IDS } from './element-id-constants';
  import { theme as antDesignTheme } from 'ant-design-vue';

  const windowHeight = ref(window.innerHeight);
  const compact = ref(window.innerWidth <= 760);
  const menuOpen = ref(false);
  //是否全屏
  const fullScreenFlag = computed(() => useAppConfigStore().$state.fullScreenFlag);
  //菜单宽度
  const sideMenuWidth = computed(() => useAppConfigStore().$state.sideMenuWidth);
  //主题颜色
  const theme = computed(() => useAppConfigStore().$state.sideMenuTheme);
  //是否显示标签页
  // 是否显示页脚
  const footerFlag = computed(() => useAppConfigStore().$state.footerFlag);
  // 是否显示水印
  const watermarkFlag = computed(() => useAppConfigStore().$state.watermarkFlag);
  // 标签页位置
  const pageTagLocation = computed(() => useAppConfigStore().$state.pageTagLocation);
  // 多余高度
  const dueHeight = computed(() => {
    let due = 45;
    if (useAppConfigStore().$state.pageTagFlag) {
      due = due + 40;
    }
    if (useAppConfigStore().$state.footerFlag) {
      due = due + 40;
    }
    return due;
  });

  watch(
    pageTagLocation,
    (newVal) => {
      if (newVal === 'top') {
        nextTick(() => {
          sizeComputed();
        });
      }
    },
    {
      immediate: true,
    }
  );

  const rightWidth = ref(0);

  let sizeObserver: ResizeObserver | undefined;
  onBeforeUnmount(() => sizeObserver?.disconnect());

  function sizeComputed() {
    sizeObserver?.disconnect();
    const tagParentElement = document.querySelector('.location-breadcrumb');
    const tagsElement = tagParentElement?.querySelector('.ant-tabs-nav-list');
    const parentElement = document.querySelector('.layout-header-user');
    const rightElement = document.querySelector<HTMLElement>('.layout-header-right');
    if (!rightElement) return;
    rightWidth.value = rightElement.offsetWidth;
    sizeObserver = new ResizeObserver(() => {
      rightWidth.value = rightElement.offsetWidth + 10;
    });
    sizeObserver.observe(rightElement);
    if (tagsElement) sizeObserver.observe(tagsElement);
    if (parentElement) sizeObserver.observe(parentElement);
  }

  //是否隐藏菜单
  const collapsed = ref(false);

  //页面初始化的时候加载水印
  onMounted(() => {
    if (watermarkFlag.value) {
      watermark.set(LAYOUT_ELEMENT_IDS.content, useUserStore().actualName);
    } else {
      watermark.clear();
    }
  });

  watch(
    () => watermarkFlag.value,
    (newValue) => {
      if (newValue) {
        watermark.set(LAYOUT_ELEMENT_IDS.content, useUserStore().actualName);
      } else {
        watermark.clear();
      }
    }
  );

  //回到顶部
  const backTopTarget = () => {
    return document.getElementById(LAYOUT_ELEMENT_IDS.main);
  };

  const router = useRouter();

  function goHome() {
    router.push({ name: HOME_PAGE_NAME });
  }

  function syncHeight() {
    windowHeight.value = window.innerHeight;
    compact.value = window.innerWidth <= 760;
    if (!compact.value) menuOpen.value = false;
  }
  onMounted(() => window.addEventListener('resize', syncHeight));
  onBeforeUnmount(() => window.removeEventListener('resize', syncHeight));

  // ----------------------- keep-alive相关 -----------------------
  let { route, keepAliveIncludes } = useKeepAlive();
  watch(() => route.fullPath, () => { menuOpen.value = false; });

  const { useToken } = antDesignTheme;
  const { token } = useToken();
</script>

<style lang="less" scoped>
  @color-border-secondary: v-bind('token.colorBorderSecondary');
  @color-bg-container: v-bind('token.colorBgContainer');
  :deep(.ant-layout-header) {
    height: auto;
  }

  :deep(.layout-header) {
    height: auto;
  }

  .layout-header {
    background: @color-bg-container;
    padding: 0;
    z-index: 21;
  }

  .layout-header-user {
    height: @header-user-height;
    border-bottom: 1px solid @color-border-secondary;
  }

  .layout-header-left {
    display: flex;
    height: @header-user-height;

    .layout-header-box {
      width: 100%;
      overflow: hidden;
      display: flex;
    }

    .collapsed-button {
      margin-left: 10px;
      line-height: @header-user-height;
    }

    .home-button {
      margin-left: 15px;
      cursor: pointer;
      padding: 0 5px;
      line-height: @header-user-height;
    }

    .home-button:hover {
      background-color: @color-bg-container;
    }

    .location-breadcrumb {
      width: calc(100% - 56px);
      margin-left: 15px;
      line-height: @header-user-height;
    }
  }

  .menu-toggle { align-self: center; margin-inline-start: 4px; }
  @media (max-width: 760px) {
    .layout-header-user { flex-wrap: nowrap; }
    .layout-header-left .location-breadcrumb { display: none; }
  }

  .layout-header-right {
    display: flex;
    height: @header-user-height;
  }

  .layout-container {
    height: calc(100vh - @header-height);
    overflow-x: hidden;
  }

  .admin-layout {
    .side-menu {
      height: 100vh;
      overflow-x: hidden;
      overflow-y: scroll;

      &.fixed-side {
        position: fixed;
        height: 100vh;
        left: 0;
        top: 0;
      }
    }

    .side-menu::-webkit-scrollbar {
      width: 4px;
    }

    .side-menu::-webkit-scrollbar-thumb {
      border-radius: 10px;
      background: rgba(0, 0, 0, 0.2);
    }

    .side-menu::-webkit-scrollbar-track {
      border-radius: 0;
      background: rgba(0, 0, 0, 0.1);
    }

    .admin-layout-main {
      overflow-y: hidden;
      overflow-x: hidden;
    }

    .admin-layout-content {
      background-color: inherit;
      min-height: auto;
      position: relative;
      overflow-x: hidden;
      padding: 5px 10px 0px 10px;
      height: calc(100% - v-bind(dueHeight) px);
    }
  }

  .layout-footer {
    position: relative;
    padding: 7px 0px;
    display: flex;
    justify-content: center;
  }
</style>
