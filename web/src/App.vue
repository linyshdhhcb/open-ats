<!--
  * 主应用页面
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->

<template>
  <a-config-provider
    :locale="antdLocale"
    :theme="{
      algorithm: themeAlgorithm,
      token: {
        colorPrimary: themeColors[colorIndex].primaryColor,
        colorLink: themeColors[colorIndex].primaryColor,
        colorLinkActive: themeColors[colorIndex].activeColor,
        colorLinkHover: themeColors[colorIndex].hoverColor,
        colorIcon: themeColors[colorIndex].primaryColor,
        borderRadius: borderRadius,
      },
      components: componentTheme,
    }"
  >
    <!---全局loading--->
    <a-spin :spinning="spinning" :tip="$ui('加载中…')" size="large">
      <!--- 路由 -->
      <RouterView />
    </a-spin>
  </a-config-provider>
</template>

<script setup lang="ts">
  import { useI18n } from 'vue-i18n';
  import dayjs from 'dayjs';
  import { computed, watchEffect } from 'vue';
  import { messages } from './i18n';
  import { useAppConfigStore } from '/@/store/system/app-config-store';
  import { useSpinStore } from '/@/store/ui/spin-store';
  import { ConfigProvider as AConfigProvider, Spin as ASpin, theme } from 'ant-design-vue';
  import { themeColors } from '/@/styles/theme-colors';

  const { locale } = useI18n();
  const antdLocale = computed(() => messages[locale.value as keyof typeof messages].antdLocale);
  const dayjsLocale = computed(() => messages[locale.value as keyof typeof messages].dayjsLocale);
  watchEffect(() => dayjs.locale(dayjsLocale.value));

  // 全局loading
  let spinStore = useSpinStore();
  const spinning = computed(() => spinStore.loading);
  // 主题颜色
  const colorIndex = computed(() => {
    return useAppConfigStore().colorIndex;
  });
  const componentTheme = computed(() => {
    const colors = themeColors[colorIndex.value];
    return {
      Button: { colorLink: colors.primaryColor, colorLinkActive: colors.activeColor, colorLinkHover: colors.hoverColor },
      Icon: { colorIcon: colors.primaryColor },
    };
  });
  // 主题
  const themeAlgorithm = computed(() => {
    let themeArray = [];
    themeArray.push(useAppConfigStore().darkModeFlag ? theme.darkAlgorithm : theme.defaultAlgorithm);
    if (useAppConfigStore().compactFlag) {
      themeArray.push(theme.compactAlgorithm);
    }
    return themeArray;
  });
  // 圆角
  const borderRadius = computed(() => {
    return useAppConfigStore().borderRadius;
  });

  const { useToken } = theme;
  const { token } = useToken();
</script>
<style lang="less">
  @color-bg-container: v-bind('token.colorBgContainer');

  :deep(.ant-table-column-sorters) {
    align-items: flex-start !important;
  }

  .ats-query-form {
    background-color: @color-bg-container;
    padding: 5px 10px;
    margin-bottom: 10px;
  }
</style>
