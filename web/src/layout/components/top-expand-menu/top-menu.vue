<!--
  * 第一列菜单
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <div class="top-menu-container">
    <!-- 一级菜单展示 -->
    <a-menu :selectedKeys="selectedKeys" mode="horizontal" theme="dark">
      <template v-for="item in menuTree" :key="item.menuId">
        <template v-if="item.visibleFlag">
          <a-menu-item :key="item.menuId.toString()" @click="onSelectMenu(item)">
            <template #icon>
              <component :is="$antIcons[item.icon ?? '']" />
            </template>
            {{ $ui(item.menuName) }}
          </a-menu-item>
        </template>
      </template>
    </a-menu>
  </div>
</template>
<script setup lang="ts">
  import type { MenuEntry } from '/@/types/permission/menu-types';
  import find from 'lodash/find.js';
  import isEmpty from 'lodash/isEmpty.js';
  import { computed, ref } from 'vue';
  import { MENU_TYPE_ENUM } from '/@/constants/permission/menu-constants';
  import { router } from '/@/router';
  import { useUserStore } from '/@/store/auth/user-store';

  import menuEmitter from './top-expand-menu-mitt';

  const menuTree = computed(() => useUserStore().getMenuTree || []);

  const props = defineProps({
    collapsed: {
      type: Boolean,
      default: false,
    },
  });
  // 展开菜单的顶级目录名字适配，只展示两个字为好

  // 选中的顶级菜单
  const selectedKeys = ref<string[]>([]);

  // 选中菜单，页面跳转
  function onSelectMenu(menuItem: MenuEntry) {
    selectedKeys.value = [menuItem.menuId.toString()];
    if (menuItem.menuType === MENU_TYPE_ENUM.MENU.value && (isEmpty(menuItem.children) || menuItem.children?.every((e) => !e.visibleFlag))) {
      useUserStore().deleteKeepAliveIncludes(menuItem.menuId.toString());
      router.push({ name: menuItem.menuId.toString() });
    }
    menuEmitter.emit('selectTopMenu', menuItem);
  }

  // 更新选中的菜单
  function updateSelectKey(key: string) {
    selectedKeys.value = [key];
    let selectMenu = find(menuTree.value, { menuId: Number(key) });
    if (selectMenu) {
      menuEmitter.emit('selectTopMenu', selectMenu);
    }
  }

  defineExpose({ updateSelectKey });

  // 动态计算当前导航宽度
  let hasSideMenu = ref(false);
  menuEmitter.on('sideMenuChange', (data) => {
    hasSideMenu.value = data;
  });

  const menuInfo = computed(() => {
    let width = '100vw';
    let right = '-100vw';
    if (hasSideMenu.value) {
      if (props.collapsed) {
        width = 'calc(100vw - 80px)';
        right = 'calc(-100vw + 80px)';
      } else {
        width = 'calc(100vw - 180px)';
        right = 'calc(-100vw + 180px)';
      }
    }
    return {
      width,
      right,
    };
  });
</script>
<style scoped lang="less">
  .top-menu {
    position: absolute;
    transition:
      all 0.2s,
      background 0s;
    top: 0;
    right: v-bind('menuInfo.right');
    width: v-bind('menuInfo.width');
    flex-shrink: 0;
  }
  //.ant-menu-dark {
  //  background: #1677ff;
  //  color: #fff;
  //}
  //.ant-menu-light {
  //  background: #1677ff;
  //  color: #fff;
  //}
  :deep(.ant-menu-item-selected) {
    background: #0958d9 !important;
    color: #fff !important;
  }
  .top-menu-container {
    height: 100%;
  }
  .logo {
    height: @header-user-height;
    line-height: @header-user-height;
    padding: 0px 15px 0px 15px;
    width: 100%;
    z-index: 100;
    display: flex;
    justify-content: space-between;
    align-items: center;
    cursor: pointer;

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
