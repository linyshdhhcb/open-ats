<!--
  * 系统设置表单
  * 
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <a-modal :width="form.configKey === 'careers_site' ? 820 : 520" :open="visible" :title="form.configId ? $ui('编辑') : $ui('添加')" :ok-text="$ui('确认')" :cancel-text="$ui('取消')" @ok="onSubmit" @cancel="onClose">
    <a-form ref="formRef" :model="form" :rules="rules" :label-col="{ span: 5 }">
      <a-form-item :label="$ui('参数Key')" name="configKey">
        <a-input :disabled="form.configKey === 'careers_site' && !!form.configId" v-model:value="form.configKey" :placeholder="$ui('请输入参数Key')" />
      </a-form-item>
      <a-form-item :label="$ui('参数名称')" name="configName">
        <a-input v-model:value="form.configName" :placeholder="$ui('请输入参数名称')" />
      </a-form-item>
      <a-form-item :label="$ui('参数值')" name="configValue">
        <CareersEditor v-if="form.configKey === 'careers_site'" v-model="form.configValue" />
        <a-input v-else v-model:value="form.configValue" :placeholder="$ui('请输入参数值')" />
      </a-form-item>
      <a-form-item :label="$ui('备注')" name="remark">
        <textarea v-model="form.remark" style="width: 100%; height: 100px; outline: none"></textarea>
      </a-form-item>
    </a-form>
  </a-modal>
</template>
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import CareersEditor from './careers-editor.vue';
  import type { FormInstance } from 'ant-design-vue';
  import type { ConfigItem } from '/@/types/system/config-types';
  import { message } from 'ant-design-vue';
  import { reactive, ref } from 'vue';
  import { configApi } from '/@/api/system/config-api';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import { useLoading } from '/@/composables/use-loading';

  const pageLoading = useLoading();

  // emit
  const emit = defineEmits(['reloadList']);

  //  组件
  const formRef = ref<FormInstance>();

  const formDefault = {
    configId: undefined,
    configKey: '',
    configName: '',
    configValue: '',
    remark: '',
  };
  const form = reactive<Partial<ConfigItem>>({ ...formDefault });
  const rules = {
    configKey: [{ required: true, get message() { return ui('请输入参数key'); } }],
    configName: [{ required: true, get message() { return ui('请输入参数名称'); } }],
    configValue: [{ required: true, get message() { return ui('请输入参数值'); } }],
  };
  // 是否展示
  const visible = ref(false);

  function showModal(rowData?: ConfigItem) {
    Object.assign(form, formDefault);
    if (rowData) {
      Object.assign(form, rowData);
    }
    visible.value = true;
  }

  function onClose() {
    Object.assign(form, formDefault);
    visible.value = false;
  }

  function onSubmit() {
    formRef.value
      ?.validate()
      .then(async () => {
        pageLoading.show();
        try {
          if (form.configId) {
            await configApi.update(form);
          } else {
            await configApi.create(form);
          }
          message.success(`${form.configId ? '修改' : '添加'}成功`);
          emit('reloadList');
          onClose();
        } catch (error) {
          errorReporter.captureError(error);
        } finally {
          pageLoading.hide();
        }
      })
      .catch(() => {
        message.error(ui('参数验证错误，请仔细填写表单数据!'));
      });
  }

  defineExpose({
    showModal,
  });
</script>
