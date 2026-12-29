<!--
  *  展开菜单模式
  * 
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <a-layout class="admin-layout" style="min-height: 100%">
    <!-- 侧边菜单 side-menu -->
    <a-layout-sider theme="light" class="side-menu" :collapsed="collapsed" :trigger="null">
      <!-- 左侧菜单 -->
      <TopExpandMenu :collapsed="collapsed" />
    </a-layout-sider>

    <!--中间内容，一共三部分：1、顶部;2、中间内容区域;3、底部（一般是公司版权信息）;-->
    <a-layout class="admin-layout-main" :style="`height: ${windowHeight}px`" id="openAtsMain">
      <!-- 顶部头部信息 -->
      <a-layout-header class="ats-layout-header">
        <a-row justify="space-between" class="ats-layout-header-user">
          <a-col
            class="ats-layout-header-left"
            :style="{
              'max-width': `calc(100% - ${rightWidth}px)`,
            }"
          >
            <span class="collapsed-button">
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
              <MenuLocationBreadcrumb v-if="pageTagLocation === 'center'" />
            </span>
          </a-col>
          <!---用戶操作区域-->
          <a-col class="ats-layout-header-right">
            <HeaderUserSpace />
          </a-col>
        </a-row>
        <PageTag v-if="pageTagLocation === 'center'" />
      </a-layout-header>

      <!--中间内容-->
      <a-layout-content class="admin-layout-content" id="openAtsLayoutContent">
        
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
      <a-layout-footer class="ats-layout-footer" v-show="footerFlag">
        <AppFooter />
      </a-layout-footer>
      <!---- 回到顶部 --->
      <a-back-top :target="backTopTarget" :visibilityHeight="80" />
    </a-layout>
    
  </a-layout>
</template>
<script setup lang="ts">
  import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue';
  import HeaderUserSpace from './components/header-user-space/header-user-space.vue';
  import MenuLocationBreadcrumb from './components/menu-location-breadcrumb.vue';
  import PageTag from './components/page-tag/page-tag.vue';
  import TopExpandMenu from './components/top-expand-menu/top-expand-menu.vue';
  import AppFooter from './components/app-footer.vue';
  import { useKeepAlive } from '/@/composables/use-keep-alive';
  import watermark from '/@/utils/watermark-utils';
  import { useAppConfigStore } from '/@/store/system/app-config-store';
  import { useUserStore } from '/@/store/auth/user-store';
  import { useRouter } from 'vue-router';
  import { HOME_PAGE_NAME } from '/@/constants/home-constants';
  import { theme as antDesignTheme } from 'ant-design-vue';

  const windowHeight = ref(window.innerHeight);

  //主题颜色
  //是否显示标签页
  // 是否显示页脚
  const footerFlag = computed(() => useAppConfigStore().$state.footerFlag);
  // 是否显示水印
  const watermarkFlag = computed(() => useAppConfigStore().$state.watermarkFlag);
  // 标签页位置
  const pageTagLocation = computed(() => useAppConfigStore().$state.pageTagLocation);
  // 多余高度
  const dueHeight = computed(() => {
    let due = 40;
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
    const parentElement = document.querySelector('.ats-layout-header-user');
    const rightElement = document.querySelector<HTMLElement>('.ats-layout-header-right');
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
      watermark.set('openAtsLayoutContent', useUserStore().actualName);
    } else {
      watermark.clear();
    }
  });

  watch(
    () => watermarkFlag.value,
    (newValue) => {
      if (newValue) {
        watermark.set('openAtsLayoutContent', useUserStore().actualName);
      } else {
        watermark.clear();
      }
    }
  );

  function syncHeight() {
    windowHeight.value = window.innerHeight;
  }
  onMounted(() => window.addEventListener('resize', syncHeight));
  onBeforeUnmount(() => window.removeEventListener('resize', syncHeight));

  //回到顶部
  const backTopTarget = () => {
    return document.getElementById('openAtsMain');
  };
  // ----------------------- keep-alive相关 -----------------------
  let { route, keepAliveIncludes } = useKeepAlive();
  const router = useRouter();

  function goHome() {
    router.push({ name: HOME_PAGE_NAME });
  }

  const { useToken } = antDesignTheme;
  const { token } = useToken();
  console.log(33, token.value);
</script>
<style scoped lang="less">
  @color-border-secondary: v-bind('token.colorBorderSecondary');
  @color-bg-container: v-bind('token.colorBgContainer');

  :deep(.ant-layout-header) {
    height: auto;
  }

  :deep(.layout-header) {
    height: auto;
  }

  .ats-layout-header {
    background: @color-bg-container;
    padding: 0;
    z-index: 21;
  }

  .ats-layout-header-user {
    height: @header-user-height;
    border-bottom: 1px solid @color-border-secondary;
  }

  .ats-layout-header-left {
    display: flex;
    height: @header-user-height;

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

  .ats-layout-header-right {
    display: flex;
    height: @header-user-height;
  }

  .admin-layout {
    .side-menu {
      height: 100vh;
      flex: 0 !important;
      min-width: inherit !important;
      max-width: none !important;
      // width: auto !important;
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
      padding-top: 46px;
      overflow-x: hidden;
    }

    .admin-layout-content {
      background-color: inherit;
      min-height: auto;
      position: relative;
      padding: 5px 10px 0px 10px;
      height: calc(100% - v-bind(dueHeight) px);
      overflow-x: hidden;
    }
  }

  .ats-layout-footer {
    position: relative;
    padding: 10px 0;
    display: flex;
    justify-content: center;
  }
</style>
