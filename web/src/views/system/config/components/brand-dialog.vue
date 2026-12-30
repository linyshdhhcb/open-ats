<script setup lang="ts">
  import { ref, onBeforeUnmount, watch } from 'vue';
  import { message } from 'ant-design-vue';
  import { brandApi } from '/@/api/system/brand-api';
  import { useUserStore } from '/@/store/auth/user-store';
  import { requestId as nextRequestId } from '/@/utils/recruiting-id-utils';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { ui } from '/@/i18n/ui';
  import CareersEditor from './careers-editor.vue';
  import type { Site } from '/@/views/opening/site-brand';

  const props = defineProps<{ companyId: number }>();
  const user = useUserStore();
  const open = ref(false);
  const busy = ref(false);
  const digest = ref('');
  const site = ref<Site>({});
  const conflict = ref(false);
  let generation = 0;
  let previous = '';
  let requestId = '';
  function close() {
    generation++;
    open.value = busy.value = conflict.value = false;
    site.value = {};
    digest.value = previous = '';
  }
  onBeforeUnmount(close);
  watch(() => user.token, close, { flush: 'sync' });
  async function submit(save: boolean) {
    if (busy.value || !hasWebPermission('application:brand')) return;
    const token = user.token;
    const turn = ++generation;
    const current = () => generation === turn && user.token === token && hasWebPermission('application:brand');
    busy.value = true;
    try {
      if (save) {
        const signature = digest.value + JSON.stringify(site.value);
        if (signature !== previous) requestId = nextRequestId();
        previous = signature;
        await brandApi.publish(props.companyId, requestId, digest.value, site.value);
        if (!current()) return;
        message.success(ui('官网品牌已发布'));
        close();
      } else {
        const result = (await brandApi.read(props.companyId)).data;
        if (!current()) return;
        digest.value = result.digest;
        site.value = result.site;
        open.value = true;
        conflict.value = false;
      }
    } catch {
      if (current() && save) conflict.value = true;
    } finally {
      if (current()) busy.value = false;
    }
  }
</script>

<template>
  <a-button :loading="busy && !open" @click="submit(false)">{{ $ui('发布官网品牌') }}</a-button>
  <a-drawer :open="open" width="min(800px, 100vw)" :title="$ui('发布官网品牌')" :closable="!busy" :mask-closable="!busy" @close="close">
    <a-alert v-if="conflict" type="warning" :message="$ui('发布失败。已保留输入，请核对配置或重新加载。')">
      <template #action><a-button size="small" :disabled="busy" @click="submit(false)">{{ $ui('重新加载') }}</a-button></template>
    </a-alert>
    <fieldset :disabled="busy" style="border:0;padding:0;min-width:0"><CareersEditor v-model="site" /></fieldset>
    <template #footer>
      <a-space><a-button type="primary" :loading="busy" @click="submit(true)">{{ $ui('确认发布') }}</a-button>
        <a-button :disabled="busy" @click="close">{{ $ui('取消') }}</a-button></a-space>
    </template>
  </a-drawer>
</template>
