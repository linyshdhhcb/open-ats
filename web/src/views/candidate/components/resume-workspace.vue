<script setup lang="ts">
  import { computed, shallowRef } from 'vue';
  import { openingApi } from '/@/api/opening/opening-api';
  import { useUserStore } from '/@/store/auth/user-store';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import type { RecruitingCompany } from '/@/types/recruiting/assignment-types';
  import { resumeAccess } from '../resume-policy';
  import TalentPool from './talent-pool.vue';
  import ResumeTable from './resume-table.vue';

  const props = defineProps<{ company: RecruitingCompany; query: boolean; write: boolean }>();
  const emit = defineEmits<{ denied: [] }>();
  const user = useUserStore();
  const filters = shallowRef({ keyword: '', pageNum: 1, pageSize: 8 });
  const openingId = shallowRef<number>();
  const { data, loading, ready, refresh } = useAuthorizedQuery(() => filters.value, async key =>
    (await openingApi.queryPage({ ...key, keyword: key.keyword || undefined, companyId: props.company.companyId })).data
  );
  const openings = computed(() => (data.value?.list ?? []).map(opening => ({
    opening, access: resumeAccess(props.company, user.employeeId, opening, props.query, props.write),
  })).filter(item => item.access.read || item.access.register));
  const selected = computed(() => openings.value.find(item => item.opening.openingId === openingId.value) ?? openings.value[0]);
  function search(keyword: string) {
    filters.value = { ...filters.value, pageNum: 1, keyword: keyword.trim() };
  }
</script>

<template>
  <TalentPool v-if="query" :company="company.companyId" :target="selected?.access.reuse && selected.access.contact ? selected.opening : undefined" />
  <div class="layout">
    <section :aria-label="$ui('选择职位')">
      <a-input-search :placeholder="$ui('搜索职位名称')" :aria-label="$ui('搜索职位名称')" :maxlength="100" allow-clear @search="search" />
      <a-spin v-if="loading" />
      <a-button v-else-if="!ready" @click="refresh">{{ $ui('重新加载职位') }}</a-button>
      <template v-else>
        <a-empty v-if="!openings.length" :description="$ui('本页没有可管理应聘的职位')" />
        <a-button v-for="{ opening } in openings" :key="opening.openingId" class="job"
          :aria-pressed="opening.openingId === selected?.opening.openingId"
          :type="opening.openingId === selected?.opening.openingId ? 'primary' : 'text'"
          @click="openingId = opening.openingId">
          <strong>{{ opening.title }}</strong>
          <small>#{{ opening.openingId }} {{ $ui('· 部门') }} {{ opening.departmentId }} · {{ opening.location }}</small>
        </a-button>
        <a-pagination simple hide-on-single-page :total="data?.total" :current="filters.pageNum" :page-size="filters.pageSize"
          @change="(pageNum: number) => filters = { ...filters, pageNum }" />
      </template>
    </section>
    <ResumeTable v-if="selected" :key="selected.opening.openingId" :opening="selected.opening" :access="selected.access"
      @denied="emit('denied')" />
  </div>
</template>

<style scoped lang="less">
  .layout { display: grid; grid-template-columns: 240px minmax(0, 1fr); gap: 24px; }
  section { display: grid; align-content: start; gap: 8px; grid-template-columns: minmax(0, 1fr); }
  .job { height: auto; text-align: left; padding: 10px 12px; white-space: normal; overflow-wrap: anywhere; }
  small { display: block; font-size: 12px; opacity: .85; margin-top: 3px; }
  @media (max-width: 950px) {
    .layout { grid-template-columns: minmax(0, 1fr); }
    section { max-height: 210px; overflow: auto; }
  }
</style>
