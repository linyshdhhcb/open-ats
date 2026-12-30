<script setup lang="ts">
  defineProps<{ href?: string; type?: 'submit' | 'button' }>();
</script>
<template>
  <a v-if="href" class="career-action" :href="href"><slot /></a>
  <button v-else class="career-action" :type="type || 'button'"><slot /></button>
</template>
