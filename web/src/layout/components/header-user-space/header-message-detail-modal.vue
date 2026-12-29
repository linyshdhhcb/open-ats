<template>
  <a-modal v-model:open="showFlag" :cancelText="null" :width="800" :title="$ui('消息内容')" :closable="false" :maskClosable="false" :destroyOnClose="true" @ok="showFlag = false">
    <a-descriptions bordered :column="2" size="small">
      <a-descriptions-item :labelStyle="{ width: '80px' }" :span="1" :label="$ui('类型')"
        >{{ $enumPlugin.getDescByValue('MESSAGE_TYPE_ENUM', messageDetail.messageType) }}
      </a-descriptions-item>
      <a-descriptions-item :labelStyle="{ width: '120px' }" :span="1" :label="$ui('发送时间')">{{ messageDetail.createTime }}</a-descriptions-item>
      <a-descriptions-item :labelStyle="{ width: '80px' }" :span="2" :label="$ui('标题')">{{ messageDetail.title }}</a-descriptions-item>
      <a-descriptions-item :labelStyle="{ width: '80px' }" :span="2" :label="$ui('内容')">
        <pre>{{ messageDetail.content }}</pre>
      </a-descriptions-item>
    </a-descriptions>
    <template #footer>
      <a-button  type="primary"  @click="showFlag = false">{{ $ui('关闭') }}</a-button>
    </template>
  </a-modal>
</template>
<script setup lang="ts">
  import type { MessageItem } from '/@/types/notification/message-types';
  import { reactive, ref } from 'vue';
  import { messageApi } from '/@/api/notification/message-api';

  const emit = defineEmits(['refresh']);

  const messageDetail = reactive({
    messageType: '',
    title: '',
    content: '',
    createTime: '',
  });

  const showFlag = ref(false);

  function show(data: MessageItem) {
    Object.assign(messageDetail, data);
    showFlag.value = true;
    read(data);
  }

  async function read(message: MessageItem) {
    if (!message.readFlag) {
      await messageApi.updateReadFlag(message.messageId);
      emit('refresh');
    }
  }

  defineExpose({ show });
</script>
