<!--
  *  layout 多种模式
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <!--左侧菜单 模式-->
  <SideLayout v-if="layout === LAYOUT_ENUM.SIDE.value" />
  <!--左侧展开菜单 模式-->
  <SideExpandLayout v-if="layout === LAYOUT_ENUM.SIDE_EXPAND.value" />
  <!--顶部菜单 模式-->
  <TopLayout v-if="layout === LAYOUT_ENUM.TOP.value" />
  <!--定期修改密码-->
  <RegularChangePasswordModal />
  <!--顶部展开 模式-->
  <TopExpandLayout v-if="layout === LAYOUT_ENUM.TOP_EXPAND.value" />
</template>
<script setup lang="ts">
  import { computed, defineAsyncComponent } from 'vue';
  import { LAYOUT_ENUM } from '/@/constants/layout-enums';
  import SideLayout from './side-layout.vue';
  import { useAppConfigStore } from '/@/store/system/app-config-store';
  import localStorageKeyConst from '/@/constants/storage-key-constants';
  import { localSave } from '/@/utils/local-storage-utils';
  import RegularChangePasswordModal from './components/regular-change-password-modal.vue';

  const SideExpandLayout = defineAsyncComponent(() => import('./side-expand-layout.vue'));
  const TopLayout = defineAsyncComponent(() => import('./top-layout.vue'));
  const TopExpandLayout = defineAsyncComponent(() => import('./top-expand-layout.vue'));
  const appConfigStore = useAppConfigStore();
  const layout = computed(() => appConfigStore.layout);
  appConfigStore.$subscribe((_mutation, state) => {
    localSave(localStorageKeyConst.APP_CONFIG, JSON.stringify(state));
  });
</script>
