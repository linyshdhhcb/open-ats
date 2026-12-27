<!--
  * 头部一整行
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <a-space :size="10">
    <div class="setting">
      <!---消息通知--->
      <HeaderMessage />
      <!---国际化--->
      <!-- <a-button type="text" @click="showSetting" class="operate-icon">
        <template #icon><switcher-outlined /></template>
        i18n
      </a-button> -->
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
  </a-space>
</template>

<script setup lang="ts">
  import HeaderAvatar from './header-avatar.vue';
  import HeaderSettingEntry from './header-setting-entry.vue';
  import HeaderMessage from './header-message.vue';
  import { ref } from 'vue';
  import { theme } from 'ant-design-vue';

  // 设置
  const headerSetting = ref<InstanceType<typeof HeaderSettingEntry>>();
  function showSetting() {
    headerSetting.value?.show();
  }

  const { useToken } = theme;
  const { token } = useToken();
</script>

<style lang="less" scoped>
  .user-space-item {
    height: 100%;
    color: inherit;
    padding: 0 12px;
    cursor: pointer;
    align-self: center;

    a {
      color: inherit;

      i {
        font-size: 16px;
      }
    }
  }

  .user-space-item:hover {
    color: v-bind('token.colorPrimary');
    background-color: @hover-bg-color !important;
  }

  .setting {
    height: @header-user-height;
    line-height: @header-user-height;
    vertical-align: middle;
    display: flex;
    align-items: center;
  }
  .operate-icon {
    margin-left: 20px;
  }
</style>
