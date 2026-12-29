<!--
  * 第二列菜单区域
  * 
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <a-sub-menu :key="props.menuInfo.menuId.toString()">
    <template #icon>
      <component :is="$antIcons[props.menuInfo.icon ?? '']" />
    </template>
    <template #title>{{ $ui(props.menuInfo.menuName) }}</template>
    <template v-for="item in props.menuInfo.children" :key="item.menuId">
      <template v-if="item.visibleFlag">
        <template v-if="!item.children">
          <a-menu-item :key="item.menuId.toString()" @click="turnToPage(item)">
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
  const props = defineProps<{ menuInfo: MenuEntry }>();
  const emits = defineEmits(['turnToPage']);
  const turnToPage = (route: MenuEntry) => {
    emits('turnToPage', route);
  };
</script>
<style scoped lang="less">
  :deep(.ant-menu-item-selected) {
    border-right: 3px !important;
  }
</style>
