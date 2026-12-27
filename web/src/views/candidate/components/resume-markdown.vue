<script setup lang="ts">
  import { computed } from 'vue';
  const props = defineProps<{ text: string }>();
  // Render an explicit subset as Vue text nodes. Never parse embedded HTML or fetch external resources.
  const blocks = computed(() => props.text.split(/\r?\n/).map(line => {
    const match = /^(#{1,3}|[-*]|\d+\.)\s+(.*)$/.exec(line);
    const prefix = match?.[1] ?? '';
    const tag = prefix.startsWith('#') ? 'h' + (prefix.length + 1) : 'div';
    const marker = tag === 'div' && prefix ? (/^\d/.test(prefix) ? prefix : '•') + ' ' : '';
    return { tag, marker, parts: (match?.[2] ?? line).split(/(\*\*[^*]+\*\*)/g) };
  }));
</script>

<template>
  <article class="resume-body">
    <component :is="block.tag" v-for="(block, line) in blocks" :key="line">
      {{ block.marker }}<template v-for="(part, i) in block.parts" :key="i"><strong v-if="i % 2">{{ part.slice(2,-2) }}</strong><template v-else>{{ part }}</template></template>
    </component>
  </article>
</template>

<style scoped>
  .resume-body { line-height: 1.7; white-space: pre-wrap; overflow-wrap: anywhere; }
  .resume-body > * { min-height: 1em; margin: 0; }
</style>
