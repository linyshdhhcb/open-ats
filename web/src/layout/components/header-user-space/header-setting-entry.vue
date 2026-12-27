<template>
  <HeaderSetting v-if="requested" v-model:open="open" />
</template>

<script setup lang="ts">
  import { defineAsyncComponent, ref } from 'vue';

  const HeaderSetting = defineAsyncComponent(() => import('./header-setting.vue'));
  const requested = ref(false);
  const open = ref(false);

  function show() {
    requested.value = true;
    open.value = true;
  }

  defineExpose({ show });
</script>
