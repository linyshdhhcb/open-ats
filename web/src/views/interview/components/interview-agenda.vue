<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import { computed, shallowRef, watch } from 'vue';
  import { message } from 'ant-design-vue';
  import { interviewApi } from '/@/api/interview/interview-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { displayTime } from '/@/utils/application-stage-utils';
  import type { Interview, InterviewReceipt } from '/@/types/interview/interview-types';
  import { canAttend, canEvaluate, reviewer, type InterviewAccess } from '../interview-policy';
  import { localTime } from '../schedule-policy';
  import ScheduleDialog from './schedule-dialog.vue';
  import ResultDialog from './result-dialog.vue';

  const props = defineProps<{ companyId: number; access: InterviewAccess; read: boolean; schedule: boolean; result: boolean }>();
  const emit = defineEmits<{ denied: [] }>();
  const page = shallowRef(1);
  const range = shallowRef<[string, string]>();
  const scheduleOpen = shallowRef(false);
  const target = shallowRef<Interview>();
  const key = computed(() => {
    if (!props.read) return null;
    const dates = range.value;
    const window = dates?.length === 2 ? {
      from: new Date(dates[0] + 'T00:00:00+08:00').toISOString(),
      to: new Date(Date.parse(dates[1] + 'T00:00:00+08:00') + 86400000).toISOString(),
    } : {};
    return { companyId: props.companyId, pageNum: page.value, pageSize: 10, ...window };
  });
  const { data, loading, ready, refresh } = useAuthorizedQuery(() => key.value, async body =>
    (await interviewApi.queryPage(body)).data
  );
  const labels = { INVITED: '待候选人选时', PENDING: '待登记', PRESENT: '已出席', ABSENT: '缺席' };
  const status = (row: Interview) => labels[row.attendance];
  watch([key, () => props.result], () => { target.value = undefined; }, { flush: 'sync' });

  function close() {
    target.value = undefined;
    scheduleOpen.value = false;
  }
  function saved(receipt: InterviewReceipt) {
    message.success(ui('面试 #') + receipt.interviewId + ' 已保存');
    close();
    refresh();
  }
  function conflict() {
    message.warning(ui('操作未完成，正在刷新日程。请核对当前阶段访问和面试状态。'));
    close();
    refresh();
  }
</script>

<template>
  <div class="ats-list-toolbar">
    <template v-if="read">
      <span>{{ $ui('开始日期（北京）') }}</span>
      <a-range-picker v-model:value="range" value-format="YYYY-MM-DD" @change="page = 1" />
    </template>
    <a-button v-if="schedule" type="primary" @click="scheduleOpen = true">
      <template #icon><PlusOutlined /></template>{{ $ui('安排面试') }}
    </a-button>
  </div>
  <a-alert v-if="!read" show-icon :message="$ui('查看面试日程需要单独授权。')" />
  <a-result v-else-if="!ready && !loading" status="warning" :title="$ui('日程加载失败')">
    <template #extra><a-button @click="refresh">{{ $ui('重试') }}</a-button></template>
  </a-result>
  <template v-else>
    <a-table row-key="participationId" :pagination="false" :loading="loading" :data-source="data?.list ?? []"
      :scroll="{ x: 990 }" :locale="{ emptyText: '当前范围内暂无面试日程' }">
      <a-table-column :title="$ui('计划时间（当地）')" key="time" :width="225">
        <template #default="{ record }">
          <strong>{{ localTime(record.startsAt, record.zoneId) }}</strong>
          <div>{{ $ui('至') }} {{ localTime(record.endsAt, record.zoneId) }}</div>
          <small>{{ record.zoneId }}</small>
        </template>
      </a-table-column>
      <a-table-column :title="$ui('面试安排')" key="location" :width="200">
        <template #default="{ record }">
          <strong>{{ record.candidateName || $ui('候选人') }} · {{ record.openingTitle || $ui('职位') }}</strong>
          <div>{{ record.location }}</div>
          <div>{{ $ui('面试 #') }}{{ record.interviewId }} {{ $ui('· 职位 #') }}{{ record.openingId }}</div>
          <small>{{ $ui('应聘 #') }}{{ record.applicationId }} {{ $ui('· 流程 v') }}{{ record.flowVersion }}</small>
          <div>{{ $ui('访问 #') }}{{ record.visitId }}</div>
          <a-tag v-if="record.issuedVisit">{{ $ui('发放前场次') }}</a-tag>
          <a-tag v-else-if="!record.currentVisit && !record.issuedVisit">{{ $ui('历史场次 · 只读') }}</a-tag>
        </template>
      </a-table-column>
      <a-table-column :title="$ui('面试官')" key="interviewerEmployeeId" :width="120">
        <template #default="{ record }">{{ record.interviewerName || $ui('员工') }}{{ reviewer(access, record) ? $ui('（本人）') : '' }} #{{ record.interviewerEmployeeId }}</template>
      </a-table-column>
      <a-table-column :title="$ui('出席情况')" key="attendance" :width="180">
        <template #default="{ record }">
          <a-tag :color="record.attendance === 'PRESENT' ? 'success' : record.attendance === 'ABSENT' ? 'warning' : 'default'">{{ $ui(status(record)) }}</a-tag>
          <div v-if="record.actualAt"><small>{{ displayTime(record.actualAt) }}{{ $ui('（北京）') }}</small></div>
        </template>
      </a-table-column>
      <a-table-column :title="$ui('评价')" key="evaluation">
        <template #default="{ record }">
          <a-popover v-if="record.evaluated && reviewer(access, record) && record.conclusion" trigger="click" :title="$ui('我的评价')">
            <template #content>
              <p class="conclusion">{{ record.conclusion }}</p>
              <small v-if="record.evaluatedAt">{{ displayTime(record.evaluatedAt) }}{{ $ui('（北京）') }}</small>
            </template>
            <a-button type="link" size="small">{{ $ui('查看评价') }}</a-button>
          </a-popover>
          <span v-else>{{ record.evaluated ? $ui('已评价') : record.attendance === 'ABSENT' ? $ui('无需评价') : $ui('未评价') }}</span>
        </template>
      </a-table-column>
      <a-table-column v-if="result" :title="$ui('操作')" key="action" :width="115">
        <template #default="{ record }">
          <a-button v-if="canAttend(access, record)" type="link" size="small" @click="target = record">{{ record.issuedVisit ? $ui('补录出席') : $ui('登记出席') }}</a-button>
          <a-button v-else-if="canEvaluate(access, record)" type="link" size="small" @click="target = record">{{ record.issuedVisit ? $ui('补录评价') : $ui('填写评价') }}</a-button>
          <span v-else-if="!record.currentVisit && !record.issuedVisit">{{ $ui('原访问已结束') }}</span>
          <span v-else>—</span>
        </template>
      </a-table-column>
    </a-table>
    <a-pagination v-if="ready" v-model:current="page" :total="data?.total" :page-size="10" :show-size-changer="false"
      :show-total="(n: number) => $t('list.total', { count: n })" class="pager" />
  </template>
  <ScheduleDialog v-if="scheduleOpen && schedule" :company-id="companyId" :access="access"
    @close="close" @saved="saved" @conflict="conflict" @denied="emit('denied')" />
  <ResultDialog v-if="target && ready && result" :row="target" :access="access"
    @close="close" @saved="saved" @conflict="conflict" @denied="emit('denied')" />
</template>

<style scoped lang="less">
  .pager { margin-top: 16px; text-align: right; }
  small { opacity: .75; font-size: 12px; }
  strong, .conclusion { overflow-wrap: anywhere; }
  .conclusion { white-space: pre-wrap; max-width: min(420px, 70vw); max-height: 50vh; overflow: auto; }
</style>
