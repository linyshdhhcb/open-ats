<!--
  *  定期强制修改密码
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <a-modal :open="visible" width="620px" :footer="null" :bodyStyle="{ height: '420px' }" title="" :closable="false" :maskClosable="true">
    <a-alert style="width: 550px" :message="$ui('根据《网络安全法》和《数据安全法》要求，需要定期修改密码保障数据安全！')" type="warning" show-icon />
    <PasswordForm @on-success="refresh" />
  </a-modal>
</template>
<script setup lang="ts">
  import { computed } from 'vue';
  import PasswordForm from '/@/components/auth/password-form.vue';
  import { useUserStore } from '/@/store/auth/user-store';
  import { loginApi } from '/@/api/auth/login-api';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import { useLoading } from '/@/composables/use-loading';

  const pageLoading = useLoading();

  /**
   * 修改密码弹窗
   */
  const visible = computed(() => {
    return useUserStore().$state.needUpdatePwdFlag;
  });

  /**
   * 刷新
   */
  async function refresh() {
    try {
      pageLoading.show();
      //获取登录用户信息
      const res = await loginApi.getLoginInfo();
      //更新用户信息到pinia
      useUserStore().setUserLoginInfo(res.data);
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      pageLoading.hide();
    }
  }
</script>
