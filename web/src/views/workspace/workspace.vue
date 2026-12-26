<template>
  <a-card :title="locale === 'en_US' ? 'Workspace' : '工作台'">
    <a-empty :description="locale === 'en_US' ? 'No pending tasks' : '暂无待办事项'" />
  </a-card>
</template>

<script setup lang="ts">
  import { useI18n } from 'vue-i18n';

  const { locale } = useI18n();
</script>
