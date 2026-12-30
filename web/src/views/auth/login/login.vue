<!--
  * 登录
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
  *
-->
<template>
  <div class="login-container">
    <aside class="login-visual">
      <img class="architecture" src="/brand/atrium.webp" alt="" />
      <div class="visual-caption"><span>{{ siteName }}</span><h2>{{ $ui('招聘工作空间') }}</h2></div>
    </aside>
    <main class="login-panel"><div class="box-item login">
      <div class="login-brand"><img :src="logo" width="42" height="42" style="object-fit:contain" alt="" @error="failedLogo = true" />{{ siteName }}<LanguageSelect class="login-language" /></div>
      <h1 class="login-title">{{ $ui('员工登录') }}</h1>
      <a-form ref="formRef" class="login-form" :model="loginForm" :rules="rules" @validate="onFieldValidate"
        :style="{ '--login-field-gap': token.marginLG + 'px', '--login-error-color': token.colorError }">
        <LoginFormField name="loginName" :error="fieldErrors.loginName" v-slot="{ inputAttrs }">
          <a-input v-bind="inputAttrs" v-model:value.trim="loginForm.loginName" autocomplete="username" :placeholder="$ui('请输入用户名')" />
        </LoginFormField>
        <LoginFormField v-if="emailCodeShowFlag" name="emailCode" :error="fieldErrors.emailCode" v-slot="{ inputAttrs }">
          <a-input-group compact>
            <a-input v-bind="inputAttrs" style="width: calc(100% - 110px)" v-model:value="loginForm.emailCode" autocomplete="on" :placeholder="$ui('请输入邮箱验证码')" />
            <a-button @click="sendSmsCode" class="code-btn" type="primary" :disabled="emailCodeButtonDisabled">
              {{ remainingSeconds ? $t('login.resend', { count: remainingSeconds }) : $ui(emailCodeTips) }}
            </a-button>
          </a-input-group>
        </LoginFormField>
        <LoginFormField name="password" :error="fieldErrors.password" v-slot="{ inputAttrs }">
          <a-input-password
            v-bind="inputAttrs"
            v-model:value="loginForm.password"
            autocomplete="current-password"
            :placeholder="$ui('请输入密码')"
          />
        </LoginFormField>
        <LoginFormField name="captchaCode" :error="fieldErrors.captchaCode" v-slot="{ inputAttrs }">
          <a-input v-bind="inputAttrs" class="captcha-input" v-model:value.trim="loginForm.captchaCode" :placeholder="$ui('请输入验证码')" />
          <button type="button" class="captcha-refresh" :aria-label="$ui('更换验证码')" @click="refreshCaptcha">
            <img v-if="captcha" class="captcha-img" :src="captcha.captchaBase64Image" width="125" height="43" :alt="$ui('图形验证码')" />
            <span v-else-if="captchaFailed">{{ $ui('重新获取') }}</span>
          </button>
        </LoginFormField>
        <div class="login-submit">
          <a-button type="primary" block size="large" @click="onLogin">{{ $ui('登录') }}</a-button>
        </div>
      </a-form>
      <a class="candidate-link" href="/careers.html?login=1">{{ $ui('前往候选人登录') }} <span aria-hidden="true">↗</span></a>
    </div></main>
  </div>
</template>
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import LanguageSelect from '/@/i18n/language-select.vue';
  import type { FormInstance } from 'ant-design-vue';
  import {
    Button as AButton, Form as AForm, Input as AInput, InputGroup as AInputGroup,
    InputPassword as AInputPassword, message, theme,
  } from 'ant-design-vue';
  import { computed, onMounted, onUnmounted, reactive, ref } from 'vue';
  import { useI18n } from 'vue-i18n';
  import { post } from '/@/api/application/portal-api';
  import { displayText, publicUrl, type Site } from '/@/views/opening/site-brand';
  import { useRoute, useRouter } from 'vue-router';
  import { useLoginChallenges } from './login-challenges';
  import LoginFormField from './login-form-field.vue';
  import { loginApi } from '/@/api/auth/login-api';
  import { useLoading } from '/@/composables/use-loading';
  import { LOGIN_DEVICE_ENUM } from '/@/constants/auth/login-device-enums';
  import { useUserStore } from '/@/store/auth/user-store';

  import { buildRoutes } from '/@/router/index';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import { encryptData } from '/@/utils/encryption-utils';

  const { locale } = useI18n();
  const site = ref<Site>({});
  const failedLogo = ref(false);
  const siteName = computed(() => displayText(site.value, 'name', locale.value) || 'OpenATS');
  const logo = computed(() => (!failedLogo.value && publicUrl(site.value.logo)) || '/brand/openats.svg');
  onMounted(() => { void post<Site>('account/site', {}).then(value => { site.value = value; }).catch(() => { site.value = {}; }); });

  const pageLoading = useLoading();
  const { captcha, captchaFailed, emailCodeShowFlag, refreshCaptcha, stop } = useLoginChallenges(useRoute().meta);

  //--------------------- 登录表单 ---------------------------------

  const loginForm = reactive({
    loginName: '',
    password: '',
    emailCode: '',
    captchaCode: '',
    loginDevice: LOGIN_DEVICE_ENUM.PC.value,
  });
  const rules = {
    loginName: [{ required: true, message: '用户名不能为空' }],
    password: [{ required: true, message: '密码不能为空' }],
    captchaCode: [{ required: true, message: '验证码不能为空' }],
  };

  const router = useRouter();
  const formRef = ref<FormInstance>();
  const { token } = theme.useToken();
  const fieldErrors = reactive<Record<string, string | undefined>>({});
  function onFieldValidate(name: string | number | string[] | number[], valid: boolean, errors: string[] | null) {
    if (typeof name === 'string') fieldErrors[name] = valid ? undefined : errors?.[0];
  }

  onMounted(() => {
    document.onkeyup = (e) => {
      if (e.keyCode === 13 && !(e.target instanceof Element && e.target.closest('.captcha-refresh'))) {
        onLogin();
      }
    };
  });

  onUnmounted(() => {
    document.onkeyup = null;
    clearInterval(countDownTimer);
  });

  //登录
  async function onLogin() {
    if (!formRef.value) return;
    try {
      await formRef.value.validate();
    } catch {
      // 校验结果由表单展示，校验失败时不发送登录请求。
      return;
    }
    try {
      pageLoading.show();
      // 密码加密
      let encryptPasswordForm = Object.assign({}, loginForm, {
        captchaUuid: captcha.value?.captchaUuid ?? '',
        password: encryptData(loginForm.password) ?? '',
      });
      const res = await loginApi.login(encryptPasswordForm);
      if (!useUserStore().startSession(res.data)) return;
      stop();
      message.success(ui('登录成功'));
      //构建系统的路由
      buildRoutes();
      router.push('/home');
    } catch (e) {
      if (e && typeof e === 'object' && 'data' in e && e.data && typeof e.data === 'object' && 'code' in e.data && e.data.code !== 0) {
        loginForm.captchaCode = '';
        refreshCaptcha();
      }
      errorReporter.captureError(e);
    } finally {
      pageLoading.hide();
    }
  }

  //--------------------- 邮箱验证码 ---------------------------------
  let emailCodeTips = ref('获取邮箱验证码');
  let emailCodeButtonDisabled = ref(false);
  // 定时器
  const remainingSeconds = ref(0);
  let countDownTimer: ReturnType<typeof setInterval> | undefined;
  // 开始倒计时
  function runCountDown() {
    emailCodeButtonDisabled.value = true;
    let countDown = 60;
    remainingSeconds.value = countDown;
    countDownTimer = setInterval(() => {
      if (countDown > 1) {
        countDown--;
        remainingSeconds.value = countDown;
      } else {
        clearInterval(countDownTimer);
        emailCodeButtonDisabled.value = false;
        remainingSeconds.value = 0;
        emailCodeTips.value = '获取验证码';
      }
    }, 1000);
  }

  // 发送邮箱验证码
  async function sendSmsCode() {
    try {
      pageLoading.show();
      await loginApi.sendLoginEmailCode(loginForm.loginName);
      message.success(ui('验证码发送成功!请登录邮箱查看验证码~'));
      runCountDown();
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      pageLoading.hide();
    }
  }
</script>
<style lang="less" scoped>
  @import './login.less';
</style>
