<script setup lang="ts">
  import { computed, shallowRef } from 'vue';
  import { applicationApi } from '/@/api/application/application-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import type { ApplicationStage, BoardCard } from '/@/types/application/application-types';
  import { displayTime, stageLabels } from '/@/utils/application-stage-utils';
  import { canAdvance, type BoardAccess } from '../board-policy';

  const props = defineProps<{ stage: ApplicationStage; access: BoardAccess }>();
  const emit = defineEmits<{ detail: [id: number]; advance: [row: BoardCard] }>();
  const pageNum = shallowRef(1);
  const key = computed(() => ({
    openingId: props.access.openingId, stage: props.stage, pageNum: pageNum.value, pageSize: 8,
  }));
  const { data, ready, loading, refresh } = useAuthorizedQuery(() => key.value, async body => {
    const page = (await applicationApi.queryPage(body)).data;
    if (page.list.some(row => row.openingId !== body.openingId || row.stage !== body.stage)) throw new Error('应聘范围已变更');
    return page;
  });
</script>

<template>
  <section :aria-label="stageLabels[stage]">
    <header>
      <h3>{{ stageLabels[stage] }}</h3>
      <a-tag v-if="ready" :color="stage === 'SCREENING' ? 'processing' : 'cyan'">{{ data?.total }} 份</a-tag>
      <small>职位 #{{ access.openingId }}</small>
    </header>
    <a-spin v-if="loading" class="spin" />
    <a-result v-else-if="!ready" status="warning" title="无法加载应聘" sub-title="请核对职位编号和分工权限">
      <template #extra><a-button @click="refresh">重试</a-button></template>
    </a-result>
    <template v-else>
      <a-empty v-if="!data?.list.length" :description="'暂无' + stageLabels[stage] + '中的应聘'" />
      <a-card v-for="row in data?.list" :key="row.applicationId" size="small">
        <div class="identity">
          <strong>{{ row.name }}</strong>
          <small>应聘 #{{ row.applicationId }}</small>
        </div>
        <div class="time">进入{{ stageLabels[stage] }}　{{ displayTime(row.enteredAt) }}（北京）</div>
        <footer>
          <small>投递于 {{ row.appliedDate }}</small>
          <a-space>
            <a-button v-if="access.detail" type="link" size="small" @click="emit('detail', row.applicationId)">详情</a-button>
            <a-button v-if="canAdvance(access, row)" type="primary" size="small" @click="emit('advance', row)">推进到面试</a-button>
          </a-space>
        </footer>
      </a-card>
      <a-pagination v-model:current="pageNum" size="small" hide-on-single-page :page-size="8" :show-size-changer="false" :total="data?.total" />
    </template>
  </section>
</template>

<style scoped lang="less">
  section { display: grid; align-content: start; gap: 12px; grid-template-columns: minmax(0, 1fr); }
  header, .identity, footer { display: flex; gap: 10px; align-items: center; flex-wrap: wrap; }
  header small, footer :deep(.ant-space) { margin-left: auto; }
  h3 { font-size: 17px; font-weight: 600; color: inherit; margin: 0; }
  strong { overflow-wrap: anywhere; font-size: 16px; }
  small { opacity: .7; font-size: 12px; }
  .time { margin: 8px 0; font-size: 13px; }
  .spin { padding: 48px; }
</style>
