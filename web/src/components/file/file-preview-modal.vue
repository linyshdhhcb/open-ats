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
      class="img-prev"
      :style="{ display: 'none' }"
      :preview="{
        visible,
        onVisibleChange: setVisible,
      }"
      :src="previewUrl"
    />
  </div>
</template>

<script setup lang="ts">
  import type { UploadedFile } from '/@/types/file/file-types';
  import { ref } from 'vue';
  import { fileApi } from '/@/api/file/file-api';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import { useLoading } from '/@/composables/use-loading';

  const pageLoading = useLoading();

  const imgFileType = ['jpg', 'jpeg', 'png', 'gif'];
  const previewUrl = ref<string>();

  function showPreview(fileItem: UploadedFile) {
    if (!fileItem.fileUrl) {
      (async () => {
        pageLoading.show();
        try {
          let res = await fileApi.getUrl(fileItem.fileKey);
          fileItem.fileUrl = res.data;
          showFile(fileItem);
        } catch (e) {
          errorReporter.captureError(e);
        } finally {
          pageLoading.hide();
        }
      })();
    } else {
      showFile(fileItem);
    }
  }

  const visible = ref(false);
  const setVisible = (value: boolean) => {
    visible.value = value;
  };

  function showFile(fileItem: UploadedFile) {
    if (isImg(fileItem.fileType)) {
      previewUrl.value = fileItem.fileUrl;
      setVisible(true);
      return;
    }
    fileApi.download(fileItem.fileKey);
  }

  // 判断图片类型
  function isImg(fileType: string) {
    return imgFileType.includes(fileType);
  }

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
