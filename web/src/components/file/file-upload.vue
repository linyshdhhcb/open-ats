<!--
  * 文件上传
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
  *
-->
<template>
  <div class="clearfix">
    <a-upload
      :multiple="props.multiple"
      :accept="props.accept"
      :before-upload="beforeUpload"
      :customRequest="customRequest"
      :file-list="uploadItems"
      :headers="{ Authorization: 'Bearer ' + useUserStore().getToken }"
      :list-type="listType"
      @change="handleChange"
      @preview="showPreview"
      
    >
      <div v-if="fileList.length < props.maxUploadSize">
        <template v-if="listType === 'picture-card'">
          <PlusOutlined />
          <div class="ant-upload-text">
            {{ buttonText }}
          </div>
        </template>
        <template v-if="listType === 'text'">
          <a-button>
            <upload-outlined />
            {{ buttonText }}
          </a-button>
        </template>
      </div>
    </a-upload>
    <a-modal :footer="null" :open="!!previewUrl" @cancel="closePreview">
      <img v-if="previewUrl" :src="previewUrl" :alt="$ui('文件预览')" style="width: 100%" />
    </a-modal>
  </div>
</template>
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import type { UploadedFile } from '/@/types/file/file-types';
  import { computed, ref, watch, type PropType } from 'vue';
  import { Modal } from 'ant-design-vue';
  import { fileApi } from '/@/api/file/file-api';
  import { useUserStore } from '/@/store/auth/user-store';
  import { useLoading } from '/@/composables/use-loading';
  import { useFilePreview, useFileThumbnails } from '/@/composables/use-private-image';
  import { FILE_FOLDER_TYPE_ENUM } from '/@/constants/file/file-enums';
  import { errorReporter } from '/@/utils/error-reporting-utils';

  const pageLoading = useLoading();
  const props = defineProps({
    buttonText: {
      type: String,
      default: '点击上传附件',
    },
    defaultFileList: {
      type: Array as PropType<UploadedFile[]>,
      default: () => [],
    },
    multiple: {
      type: Boolean,
      default: false,
    },
    // 最多上传文件数量
    maxUploadSize: {
      type: Number,
      default: 10,
    },
    maxSize: {
      type: Number,
      default: 10,
    },
    // 上传的文件类型
    accept: {
      type: String,
      default: '',
    },
    // 文件上传类型
    folder: {
      type: Number,
      default: FILE_FOLDER_TYPE_ENUM.COMMON.value,
    },
    // 上传列表的内建样式，支持三种基本样式 text, picture 和 picture-card
    listType: {
      type: String,
      default: 'picture-card',
    },
  });

  const { previewUrl, showPreview, closePreview } = useFilePreview();
  const fileList = ref<UploadedFile[]>([]);
  const thumbnails = useFileThumbnails(() => props.listType === 'text' ? [] : fileList.value);
  const uploadItems = computed(() =>
    fileList.value.map(({ fileId, fileKey, fileName, fileType }) => ({
      uid: String(fileId), name: fileName, fileId, fileKey, fileType, thumbUrl: thumbnails.value.get(fileKey),
    }))
  );

  watch(
    () => props.defaultFileList.slice(),
    (value) => {
      closePreview();
      fileList.value = value;
    },
    {
      immediate: true,
    }
  );

  const customRequest = async (options: { file: File }) => {
    pageLoading.show();
    try {
      const formData = new FormData();
      formData.append('file', options.file);
      let res = await fileApi.upload(formData, props.folder);
      fileList.value.push(res.data);
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      pageLoading.hide();
    }
  };

  function handleChange(info: { file: { status?: string; fileId?: number } }) {
    let fileStatus = info.file.status;
    let file = info.file;
    if (fileStatus === 'removed') {
      let index = fileList.value.findIndex((e) => e.fileId === file.fileId);
      if (index !== -1) {
        closePreview();
        fileList.value.splice(index, 1);
      }
    }
  }

  function beforeUpload(file: File, files: File[]) {
    if (fileList.value.length + files.length > props.maxUploadSize) {
      showErrorMsgOnce(`最多支持上传 ${props.maxUploadSize} 个文件哦！`);
      return false;
    }

    if (props.accept) {
      const suffixIndex = file.name.lastIndexOf('.');
      const fileSuffix = file.name.substring(suffixIndex <= -1 ? 0 : suffixIndex);
      if (props.accept.indexOf(fileSuffix) === -1) {
        showErrorMsgOnce(`只支持上传 ${props.accept.replaceAll(',', ' ')} 格式的文件`);
        return false;
      }
    }

    const isLimitSize = file.size / 1024 / 1024 < props.maxSize;
    if (!isLimitSize) {
      showErrorMsgOnce(`单个文件大小必须小于 ${props.maxSize} Mb`);
    }
    return isLimitSize;
  }

  const showErrorModalFlag = ref(true);
  const showErrorMsgOnce = (content: string) => {
    if (showErrorModalFlag.value) {
      Modal.error({
        get title() { return ui('提示'); },
        content: content,
        okType: 'danger',
        centered: true,
        onOk() {
          showErrorModalFlag.value = true;
        },
      });
      showErrorModalFlag.value = false;
    }
  };

</script>
<style lang="less" scoped>
  :deep(.ant-upload-picture-card-wrapper) {
    display: flex;
  }
</style>
