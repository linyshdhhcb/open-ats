<!--
  * 顶部菜单
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <!--总共3部分：1、logo区域，包含 logo和名称; 2、菜单区域  ;3、用户操作区域-->
  <div class="header-main">
    <!-- 1、logo区域 -->
    <div class="logo" @click="onGoHome">
      <span aria-hidden="true" style="font-weight: 700; margin-inline: 8px; color: #4385ed">OA</span>
      <div class="title ats-logo title-light" v-if="sideMenuTheme === 'light'">{{ websiteName }}</div>
      <div class="title ats-logo title-dark" v-if="sideMenuTheme === 'dark'">{{ websiteName }}</div>
    </div>
    <!-- 2、菜单区域 -->
    <RecursionMenu ref="menuRef" />

    <!-- 3、用户操作区域 -->
    <div class="user-space">
      <div class="setting">
        <!---消息通知--->
        <HeaderMessage />
        <!---设置--->
        <a-button type="text" @click="showSetting" class="operate-icon" :aria-label="$t('setting.title')">
          <template #icon><setting-outlined /></template>
        </a-button>
      </div>
      <!---头像信息--->
      <div class="user-space-item">
        <HeaderAvatar />
      </div>
      <HeaderSettingEntry ref="headerSetting" />
    </div>
  </div>
</template>

<script setup lang="ts">
  import { computed, ref, watch } from 'vue';
  import { useRouter } from 'vue-router';
  import RecursionMenu from './recursion-menu.vue';
  import { HOME_PAGE_NAME } from '/@/constants/home-constants';
  import { useAppConfigStore } from '/@/store/system/app-config-store';
  import HeaderAvatar from '../header-user-space/header-avatar.vue';
  import HeaderSettingEntry from '../header-user-space/header-setting-entry.vue';
  import HeaderMessage from '../header-user-space/header-message.vue';
  import { theme } from 'ant-design-vue';

  // 设置
  const headerSetting = ref<InstanceType<typeof HeaderSettingEntry>>();
  function showSetting() {
    headerSetting.value?.show();
  }

  const websiteName = computed(() => useAppConfigStore().websiteName);
  const sideMenuTheme = computed(() => useAppConfigStore().sideMenuTheme);

  const props = defineProps({
    collapsed: {
      type: Boolean,
      required: false,
      default: false,
    },
  });

  const menuRef = ref<InstanceType<typeof RecursionMenu>>();

  watch(
    () => props.collapsed,
    (newValue) => {
      // 如果是展开菜单的话，重新获取更新菜单的展开项: openkeys和selectKeys
      if (!newValue) {
        menuRef.value?.updateSelectKeys();
      }
    }
  );

  const color = computed(() => {
    let isLight = useAppConfigStore().$state.sideMenuTheme === 'light';
    return {
      color: isLight ? '#001529' : '#FFFFFF',
      background: isLight ? '#FFFFFF' : '#001529',
    };
  });

  const router = useRouter();
  function onGoHome() {
    router.push({ name: HOME_PAGE_NAME });
  }

  const { useToken } = theme;
  const { token } = useToken();
</script>

<style lang="less" scoped>
  @color-border-secondary: v-bind('token.colorBorderSecondary');

  .header-main {
    display: flex;
    flex-direction: row;
    justify-content: flex-start;
    width: 100%;
    padding-left: 16px;
    height: 48px;
    z-index: 21;
    border-bottom: 1px solid @color-border-secondary;

    .logo {
      min-width: 192px;
      display: flex;
      flex-direction: row;
      justify-content: center;
      align-items: center;

      .title {
        font-size: 16px;
        font-weight: 600;
        margin-left: 8px;
      }
      .title-light {
        color: #001529;
      }
      .title-dark {
        color: #ffffff;
      }
    }

    .user-space {
      min-width: 208px;
      margin-left: auto;
      padding-right: 10px;
      color: v-bind('color.color');
      display: flex;
      flex-direction: row;
      vertical-align: middle;
      align-items: center;
      justify-content: flex-end;

      .setting {
        height: @header-user-height;
        line-height: @header-user-height;
        vertical-align: middle;
        display: flex;
        align-items: center;

        :deep(.ant-badge) {
          color: v-bind('color.color');
        }
      }
      .operate-icon {
        margin-left: 20px;
        color: v-bind('color.color');
      }

      .user-space-item {
        margin-left: 10px;
      }
    }
  }

  .header-main > :deep(.ant-menu-horizontal) {
    border-bottom: 0;
    flex: 1 1 0;
    min-width: 0;
  }

  @media (max-width: 480px) {
    .header-main {
      padding-left: 4px;

      .logo {
        min-width: 0;
        max-width: 35%;

        .title {
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;
        }
      }

      .user-space {
        min-width: 0;
        max-width: 48%;

        .operate-icon { margin-left: 4px; }
        .user-space-item { min-width: 0; }
        :deep(.header-trigger .name) {
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;
        }
      }
    }
  }
</style>
