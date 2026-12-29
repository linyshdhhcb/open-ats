<!--
  * 递归菜单
  * 
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <div class="recursion-container" v-show="topMenu.children && topMenu.children.length > 0">
    <!-- 顶部顶级菜单名称 -->
    <div class="top-menu">
      <span class="ant-menu">{{ $ui(topMenu.menuName) }}</span>
    </div>
    <!-- 次级菜单展示 -->
    <div class="bottom-menu">
      <a-menu  :selectedKeys="selectedKeys" :openKeys="openKeys" mode="inline">
        <template v-for="item in topMenu.children" :key="item.menuId">
          <template v-if="item.visibleFlag">
            <template v-if="$lodash.isEmpty(item.children)">
              <a-menu-item :key="item.menuId.toString()" @click="turnToPage(item)">
                <template #icon v-if="item.icon">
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
    </div>
  </div>
</template>
<script setup lang="ts">
  import type { MenuEntry } from '/@/types/permission/menu-types';
  import { ref } from 'vue';
  import SubMenu from './sub-menu.vue';
  import { router } from '/@/router';
  import map from 'lodash/map.js';
  import menuEmitter from './side-expand-menu-mitt';
  import { useUserStore } from '/@/store/auth/user-store';
  import { theme } from 'ant-design-vue';

  // 选中的顶级菜单
  const topMenu = ref<Partial<MenuEntry>>({});
  menuEmitter.on('selectTopMenu', onSelectTopMenu);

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

  // 页面跳转
  function turnToPage(route: MenuEntry) {
    useUserStore().deleteKeepAliveIncludes(route.menuId.toString());
    router.push({ name: route.menuId.toString() });
  }

  defineExpose({ updateSelectKeyAndOpenKey });

  const { useToken } = theme;
  const { token } = useToken();
</script>
<style scoped lang="less">
  @color-bg-container: v-bind('token.colorBgContainer');
  @color-border-secondary: v-bind('token.colorBorderSecondary');

  .recursion-container {
    height: 100vh;
    background-color: @color-bg-container;
  }
  .recursion-container ::-webkit-scrollbar { width: 0 !important }

  .bottom-menu{
    overflow: auto;
    display: flex;
    height: 90%;
    color: #515a6e;
  }
  .top-menu {
    overflow: hidden;
    display: flex;
    align-items: center;
    justify-content: center;
    height: @header-user-height;
    font-size: 16px;
    border-bottom: 1px solid  @color-border-secondary;
    border-right: 1px solid  @color-border-secondary;
  }
</style>
