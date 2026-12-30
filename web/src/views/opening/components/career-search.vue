<script setup lang="ts">
  import { SearchOutlined } from '@ant-design/icons-vue';
  import CareerAction from '/@/components/opening/career-action.vue';
  defineProps<{ en: boolean }>();
  defineEmits<{ search: [] }>();
  const keyword = defineModel<string>({ required: true });
</script>
<template>
<form class="job-search" role="search" @submit.prevent="$emit('search')">
            <SearchOutlined />
            <input
              v-model="keyword"
              type="search"
              :aria-label="en ? 'Find jobs' : $ui('搜索职位')"
              :placeholder="en ? 'Search by job title or city' : $ui('搜索职位名称或工作城市')"
            />
            <CareerAction type="submit">{{ en ? 'Search' : $ui('搜索职位') }}</CareerAction>
          </form>
</template>
