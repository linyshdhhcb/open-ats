<script setup lang="ts">
  import { onScopeDispose, shallowRef, watch } from 'vue';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import ResumeMarkdown from './resume-markdown.vue';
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
  const originalText = shallowRef('');
  const fileError = shallowRef(false);
  let generation = 0;
  watch([data, () => props.contact], () => { generation++; originalText.value = ''; fileError.value = false; }, { flush: 'sync' });
  onScopeDispose(() => { generation++; });
  async function original(action: 'preview' | 'download') {
    const token = ++generation;
    originalText.value = '';
    fileError.value = false;
    try {
      const result = await applicationApi.original(props.applicationId, action);
      if (generation !== token || !props.contact) return;
      if (action === 'preview') {
        originalText.value = result.data || '未提取到文字，扫描件请由获权人员下载查看。';
        return;
      }
      const bytes = Uint8Array.from(atob(result.data), x => x.charCodeAt(0));
      const link = document.createElement('a');
      link.href = URL.createObjectURL(new Blob([bytes], { type: 'application/pdf' }));
      link.download = 'resume-' + props.applicationId + '.pdf';
      link.click();
      setTimeout(() => URL.revokeObjectURL(link.href), 30000);
    } catch {
      if (generation === token) { fileError.value = true; emit('denied'); }
    }
  }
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
      <template v-if="contact && (data.resumeText || data.attached)">
        <template v-if="data.attached">
          <a-button v-if="hasWebPermission('application:preview')" @click="original('preview')">预览 PDF 文字</a-button>
          <a-button v-if="hasWebPermission('application:download')" @click="original('download')">下载 PDF 原件</a-button>
          <a-alert v-if="fileError" message="原件不可用，请刷新权限" />
          <p v-if="originalText">{{ originalText }}</p>
        </template>
        <ResumeMarkdown v-if="data.bodyFormat === 'MARKDOWN' && data.resumeText" :text="data.resumeText" />
        <p v-else-if="data.resumeText">{{ data.resumeText }}</p>
      </template>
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
