<script setup lang="ts">
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { displayDuration, displayTime, stageLabels } from '/@/utils/application-stage-utils';
  import { applicationApi } from '/@/api/application/application-api';

  const props = defineProps<{ openingId: number; applicationId: number; contact: boolean }>();
  const emit = defineEmits<{ close: []; denied: [] }>();
  const { data, loading, refresh } = useAuthorizedQuery(() => props.applicationId, async id => {
    const item = (await applicationApi.detail(id)).data;
    if (item.applicationId !== id || item.openingId !== props.openingId) throw new Error('应聘范围已变更');
    return item;
  }, () => emit('denied'));
</script>

<template>
  <a-drawer open title="应聘详情" width="min(580px, 100vw)" @close="emit('close')">
    <a-spin v-if="loading" />
    <a-result v-else-if="!data" status="warning" title="无法加载应聘详情">
      <template #extra>
        <a-button @click="refresh">重试</a-button>
        <a-button type="link" @click="emit('denied')">刷新分工</a-button>
      </template>
    </a-result>
    <template v-else>
      <a-descriptions :title="data.name" :column="1" size="small">
        <a-descriptions-item label="应聘编号">#{{ data.applicationId }} · {{ stageLabels[data.stage] }}</a-descriptions-item>
        <a-descriptions-item label="投递来源">{{ data.sourceName }} · HR 手录</a-descriptions-item>
        <a-descriptions-item label="投递时间（北京）">{{ data.appliedAt ? displayTime(data.appliedAt) : data.appliedDate + '（仅日期）' }}</a-descriptions-item>
        <a-descriptions-item label="受理时间（北京）">{{ displayTime(data.acceptedAt) }}</a-descriptions-item>
        <a-descriptions-item label="录入时间（北京）">{{ displayTime(data.createdAt) }}</a-descriptions-item>
        <a-descriptions-item v-if="contact && data.phone" label="电话">{{ data.phone }}</a-descriptions-item>
        <a-descriptions-item v-if="contact && data.email" label="邮箱">{{ data.email }}</a-descriptions-item>
      </a-descriptions>
      <a-divider orientation="left">阶段记录（北京时间）</a-divider>
      <ol>
        <li v-for="visit in data.history" :key="visit.visitId">
          <strong>{{ stageLabels[visit.stage] }}</strong>
          <a-tag v-if="!visit.exitedAt" color="processing">当前</a-tag>
          <span>停留 {{ displayDuration(visit.durationSeconds) }}</span>
          <div>{{ displayTime(visit.enteredAt) }} 至 {{ visit.exitedAt ? displayTime(visit.exitedAt) : '查询时' }}</div>
          <p v-if="visit.reason">原因：{{ visit.reason }}</p>
        </li>
      </ol>
      <a-divider orientation="left">简历 v{{ data.resumeVersion }}</a-divider>
      <p v-if="contact && data.resumeText">{{ data.resumeText }}</p>
      <a-alert v-else type="info" message="联系方式和简历正文未开放。" show-icon />
    </template>
  </a-drawer>
</template>

<style scoped lang="less">
  ol { padding-left: 22px; }
  li { margin-bottom: 12px; line-height: 1.9; }
  li strong { margin-right: 8px; }
  li div { opacity: .75; font-size: 13px; }
  p { white-space: pre-wrap; overflow-wrap: anywhere; line-height: 1.85; }
</style>
