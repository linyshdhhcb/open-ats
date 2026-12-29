<!--
  * 登录与密码策略
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <!---------- 登录与密码策略表单 begin ----------->
  <a-card :title="$ui('登录与密码策略')">
    <a-form
      :model="form"
      :rules="rules"
      ref="formRef"
      style="width: 100%"
      :label-col="{ span: 6 }"
      :wrapper-col="{ span: 18 }"
      autocomplete="off"
      class="ats-query-form"
    >
      <a-form-item
        :label="$ui('配置双因子登录模式')"
        class="ats-query-form-item"
        :extra="$ui('在用户登录时，需要同时提供用户名和密码以及其他形式的身份验证信息，例如短信验证码等')"
      >
        <a-switch v-model:checked="form.twoFactorLoginEnabled" :checked-children="$ui('开启 ')" :un-checked-children="$ui('关闭 ')" />
      </a-form-item>
      <a-form-item
        :label="$ui('最大连续登录失败次数')"
        class="ats-query-form-item"
        :extra="$ui('连续登录失败超过一定次数，则需要锁定；默认5次；0则不锁定；')"
        name="loginFailMaxTimes"
      >
        <a-input-number :min="0" :max="10" v-model:value="form.loginFailMaxTimes" :placeholder="$ui('最大连续登录失败次数')" :addon-after="$ui('次')" />
      </a-form-item>
      <a-form-item
        name="loginFailLockMinutes"
        :label="$ui('连续登录失败锁定分钟')"
        class="ats-query-form-item"
        :extra="$ui('连续登录失败锁定的时间；默认30分钟，0则不锁定')"
      >
        <a-input-number :min="0" v-model:value="form.loginFailLockMinutes" :placeholder="$ui('连续登录失败锁定时分钟')" :addon-after="$ui('分钟')" />
      </a-form-item>
      <a-form-item
        name="loginActiveTimeoutMinutes"
        :label="$ui('登录后无操作自动退出的分钟')"
        class="ats-query-form-item"
        :extra="$ui('如：登录1小时没操作自动退出当前登录状态；默认30分钟')"
      >
        <a-input-number :min="-1" v-model:value="form.loginActiveTimeoutMinutes" :placeholder="$ui('登录后无操作自动退出的分钟')" :addon-after="$ui('分钟')" />
      </a-form-item>
      <a-form-item
        :label="$ui('开启密码复杂度')"
        class="ats-query-form-item"
        :extra="$ui('密码长度为8-20位且必须包含字母、数字、特殊符号（如：@#$%^&*()_+-=）等三种字符')"
      >
        <a-switch v-model:checked="form.passwordComplexityEnabled" :checked-children="$ui('开启 ')" :un-checked-children="$ui('关闭 ')" />
      </a-form-item>
      <a-form-item
        name="regularChangePasswordMonths"
        :label="$ui('定期修改密码时间间隔')"
        class="ats-query-form-item"
        :extra="$ui('定期修改密码时间间隔，默认3个月')"
      >
        <a-input-number :min="-1" :max="6" v-model:value="form.regularChangePasswordMonths" :placeholder="$ui('定期修改密码时间间隔')" :addon-after="$ui('月')" />
      </a-form-item>
      <a-form-item
        name="regularChangePasswordNotAllowRepeatTimes"
        :label="$ui('定期修改密码不允许重复次数')"
        class="ats-query-form-item"
        :extra="$ui('定期修改密码不允许重复次数，默认：3次以内密码不能相同')"
      >
        <a-input-number
          :min="-1"
          :max="6"
          v-model:value="form.regularChangePasswordNotAllowRepeatTimes"
          :placeholder="$ui('相同密码不允许重复次数')"
          :addon-after="$ui('次')"
        />
      </a-form-item>
      <a-form-item
        :label="$ui('文件安全检测')"
        class="ats-query-form-item"
        :extra="$ui('对文件类型、恶意文件进行检测；（具体请看后端： SecurityFileService 类 checkFile 方法 ）')"
      >
        <a-switch v-model:checked="form.fileDetectFlag" :checked-children="$ui('开启 ')" :un-checked-children="$ui('关闭 ')" />
      </a-form-item>
      <a-form-item
        name="maxUploadFileSizeMb"
        :label="$ui('上传文件大小限制')"
        class="ats-query-form-item"
        :extra="$ui('上传文件大小限制，默认 50 mb ( 0 表示不限制)')"
      >
        <a-input-number :min="0" v-model:value="form.maxUploadFileSizeMb" :placeholder="$ui('上传文件大小限制')" :addon-after="$ui('mb(兆)')" />
      </a-form-item>
      <br />
      <a-form-item :wrapper-col="{ span: 14, offset: 6 }">
        <a-button type="primary" style="margin-right: 20px" @click.prevent="onSubmit">{{ $ui('保存配置') }}</a-button>
        <a-button style="margin-right: 20px" @click="reset">{{ $ui('恢复三级等保默认配置') }}</a-button>
        <a-button danger @click="clear">{{ $ui('清除所有配置') }}</a-button>
      </a-form-item>
    </a-form>
  </a-card>
  <!---------- 请求参数加密 end ----------->
</template>
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import type { FormInstance } from 'ant-design-vue';
  import { onMounted, reactive, ref } from 'vue';
  import { securityPolicyApi } from '/@/api/system/security-policy-api';
  import { useLoading } from '/@/composables/use-loading';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import { message, Modal } from 'ant-design-vue';

  const pageLoading = useLoading();

  // 三级等保的默认值
  const protectDefaultValues = {
    // 连续登录失败次数则锁定
    loginFailMaxTimes: 5,
    // 连续登录失败锁定分钟
    loginFailLockMinutes: 30,
    // 最低活跃时间分钟
    loginActiveTimeoutMinutes: 30,
    // 密码复杂度
    passwordComplexityEnabled: true,
    // 定期修改密码时间间隔 月份
    regularChangePasswordMonths: 3,
    // 定期修改密码不允许重复次数，默认：3次以内密码不能相同
    regularChangePasswordNotAllowRepeatTimes: 3,
    // 开启双因子登录
    twoFactorLoginEnabled: true,
    // 文件检测，默认：不开启
    fileDetectFlag: true,
    // 文件大小限制，单位 mb ，(默认：50 mb)
    maxUploadFileSizeMb: 50,
  };

  // 三级等保的不保护的默认值
  const noProtectDefaultValues = {
    // 连续登录失败次数则锁定
    loginFailMaxTimes: 0,
    // 连续登录失败锁定分钟
    loginFailLockMinutes: 0,
    // 最低活跃时间分钟
    loginActiveTimeoutMinutes: 0,
    // 密码复杂度
    passwordComplexityEnabled: false,
    // 定期修改密码时间间隔 月份
    regularChangePasswordMonths: 0,
    // 定期修改密码不允许重复次数，
    regularChangePasswordNotAllowRepeatTimes: 0,
    // 开启双因子登录
    twoFactorLoginEnabled: false,
    // 文件大小限制，单位 mb ，
    maxUploadFileSizeMb: 0,
  };

  // 登录与密码策略表单
  const form = reactive({
    ...protectDefaultValues,
  });

  const rules = {
    loginFailMaxTimes: [{ required: true, get message() { return ui('请输入 最大连续登录失败次数'); } }],
    loginFailLockMinutes: [{ required: true, get message() { return ui('请输入 连续登录失败锁定分钟'); } }],
    loginActiveTimeoutMinutes: [{ required: true, get message() { return ui('请输入 最低活跃时间分钟'); } }],
    regularChangePasswordMonths: [{ required: true, get message() { return ui('请输入 定期修改密码时间间隔'); } }],
    regularChangePasswordNotAllowRepeatTimes: [{ required: true, get message() { return ui('请输入 定期修改密码时间间隔'); } }],
    maxUploadFileSizeMb: [{ required: true, get message() { return ui('请输入 上传文件大小限制'); } }],
  };

  //获取配置
  async function getConfig() {
    pageLoading.show();
    try {
      let res = await securityPolicyApi.getDetail();
      if (!res.data) {
        message.warn('当前未配置三级等保');
        return;
      }
      let json = JSON.parse(res.data);
      form.loginFailMaxTimes = json.loginFailMaxTimes;
      form.loginFailLockMinutes = json.loginFailLockMinutes;
      form.loginActiveTimeoutMinutes = json.loginActiveTimeoutMinutes;
      form.passwordComplexityEnabled = json.passwordComplexityEnabled;
      form.regularChangePasswordMonths = json.regularChangePasswordMonths;
      form.regularChangePasswordNotAllowRepeatTimes = json.regularChangePasswordNotAllowRepeatTimes;
      form.twoFactorLoginEnabled = json.twoFactorLoginEnabled;
      form.maxUploadFileSizeMb = json.maxUploadFileSizeMb;
      form.fileDetectFlag = json.fileDetectFlag;
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      pageLoading.hide();
    }
  }

  onMounted(getConfig);

  const formRef = ref<FormInstance>();
  // 提交修改
  function onSubmit() {
    formRef.value
      ?.validate()
      .then(save)
      .catch(() => {
        message.error(ui('参数验证错误，请仔细填写表单数据!'));
      });
  }

  // 提交修改配置
  async function save() {
    pageLoading.show();
    try {
      let res = await securityPolicyApi.update(form);
      message.success(res.msg);
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      pageLoading.hide();
    }
  }

  // 重置
  function reset() {
    Object.assign(form, protectDefaultValues);
    save();
  }

  // 清除所有配置
  function clear() {
    Modal.confirm({
      get title() { return ui('提示'); },
      content: '确定要清除登录与密码策略吗?这样系统不安全哦',
      okText: '清除登录与密码策略',
      okType: 'danger',
      onOk() {
        Object.assign(form, noProtectDefaultValues);
        save();
      },
      cancelText: '取消',
      onCancel() {},
    });
  }
</script>
