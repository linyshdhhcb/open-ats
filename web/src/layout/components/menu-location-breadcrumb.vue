<!--
  * 面包屑
  * 
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <a-breadcrumb separator=">" v-if="breadCrumbFlag" class="breadcrumb">
    <a-breadcrumb-item v-for="(item, index) in parentMenuList" :key="index">{{ $ui(item.title) }}</a-breadcrumb-item>
    <a-breadcrumb-item>{{ $ui(currentRoute.meta.title) }}</a-breadcrumb-item>
  </a-breadcrumb>
</template>
<script setup lang="ts">
  import { useRoute } from 'vue-router';
  import { useUserStore } from '/@/store/auth/user-store';
  import { computed } from 'vue';
  import { useAppConfigStore } from '/@/store/system/app-config-store';

  // 是否显示面包屑
  const breadCrumbFlag = computed(() =>  useAppConfigStore().$state.breadCrumbFlag);

  let currentRoute = useRoute();
  //根据路由监听面包屑
  const parentMenuList = computed(() => {
    let currentName = currentRoute.name;
    if (!currentName || typeof currentName !== 'string') {
      return [];
    }
    let menuParentIdListMap = useUserStore().getMenuParentIdListMap;
    return menuParentIdListMap.get(currentName) || [];
  });
</script>
<style scoped lang="less">
.breadcrumb{
  line-height: @page-tag-height;
}
</style>