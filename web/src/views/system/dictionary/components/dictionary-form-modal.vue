<!--
  * 字典表单 弹窗
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <a-modal :open="visible" :title="form.dictId ? '编辑字典' : '添加字典'" ok-text="确认" cancel-text="取消" @ok="onSubmit" @cancel="onClose">
    <br />
    <a-form ref="formRef" :model="form" :rules="rules" :label-col="{ span: 5 }" :wrapper-col="{ span: 19 }">
      <a-form-item label="字典编码" name="dictCode">
        <a-input v-model:value="form.dictCode" placeholder="请输入编码" />
      </a-form-item>
      <a-form-item label="字典名称" name="dictName">
        <a-input v-model:value="form.dictName" placeholder="请输入名称" />
      </a-form-item>

      <a-form-item label="备注" name="remark">
        <a-textarea v-model:value="form.remark" style="width: 100%; height: 100px; outline: none" />
      </a-form-item>
    </a-form>
  </a-modal>
</template>
<script setup lang="ts">
  import type { FormInstance } from 'ant-design-vue';
  import type { Dictionary } from '/@/types/system/dictionary-types';
  import { ref, reactive } from 'vue';
  import { message } from 'ant-design-vue';
  import { useLoading } from '/@/composables/use-loading';
  import { dictionaryApi } from '/@/api/system/dictionary-api';
  import { errorReporter } from '/@/utils/error-reporting-utils';

  const pageLoading = useLoading();

  // emit
  const emit = defineEmits(['reloadList']);

  //  组件
  const formRef = ref<FormInstance>();

  const formDefault = {
    dictId: undefined,
    dictCode: '',
    dictName: '',
    remark: '',
  };
  const form = reactive<Partial<Dictionary>>({ ...formDefault });
  const rules = {
    dictCode: [{ required: true, message: '请输入编码' }],
    dictName: [{ required: true, message: '请输入名称' }],
  };
  // 是否展示
  const visible = ref(false);

  function showModal(rowData?: Dictionary) {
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
          if (form.dictId) {
            await dictionaryApi.update(form);
          } else {
            await dictionaryApi.create(form);
          }
          message.success(`${form.dictName ? '修改' : '添加'}成功`);
          emit('reloadList');
          onClose();
        } catch (error) {
          errorReporter.captureError(error);
        } finally {
          pageLoading.hide();
        }
      })
      .catch(() => {
        message.error('参数验证错误，请仔细填写表单数据!');
      });
  }

  // ----------------------- 以下是暴露的方法内容 ------------------------
  defineExpose({
    showModal,
  });
</script>
