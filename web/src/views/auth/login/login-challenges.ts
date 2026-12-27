import { onScopeDispose, ref, shallowRef } from 'vue';
import { loginApi } from '/@/api/auth/login-api';
import type { ApiResponse } from '/@/types/api-types';
import { errorReporter } from '/@/utils/error-reporting-utils';

// Handle failures immediately, even if a navigation is cancelled before the view mounts.
async function readData<T>(request: Promise<ApiResponse<T>>) {
  try {
    return (await request).data;
  } catch (error) {
    errorReporter.captureError(error);
  }
}

async function requestCaptcha() {
  const startedAt = Date.now();
  const data = await readData(loginApi.getCaptcha());
  return data && { data, startedAt };
}

function startLoginRequests() {
  return { captcha: requestCaptcha(), twoFactor: readData(loginApi.getTwoFactorLoginFlag()) };
}

// Vue Router creates a distinct merged meta object for each navigation.
const entries = new WeakMap<object, ReturnType<typeof startLoginRequests>>();

export function prefetchLoginChallenges(meta: object) {
  entries.set(meta, startLoginRequests());
}

export function useLoginChallenges(meta: object) {
  const initial = entries.get(meta) ?? startLoginRequests();
  entries.delete(meta);
  const captcha = shallowRef<Awaited<ReturnType<typeof loginApi.getCaptcha>>['data']>();
  const captchaFailed = ref(false);
  const emailCodeShowFlag = ref(false);
  let active = true;
  let loading = false;
  let refreshTimer: ReturnType<typeof setTimeout> | undefined;
  let refreshDelay = 0;

  function scheduleRefresh(delay: number) {
    clearTimeout(refreshTimer);
    refreshTimer = setTimeout(refreshCaptcha, Math.max(0, delay));
  }

  async function updateCaptcha(initialRequest?: ReturnType<typeof requestCaptcha>) {
    if (!active || loading) return;
    loading = true;
    const result = await (initialRequest ?? requestCaptcha());
    loading = false;
    if (!active) return;
    captchaFailed.value = !result;
    if (result) {
      refreshDelay = Math.max(1000, (result.data.expireSeconds - 5) * 1000);
      const remaining = result.startedAt + refreshDelay - Date.now();
      if (remaining > 0) captcha.value = result.data;
      scheduleRefresh(remaining);
    } else if (refreshDelay > 0) {
      scheduleRefresh(refreshDelay);
    }
  }

  function refreshCaptcha() {
    return updateCaptcha();
  }

  function stop() {
    active = false;
    clearTimeout(refreshTimer);
  }

  void updateCaptcha(initial.captcha);
  void initial.twoFactor.then((enabled) => {
    if (active && enabled !== undefined) emailCodeShowFlag.value = enabled;
  });
  onScopeDispose(stop);
  return { captcha, captchaFailed, emailCodeShowFlag, refreshCaptcha, stop };
}
