<!--
  * 展开菜单
  * 
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <div class="menu-container">
    <!-- 第一列：一级导航 -->
    <TopMenu ref="topMenuRef" class="top-menu" />
    <!-- 第二列：二级导航 -->
    <RecursionMenu ref="recursionMenuRef" class="recursion-menu" />
  </div>
</template>
<script setup lang="ts">
  import { onMounted, ref, watch } from 'vue';
  import { useRoute } from 'vue-router';
  import RecursionMenu from './recursion-menu.vue';
  import TopMenu from './top-menu.vue';
  import { useUserStore } from '/@/store/auth/user-store';

  defineProps({
    placeholder: {
      type: String,
      default: '请选择',
    },
  });

  // 选中的顶级菜单
  const topMenuRef = ref<InstanceType<typeof TopMenu>>();
  // 二级菜单引用
  const recursionMenuRef = ref<InstanceType<typeof RecursionMenu>>();

  let currentRoute = useRoute();

  // 根据路由更新菜单展开和选中状态
  function updateSelectKeyAndOpenKey() {
    if (typeof currentRoute.name !== 'string') return;
    // 第一步，根据路由 更新选中 顶级菜单
    let parentList = useUserStore().menuParentIdListMap.get(String(currentRoute.name)) || [];
    if (parentList.length === 0) {
      topMenuRef.value?.updateSelectKey(currentRoute.name);
      return;
    }
    topMenuRef.value?.updateSelectKey(parentList[0].name);

    //第二步，根据路由 更新 二级菜单的selectKey和openKey
    recursionMenuRef.value?.updateSelectKeyAndOpenKey(parentList, currentRoute.name);
  }

  onMounted(updateSelectKeyAndOpenKey);

  //监听路由的变化，进行更新菜单展开项目
  watch(currentRoute, () => {
    updateSelectKeyAndOpenKey();
  });
</script>
<style scoped lang="less">
  .menu-container {
    display: flex;
    height: 100%;

    .top-menu {
      width: 114px;
      flex-shrink: 0;
    }

    .recursion-menu {
      min-width: 126px;
      flex: 1;
    }
  }
</style>
