<template>
  <a-modal :title="$ui('添加')" :width="700" :open="visibleFlag" @cancel="onClose" :maskClosable="false" :destroyOnClose="true">
    <a-form ref="formRef" :model="form" :rules="rules" :label-col="{ span: 5 }" :wrapper-col="{ span: 16 }">
      <a-form-item :label="$ui('标题')" name="title">
        <a-input style="width: 100%" v-model:value="form.title" :placeholder="$ui('标题')" />
      </a-form-item>
      <a-form-item :label="$ui('接收人')" name="receiverUserIdList">
        <a-button @click="selectReceiver" type="primary"> {{ $ui('选择接收人') }} </a-button>
        <div>{{ nameListString }}</div>
      </a-form-item>
      <a-form-item :label="$ui('消息类型')" name="messageType">
        <EnumSelect width="100%" v-model:value="form.messageType" :placeholder="$ui('请选择类型')" enum-name="MESSAGE_TYPE_ENUM" />
      </a-form-item>
      <a-form-item :label="$ui('推送内容')" name="content">
        <a-textarea style="width: 100%" v-model:value="form.content" :placeholder="$ui('推送内容')" />
      </a-form-item>
    </a-form>
    <template #footer>
      <a-space>
        <a-button @click="onClose">{{ $ui('取消') }}</a-button>
        <a-button type="primary" @click="onSubmit">{{ $ui('保存') }}</a-button>
      </a-space>
    </template>
  </a-modal>
  <MessageReceiverModal ref="receiverModalRef" @reloadList="addReceiverIdList" />
</template>
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import type { MessageRequest } from '/@/types/notification/message-types';
  import type { FormInstance } from 'ant-design-vue';
  import { nextTick, reactive, ref } from 'vue';
  import { message } from 'ant-design-vue';
  import { useLoading } from '/@/composables/use-loading';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import EnumSelect from '/@/components/common/enum-select.vue';
  import MessageReceiverModal from './message-receiver-modal.vue';
  import { USER_TYPE_ENUM } from '/@/constants/common-constants';
  import { messageApi } from '/@/api/notification/message-api';

  const pageLoading = useLoading();
  // ------------------------ 事件 ------------------------

  const emits = defineEmits<{ reloadList: [] }>();

  // ------------------------ 显示与隐藏 ------------------------
  // 是否显示
  const visibleFlag = ref(false);

  function show() {
    Object.assign(form, formDefault);
    nameListString.value = null;
    visibleFlag.value = true;
    nextTick(() => {
      formRef.value?.clearValidate();
    });
  }

  function onClose() {
    Object.assign(form, formDefault);
    visibleFlag.value = false;
  }

  // ------------------------ 表单 ------------------------

  // 组件ref
  const formRef = ref<FormInstance>();

  type MessageForm = Omit<MessageRequest, 'receiverUserId' | 'messageType'> & {
    receiverUserIdList: number[];
    messageType?: number;
  };

  const formDefault: MessageForm = {
    title: '',
    receiverUserIdList: Array<number>(),
    content: '',
    messageType: undefined,
    receiverUserType: USER_TYPE_ENUM.ADMIN_EMPLOYEE.value,
  };

  let form = reactive({ ...formDefault });

  const rules = {
    title: [{ required: true, get message() { return ui('标题 必填'); } }],
    content: [{ required: true, get message() { return ui('推送内容 必填'); } }],
    receiverUserIdList: [{ required: true, get message() { return ui('推送人 必填'); } }],
    messageType: [{ required: true, get message() { return ui('消息类型 必填'); } }],
  };

  const nameListString = ref<string | null>();
  function addReceiverIdList(idList: number[], nameList: string[]) {
    form.receiverUserIdList = idList;
    nameListString.value = nameList.join(',');
  }

  const receiverModalRef = ref<InstanceType<typeof MessageReceiverModal>>();
  function selectReceiver() {
    receiverModalRef.value?.showModal(form.receiverUserIdList);
  }

  // 点击确定，验证表单
  async function onSubmit() {
    try {
      if (!formRef.value) return;
      await formRef.value.validateFields();
      save();
    } catch (err) {
      message.error(ui('参数验证错误，请仔细填写表单数据!'));
    }
  }

  // 新建、编辑API
  async function save() {
    if (form.messageType == null || !form.receiverUserIdList.length) return;
    pageLoading.show();
    try {
      const messageList: MessageRequest[] = [];
      for (const userId of form.receiverUserIdList) {
        messageList.push({
          title: form.title,
          receiverUserId: userId,
          content: form.content,
          messageType: form.messageType,
          receiverUserType: USER_TYPE_ENUM.ADMIN_EMPLOYEE.value,
        });
      }
      await messageApi.sendMessages(messageList);
      message.success(ui('操作成功'));
      emits('reloadList');
      onClose();
    } catch (err) {
      errorReporter.captureError(err);
    } finally {
      pageLoading.hide();
    }
  }
  defineExpose({
    show,
  });
</script>
