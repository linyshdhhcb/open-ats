<script setup lang="ts">
  defineProps<{ loading: boolean; available: boolean }>();
  const emit = defineEmits<{ clear: [] }>();
</script>

<template>
  <a-spin v-if="loading" />
  <a-result v-else-if="!available" status="warning" :title="$ui('事项已更新或已无权查看')">
    <template #extra>
      <a-button type="primary" @click="$router.push('/home')">{{ $ui('返回工作台') }}</a-button>
    </template>
  </a-result>
  <a-space v-else wrap class="ats-margin-bottom10">
    <a-button @click="$router.push('/home')">{{ $ui('返回工作台') }}</a-button>
    <a-button @click="emit('clear')">{{ $ui('退出事项定位') }}</a-button>
  </a-space>
</template>
