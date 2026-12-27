<!--
  * 文件预览 弹窗
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
  *
-->
<template>
  <div class="container">
    <a-image
      v-if="previewUrl"
      class="img-prev"
      :style="{ display: 'none' }"
      :preview="{
        visible: true,
        onVisibleChange: setVisible,
      }"
      :src="previewUrl"
    />
  </div>
</template>

<script setup lang="ts">
  import { useFilePreview } from '/@/composables/use-private-image';

  const { previewUrl, showPreview, closePreview } = useFilePreview();
  const setVisible = (value: boolean) => {
    if (!value) closePreview();
  };

  defineExpose({
    showPreview,
  });
</script>

<style lang="less" scoped>
  .container {
    display: flex;
    justify-content: center;
    align-items: center;
  }
</style>
