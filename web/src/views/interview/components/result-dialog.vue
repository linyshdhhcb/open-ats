<script setup lang="ts">
  import { computed, ref, shallowRef, watch } from 'vue';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import FormFields from '/@/components/application/form-fields.vue';
  import type { FormAnswers } from '/@/types/application/form-types';
  import { currentAnswers } from '/@/utils/form-answer-utils';
  import { interviewApi } from '/@/api/interview/interview-api';
  import type { Interview } from '/@/types/interview/interview-types';
  import { requestId } from '/@/utils/recruiting-id-utils';
  import { canAttend, canCorrect, canEvaluate, resultBody, type InterviewAccess } from '../interview-policy';
  import { useInterviewSubmit, type SubmitEvents } from '../use-interview-submit';

  const props = defineProps<{ access: InterviewAccess; row: Interview }>();
  const emit = defineEmits<SubmitEvents>();
  const evaluation = props.row.attendance === 'PRESENT';
  const choice = shallowRef<'PRESENT' | 'ABSENT'>('PRESENT');
  const correcting = canCorrect(props.access, props.row);
  const draft = shallowRef(false);
  const reason = shallowRef('');
  const input = shallowRef(props.row.draft?.conclusion ?? props.row.conclusion ?? '');
  const score = shallowRef<number | undefined>(props.row.draft?.score ?? undefined);
  const privateNote = shallowRef(props.row.draft?.privateNote ?? '');
  const { data: original, loading, refresh } = useAuthorizedQuery(
    () => correcting ? props.row.interviewId : null,
    async id => (await interviewApi.reviewSummary(id)).data.entries.find(entry =>
      entry.participationId === props.row.participationId && entry.interviewerEmployeeId === props.access.employeeId),
    () => emit('denied')
  );
  const ready = computed(() => !correcting || !!original.value);
  watch(original, value => {
    if (!correcting) return;
    score.value = value?.score ?? undefined;
    input.value = value?.conclusion ?? '';
    privateNote.value = value?.privateNote ?? '';
  }, { flush: 'sync' });
  const answers = ref<FormAnswers>({ ...(props.row.draft?.formAnswers ?? props.row.formAnswers ?? {}) });
  const fields = ref<InstanceType<typeof FormFields>>();
  const { locked, sending, retry, problem, save } = useInterviewSubmit(() => {
    const body = resultBody(props.access, props.row, evaluation ? 'EVALUATION' : choice.value, input.value, requestId(),
      evaluation ? { score: score.value, privateNote: privateNote.value, draft: draft.value, correctionReason: reason.value } : undefined);
    if (typeof body === 'string') return body;
    const form = props.row.questionnaire;
    if (body.operation === 'EVALUATION' && form) {
      if (!body.draft && !fields.value?.validate()) return '请补齐面评必填项';
      body.formRevisionId = form.formRevisionId;
      body.formAnswers = currentAnswers(form.definition, answers.value);
    }
    return () => interviewApi.result(body);
  }, () => ready.value && (evaluation ? canEvaluate(props.access, props.row) || canCorrect(props.access, props.row) : canAttend(props.access, props.row)), emit);
</script>

<template>
  <a-modal open :title="evaluation ? $ui('填写评价') : $ui('登记出席')" :mask-closable="false" :closable="!sending" :keyboard="!sending"
    :ok-button-props="{ disabled: !ready }" :confirm-loading="sending" :cancel-button-props="{ disabled: sending }"
    :ok-text="retry ? $ui('按原请求重试') : draft ? $ui('保存草稿') : correcting ? $ui('更正评价') : evaluation ? $ui('提交评价') : $ui('确认登记')" @cancel="emit('close')" @ok="save">
    <p style="overflow-wrap: anywhere">
      <strong>{{ row.candidateName || $ui('候选人') }} · {{ row.openingTitle || $ui('职位') }}</strong>
      · {{ $ui('面试轮次') }} {{ row.roundNo }}
    </p>
    <p>{{ $ui('面试 #') }}{{ row.interviewId }} {{ $ui('· 应聘 #') }}{{ row.applicationId }} · {{ row.localDate }}</p>
    <p v-if="row.issuedVisit">{{ $ui('本次补录仅归属发放前的原场次。') }}</p>
    <p>{{ $ui('流程 v') }}{{ row.flowVersion }} {{ $ui('· 本场访问 #') }}{{ row.visitId }}</p>
    <a-spin v-if="loading" />
    <a-button v-else-if="!ready" @click="refresh">{{ $ui('重新加载') }}</a-button>
    <a-form v-else layout="vertical" :disabled="locked" @submit.prevent>
      <template v-if="evaluation">
        <a-form-item v-if="correcting" :label="$ui('更正原因')" required>
          <a-input v-model:value="reason" :maxlength="500" :aria-label="$ui('更正原因')" />
        </a-form-item>
        <a-checkbox v-else v-model:checked="draft">{{ $ui('仅保存草稿，仍计未交') }}</a-checkbox>
        <a-form-item :label="$ui('综合评分（1 至 5 分）')" required>
          <a-radio-group v-model:value="score" :aria-label="$ui('综合评分（1 至 5 分）')">
            <a-radio-button v-for="value in 5" :key="value" :value="value">{{ value }}</a-radio-button>
          </a-radio-group>
        </a-form-item>
        <a-form-item :label="$ui('共享评语')" required :extra="$ui('必评齐备后按本场互看设置展示。')">
          <a-textarea v-model:value="input" :aria-label="$ui('共享评语')" :rows="4" :maxlength="1000" show-count
            :placeholder="$ui('填写面试结论，不要包含联系方式等敏感信息')" />
        </a-form-item>
        <template v-if="row.questionnaire">
          <a-divider orientation="left">{{ $ui('私密面评') }} · v{{ row.questionnaire.revision }}</a-divider>
          <FormFields ref="fields" v-model="answers" :definition="row.questionnaire.definition" :disabled="locked" />
        </template>
        <a-form-item :label="$ui('私密备注（仅本人可见）')">
          <a-textarea v-model:value="privateNote" :aria-label="$ui('私密备注（仅本人可见）')" :rows="2" :maxlength="1000" show-count />
        </a-form-item>
      </template>
      <template v-else>
        <a-form-item :label="$ui('出席情况')" required>
          <a-radio-group v-model:value="choice">
            <a-radio value="PRESENT">{{ $ui('已出席') }}</a-radio>
            <a-radio value="ABSENT">{{ $ui('缺席') }}</a-radio>
          </a-radio-group>
        </a-form-item>
        <a-form-item v-if="choice === 'PRESENT'" :label="$ui('实际出席时间（北京时间）')" required :extra="$ui('格式示例：2026-03-20 09:30:00')">
          <a-input v-model:value="input" :placeholder="$ui('实际出席时间')" :maxlength="19" />
        </a-form-item>
      </template>
    </a-form>
    <a-alert type="warning" show-icon :message="problem ? $ui(problem) : (evaluation ? $ui('更正将保留原评价和署名。') : $ui('出席情况登记后无法修改，请确认本人实际到场情况。'))" />
  </a-modal>
</template>
