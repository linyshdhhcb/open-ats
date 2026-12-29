<!--
  * 传统菜单-递归菜单
  * 
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <a-sub-menu :key="menuInfo.menuId">
    <template #icon>
      <component :is="$antIcons[menuInfo.icon ?? '']" />
    </template>
    <template #title>{{ $ui(menuInfo.menuName) }}</template>
    <template v-for="item in menuInfo.children" :key="item.menuId">
      <template v-if="item.visibleFlag && !item.disabledFlag">
        <template v-if="!item.children">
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
  </a-sub-menu>
</template>
<script setup lang="ts">
  import type { MenuEntry } from '/@/types/permission/menu-types';
  defineProps<{ menuInfo: MenuEntry }>();

  const emits = defineEmits(['turnToPage']);
  const turnToPage = (menu: MenuEntry) => {
    emits('turnToPage', menu);
  };
</script>
