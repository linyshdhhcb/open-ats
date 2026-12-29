<!--
  * 403 无权限 页面
  * 
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <a-result status="403" :title="$ui('对不起，您没有权限访问此内容')">
    <template #extra>
      <a-button type="primary" @click="goHome">{{ $ui('返回首页') }}</a-button>
    </template>
  </a-result>
</template>
<script setup lang="ts">
  import { useRouter } from 'vue-router';
  import { HOME_PAGE_NAME } from '/@/constants/home-constants';

  const router = useRouter();
  function goHome() {
    router.push({ name: HOME_PAGE_NAME });
  }
</script>
