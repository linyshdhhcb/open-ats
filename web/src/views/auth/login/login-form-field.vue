<template>
  <div class="login-field">
    <label :for="'staff-' + name">{{ $ui(labels[name]) }}</label>
    <a-form-item :name="name" no-style>
      <slot :input-attrs="inputAttrs" />
    </a-form-item>
    <div class="login-feedback">
      <div v-if="error" :id="errorId" role="alert">{{ $ui(error) }}</div>
    </div>
  </div>
</template>

<script setup lang="ts">
  import { computed } from 'vue';
  import { FormItem as AFormItem } from 'ant-design-vue';

  const props = defineProps<{ name: string; error?: string }>();
  const labels: Record<string,string> = { loginName: '用户名', password: '密码', captchaCode: '图形验证码', emailCode: '邮箱验证码' };
  const errorId = computed(() => `login-${props.name}-error`);
  const inputAttrs = computed(() => ({
    id: 'staff-' + props.name,
    'aria-invalid': props.error ? 'true' as const : undefined,
    'aria-describedby': props.error ? errorId.value : undefined,
  }));
</script>

<style scoped>
  .login-feedback {
    min-height: var(--login-field-gap);
    color: var(--login-error-color);
  }
</style>
