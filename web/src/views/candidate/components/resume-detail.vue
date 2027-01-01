<script setup lang="ts">
  import FormFields from '/@/components/application/form-fields.vue';
  import type { Definition, FormAnswers } from '/@/types/application/form-types';
  type Submission = { EDUCATION?: string; EXPERIENCE?: string; PORTFOLIO?: string;
    form?: { definition: Definition; revision: number; answers: FormAnswers } };
  import { ui } from '/@/i18n/ui';
  import { onScopeDispose, shallowRef, watch } from 'vue';
  import { Popconfirm } from 'ant-design-vue';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { talentApi } from '/@/api/application/talent-api';
  import { message } from 'ant-design-vue';
  async function reserve() {
    await talentApi.labels('add', props.applicationId, '未分类', []);
    message.success(ui('已加入我的人才库'));
  }
  import ResumeMarkdown from './resume-markdown.vue';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { displayDuration, displayTime, displayStage } from '/@/utils/application-stage-utils';
  import { applicationApi } from '/@/api/application/application-api';

  const props = defineProps<{ openingId: number; applicationId: number; contact: boolean }>();
  const emit = defineEmits<{ close: []; denied: [] }>();
  const { data, loading, refresh } = useAuthorizedQuery(() => props.applicationId, async id => {
    const item = (await applicationApi.detail(id)).data;
    if (item.applicationId !== id || item.openingId !== props.openingId ||
      item.history?.some(visit => !visit.exitedAt && visit.flowVersion !== item.flowVersion)) throw new Error('应聘范围已变更');
    return { ...item, answers: item.formSnapshot ? JSON.parse(item.formSnapshot) as Submission : undefined };
  }, () => emit('denied'));
  const reference = shallowRef('');
  import { contactReviewApi } from '/@/api/application/privacy-api';
  const newAddress = shallowRef('');
  const basis = shallowRef('IN_PERSON');
  const ticket = shallowRef('');
  const issuing = shallowRef(false);
  async function startReview() {
    const current = data.value;
    if (!current || issuing.value) return;
    issuing.value = true;
    try {
      const result = await contactReviewApi.start(current.applicationId, newAddress.value.trim(), basis.value);
      if (current === data.value) {
        ticket.value = result.data;
        newAddress.value = reference.value = '';
      }
    } finally { issuing.value = false; }
  }
  watch(data, () => { newAddress.value = ticket.value = reference.value = ''; });
  async function issuePortal() {
    const current = data.value;
    if (issuing.value || !current) return;
    issuing.value = true;
    try {
      const response = await applicationApi.issuePortal(current.applicationId);
      if (data.value === current) reference.value = response.data;
    } finally {
      issuing.value = false;
    }
  }
  function canViewEnd(kind?: string) {
    const action = kind === 'RESUME' ? 'resume' : kind === 'WITHDRAW' ? 'withdraw' : kind === 'CORRECT' ? 'correct' : undefined;
    return !!action && hasWebPermission('application:' + action);
  }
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
  <a-drawer open :title="$ui('应聘详情')" width="min(580px, 100vw)" @close="emit('close')">
    <a-spin v-if="loading" />
    <a-result v-else-if="!data" status="warning" :title="$ui('无法加载应聘详情')">
      <template #extra>
        <a-button @click="refresh">{{ $ui('重试') }}</a-button>
        <a-button type="link" @click="emit('denied')">{{ $ui('刷新分工') }}</a-button>
      </template>
    </a-result>
    <template v-else>
      <a-descriptions :title="data.name" :column="1" size="small">
        <a-descriptions-item :label="$ui('应聘编号')">#{{ data.applicationId }} · {{ $ui(displayStage(data)) }} {{ $ui('· 流程 v') }}{{ data.flowVersion }}</a-descriptions-item>
        <a-descriptions-item v-if="data.paused" :label="$ui('暂停中')">
          {{ $ui('复核日期') }} {{ data.reviewDate || $ui('未显示') }}{{ $ui('（北京）') }} <a-tag v-if="data.needsReassignment" color="error">{{ $ui('跟进人待改派') }}</a-tag>
        </a-descriptions-item>
        <a-descriptions-item :label="$ui('投递来源')">{{ data.sourceName }} · {{ data.entryMode === 'CAREERS' ? $ui('本人提交') : $ui('HR 手录') }}</a-descriptions-item>
        <a-descriptions-item :label="$ui('投递时间（北京）')">{{ data.appliedAt ? displayTime(data.appliedAt) : data.appliedDate + $ui('（仅日期）') }}</a-descriptions-item>
        <a-descriptions-item :label="$ui('受理时间（北京）')">{{ displayTime(data.acceptedAt) }}</a-descriptions-item>
        <a-descriptions-item :label="$ui('录入时间（北京）')">{{ displayTime(data.createdAt) }}</a-descriptions-item>
        <a-descriptions-item v-if="data.terminalAt" :label="$ui('终结时间（北京）')">{{ displayTime(data.terminalAt) }}</a-descriptions-item>
        <a-descriptions-item v-if="data.terminalRecordedAt" :label="$ui('终结登记时间（北京）')">{{ displayTime(data.terminalRecordedAt) }}</a-descriptions-item>
        <a-descriptions-item v-if="contact && data.phone" :label="$ui('电话')">{{ data.phone }}</a-descriptions-item>
        <a-descriptions-item v-if="contact && data.email" :label="$ui('邮箱')">{{ data.email }}</a-descriptions-item>
      </a-descriptions>
      <a-button v-if="contact && hasWebPermission('application:register')" @click="reserve">{{ $ui('加入人才库') }}</a-button>
      <section v-if="contact && data.email && hasWebPermission('application:register')">
        <a-alert v-if="data.portalReview" type="warning" :message="$ui('需要人工核实联系渠道，请通过已知联系方式确认本人身份。')" />
        <Popconfirm :title="$ui('请先核实本人意向。重新签发将使该应聘的旧访问码和会话失效。')" @confirm="issuePortal">
          <a-button :loading="issuing">{{ $ui('签发本人访问码') }}</a-button>
        </Popconfirm>
        <details v-if="data.portalReview && !data.terminalAt">
          <summary>{{ $ui('人工改绑复核') }}</summary>
          <p>{{ $ui('须先独立核实身份。复核码仅通过已核实的独立渠道交付，24 小时内有效。') }}</p>
          <template v-if="!ticket">
            <label>{{ $ui('新邮箱') }}<input type="email" v-model.trim="newAddress" maxlength="120" autocomplete="off" /></label>
            <label>{{ $ui('核实方式') }}
              <select v-model="basis"><option value="IN_PERSON">{{ $ui('当面核实') }}</option>
                <option value="KNOWN_CHANNEL">{{ $ui('原有可信渠道') }}</option></select>
            </label>
            <Popconfirm :title="$ui('已核实本人身份和新邮箱？')" @confirm="startReview">
              <a-button :disabled="!newAddress || issuing">{{ $ui('提交独立复核') }}</a-button>
            </Popconfirm>
          </template>
          <code v-else style="overflow-wrap:anywhere">{{ ticket }}</code>
        </details>
        <p v-if="reference">{{ $ui('请通过已核实的独立渠道交给本人，关闭后不再展示。') }}
          <a href="/careers.html?portal" target="_blank" rel="noopener">{{ $ui('候选人自助') }}</a>
          <code style="overflow-wrap:anywhere">{{ reference }}</code>
        </p>
      </section>
      <a-divider orientation="left">{{ $ui('阶段记录（北京时间）') }}</a-divider>
      <ol>
        <li v-for="visit in data.history" :key="visit.visitId">
          <strong>{{ $ui(displayStage(visit)) }}</strong> · v{{ visit.flowVersion }} {{ $ui('· 访问 #') }}{{ visit.visitId }}
          <a-tag v-if="!visit.exitedAt" color="processing">{{ $ui('当前') }}</a-tag>
          <span>{{ $ui('停留') }} {{ displayDuration(visit.durationSeconds, $ui) }}</span>
          <span v-if="visit.pausedSeconds != null && visit.netSeconds != null">
            {{ $ui('· 暂停') }} {{ displayDuration(visit.pausedSeconds, $ui) }} {{ $ui('· 净停留') }} {{ displayDuration(visit.netSeconds, $ui) }}
          </span>
          <div v-for="pause in visit.pauses" :key="pause.pauseId">
            {{ $ui('暂停 #') }}{{ pause.pauseId }} · {{ displayTime(pause.startedAt) }} {{ $ui('至') }} {{ pause.endedAt ? displayTime(pause.endedAt) : $ui('查询时') }}
            {{ $ui('· 复核日期') }} {{ pause.reviewDate }}
            <span v-if="pause.endKind"> · {{ pause.endKind === 'RESUME' ? $ui('已恢复') : pause.endKind === 'WITHDRAW' ? $ui('本人已撤回') : $ui('已结束') }}</span>
            <div v-if="pause.endRecordedAt && canViewEnd(pause.endKind)">{{ $ui('暂停结束登记 ·') }} {{ displayTime(pause.endRecordedAt) }}</div>
            <div v-if="pause.endedBy && pause.endedAt && canViewEnd(pause.endKind)">{{ $ui('结束经办人 #') }}{{ pause.endedBy }}</div>
            <div v-if="contact && pause.reasonCode">{{ $ui('暂停原因') }} {{ pause.reasonCode }} {{ pause.reasonNote }}</div>
            <div v-if="contact && pause.resumeCondition">{{ $ui('恢复条件') }} {{ pause.resumeCondition }}</div>
          </div>
          <div>{{ displayTime(visit.enteredAt) }} {{ $ui('至') }} {{ visit.exitedAt ? displayTime(visit.exitedAt) : $ui('查询时') }}</div>
          <div v-if="visit.exitRecordedAt">{{ $ui('退出登记 ·') }} {{ displayTime(visit.exitRecordedAt) }}</div>
          <a-tag v-if="visit.exitAction === 'RETURN'">{{ $ui('已退回') }}</a-tag>
          <a-tag v-if="visit.exitAction === 'MIGRATE'">{{ $ui('迁移在途应聘') }}</a-tag>
          <a-tag v-if="visit.exitAction === 'REVERT'">{{ $ui('回退在途迁移') }}</a-tag>
          <a-tag v-if="visit.exitAction === 'ELIMINATE'">{{ $ui('已淘汰') }}</a-tag>
          <a-tag v-if="visit.exitAction === 'CORRECT' || visit.exitAction === 'CORRECTION'">{{ $ui('错投已更正') }}</a-tag>
          <a-tag v-if="visit.exitAction === 'WITHDRAW'">{{ $ui('本人已撤回') }}</a-tag>
          <p v-if="contact && visit.reasonCode">{{ $ui('离开本阶段的原因') }} {{ visit.reasonLabel || visit.reasonCode }}</p>
          <p v-if="contact && visit.exitReason">{{ $ui('离开本阶段的说明') }} {{ visit.exitReason }}</p>
          <p v-if="contact && visit.reason">{{ $ui('进入本阶段的说明') }} {{ visit.reason }}</p>
        </li>
      </ol>
      <a-divider orientation="left">{{ $ui('简历 v') }}{{ data.resumeVersion }}</a-divider>
      <template v-if="contact && data.formSnapshot">
        <template v-if="data.answers?.form">
          <p>{{ $ui('申请表版本') }} {{ data.answers.form.revision }}</p>
          <FormFields readonly :definition="data.answers.form.definition" :model-value="data.answers.form.answers" />
        </template>
        <p v-for="(label, key) in { EDUCATION: '教育经历', EXPERIENCE: '工作经历', PORTFOLIO: '作品链接' }" :key="key">
          <template v-if="data.answers?.[key]">{{ $ui(label) }} · {{ data.answers?.[key] }}</template>
        </p>
      </template>
      <template v-if="contact && (data.resumeText || data.attached)">
        <template v-if="data.attached">
          <a-button v-if="hasWebPermission('application:preview')" @click="original('preview')">{{ $ui('预览 PDF 文字') }}</a-button>
          <a-button v-if="hasWebPermission('application:download')" @click="original('download')">{{ $ui('下载 PDF 原件') }}</a-button>
          <a-alert v-if="fileError" :message="$ui('原件不可用，请刷新权限')" />
          <p v-if="originalText">{{ originalText }}</p>
        </template>
        <ResumeMarkdown v-if="data.bodyFormat === 'MARKDOWN' && data.resumeText" :text="data.resumeText" />
        <p v-else-if="data.resumeText">{{ data.resumeText }}</p>
      </template>
      <a-alert v-else-if="contact && data.formSnapshot" type="info" :message="$ui('免简历申请 · 以提交表单为首版材料')" />
      <a-alert v-else type="info" :message="$ui('联系方式和简历正文未开放。')" show-icon />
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
