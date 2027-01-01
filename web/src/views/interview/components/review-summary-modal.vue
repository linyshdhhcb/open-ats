<script setup lang="ts">
  import { useI18n } from 'vue-i18n';
  import { displaySlotTime } from '../schedule-policy';
  import { interviewApi } from '/@/api/interview/interview-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import type { Interview } from '/@/types/interview/interview-types';

  const { locale } = useI18n();
  const props = defineProps<{ row: Interview; employeeId: number }>();
  const emit = defineEmits<{ close: []; denied: [] }>();
  const { data, loading, refresh } = useAuthorizedQuery(
    () => props.row.canReadSummary ? props.row.interviewId : null,
    id => interviewApi.reviewSummary(id).then(response => response.data),
    () => emit('denied'),
  );
</script>

<template>
  <a-modal open :title="$ui('面评汇总')" :footer="null" @cancel="emit('close')">
    <p>{{ row.candidateName }} · {{ row.openingTitle }} · {{ $ui('面试轮次') }} {{ row.roundNo }}</p>
    <a-spin v-if="loading" />
    <template v-else-if="data">
      <p>{{ $ui('已提交评价') }}　{{ data.submittedCount }} / {{ data.scorerCount }}</p>
      <a-list :data-source="data.entries">
        <template #renderItem="{ item }">
          <a-list-item>
            <article>
              <strong>{{ item.interviewerName || ($ui('员工编号') + ' ' + item.interviewerEmployeeId) }}</strong>
              <a-tag v-if="!item.submitted && item.waived" color="warning">{{ $ui('缺评已豁免') }}</a-tag>
              <a-tag v-else-if="!item.submitted">{{ $ui('未评价') }}</a-tag>
              <a-tag v-else-if="item.score == null">{{ $ui('暂无评分') }}</a-tag>
              <a-tag v-else>{{ item.score }} / 5</a-tag>
              <a-descriptions v-if="item.waived && !item.submitted && (item.waiverReason || item.waivedBy || item.waivedAt)"
                :column="1" size="small">
                <a-descriptions-item v-if="item.waiverReason" :label="$ui('豁免原因')">
                  <span class="review-text">{{ item.waiverReason }}</span>
                </a-descriptions-item>
                <a-descriptions-item v-if="item.waivedBy" :label="$ui('豁免操作人')">
                  {{ $ui('员工编号') }} {{ item.waivedBy }}
                </a-descriptions-item>
                <a-descriptions-item v-if="item.waivedAt" :label="$ui('豁免时间')">
                  <time :datetime="item.waivedAt">{{ displaySlotTime(item.waivedAt, row.zoneId, locale) }}</time>
                </a-descriptions-item>
              </a-descriptions>
              <details v-for="change in data.corrections?.filter(c => c.participationId === item.participationId)" :key="change.revisionNo">
                <summary>{{ $ui('更正记录') }} #{{ change.revisionNo }} · {{ displaySlotTime(change.changedAt, row.zoneId, locale) }}</summary>
                <p class="review-text">{{ change.previousScore ?? '—' }} / 5 · {{ change.previousConclusion }}</p>
                <p class="review-text">{{ $ui('更正原因') }} · {{ change.reason }}</p>
              </details>
              <p v-if="item.conclusion" class="review-text">{{ item.conclusion }}</p>
              <template v-if="item.privateNote && item.interviewerEmployeeId === employeeId">
                <small>{{ $ui('私密备注（仅本人可见）') }}</small>
                <p class="review-text">{{ item.privateNote }}</p>
              </template>
            </article>
          </a-list-item>
        </template>
      </a-list>
    </template>
    <a-result v-else status="warning" :title="$ui('面评汇总加载失败')">
      <template #extra><a-button @click="refresh">{{ $ui('重试') }}</a-button></template>
    </a-result>
  </a-modal>
</template>

<style scoped lang="less">
  article { width: 100%; overflow-wrap: anywhere; }
  .ant-tag { margin-inline-start: 8px; }
  .review-text { margin: 4px 0; white-space: pre-wrap; }
</style>
