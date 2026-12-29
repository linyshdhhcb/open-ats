<!--
  *  员工 修改密码的 显示密码弹窗
  * 
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <a-modal v-model:open="visible" :zIndex="9999" :width="500" :title="$ui('提示')" :closable="false" :maskClosable="false">
    <!--  -->
    <ul>
      <li>{{ $ui('登录名:') }} {{ showLoginName }}</li>
      <li>{{ $ui('密码:') }} {{ showLoginPassword }}</li>
    </ul>
    <template #footer>
      <a-button
        type="primary"
        class="account-copy"
        :data-clipboard-text="`登录名：${showLoginName} 
密码：${showLoginPassword}`"
        size="middle"
        @click="copy"
        >{{ $ui('复制密码并关闭') }}</a-button
      >
    </template>
  </a-modal>
</template>
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import { message } from 'ant-design-vue';
  import Clipboard from 'clipboard';
  import { ref } from 'vue';

  let visible = ref(false); // 是否展示抽屉
  let showLoginName = ref(''); //登录名
  let showLoginPassword = ref(''); //登录密码

  function copy() {
    handleCopy();
    visible.value = false;
  }
  function showModal(loginName: string, loginPassword: string) {
    visible.value = true;
    showLoginName.value = loginName;
    showLoginPassword.value = loginPassword;
  }
  function handleCopy() {
    let clipboard = new Clipboard('.account-copy');
    clipboard.on('success', () => {
      message.info(ui('复制成功'));
      console.log('复制成功');
      //  释放内存
      clipboard.destroy();
    });
    clipboard.on('error', () => {
      // 不支持复制
      message.error(ui('浏览器不支持复制，请您手动选择复制'));
      // 释放内存
      clipboard.destroy();
    });
  }
  defineExpose({
    showModal,
  });
</script>
<style lang="less" scoped>
  ul {
    margin: 0;
    padding: 0;
    list-style: none;
    padding-left: 32%;
    li {
      font-weight: bold;
      font-size: 16px;
    }
  }
</style>
>
