<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import { computed, ref, watch } from 'vue';
  import { message } from 'ant-design-vue';
  import StaffPicker from '/@/views/recruiting/components/staff-picker.vue';
  import { screenApi } from '/@/api/application/screen-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';

  const props = defineProps<{ applicationId: number; name: string; initialOpen?: boolean }>();
  const emit = defineEmits<{ finish: [] }>();
  const open = ref(props.initialOpen);
  watch(open, visible => { if (!visible && props.initialOpen) emit('finish'); });
  const busy = ref(false);
  const summary = ref<string[]>([]);
  const employees = ref(['']);
  const approved = ref(false);
  const replacing = ref<number>();
  const basis = ref('');
  const decision = ref<string>();
  const decisions = { PASS: '通过', STOP: '不通过', RETURN: '退回补充' };
  const { data, refresh, loading } = useAuthorizedQuery(() => open.value ? props.applicationId : null,
    async id => (await screenApi.panel(id)).data);
  const current = computed(() => data.value?.history[0]?.round);
  const changed = computed(() => current.value?.resumeId !== data.value?.resumeId);
  function reset(task?: number) {
    employees.value = [''];
    replacing.value = task;
    decision.value = undefined;
    basis.value = '';
    summary.value = [];
    approved.value = false;
  }
  async function save(review: boolean) {
    const panel = data.value;
    if (!panel || busy.value) return;
    busy.value = true;
    try {
      if (review && current.value && decision.value) {
        await screenApi.review(props.applicationId, current.value.roundId, decision.value, basis.value);
      } else if (!review) {
        await screenApi.dispatch({ applicationId: props.applicationId, visitId: panel.visitId, resumeId: panel.resumeId,
          roundId: current.value?.roundId ?? 0, employees: employees.value.map(Number), replaceTask: replacing.value,
          summary: summary.value, approved: approved.value });
      }
      message.success(ui('筛选记录已更新'));
      reset();
      refresh();
    } finally {
      busy.value = false;
    }
  }
</script>
<template>
  <a-button v-if="!initialOpen" size="small" @click="reset(); open = true">{{ $ui('简历筛选') }}</a-button>
  <a-drawer v-model:open="open" :title="$ui('简历筛选 · ') + name" width="min(520px, 100vw)" :closable="!busy" :mask-closable="!busy">
    <a-spin v-if="loading" />
    <a-button v-else-if="!data" @click="refresh">{{ $ui('重新加载') }}</a-button>
    <template v-else>
      <a-button :disabled="busy" @click="reset(); refresh()">{{ $ui('刷新评估进度') }}</a-button>
      <a-alert v-if="current && changed" :message="$ui('材料已更新，请查看最新简历后重新核准摘要和派单。')" />
      <section v-for="item in data.history" :key="item.round.roundId">
        <h3>{{ $ui('第') }} {{ item.round.roundNo }} {{ $ui('轮 · 材料 #') }}{{ item.round.resumeId }}</h3>
        <p>{{ item.round.approvedSummary }}</p>
        <p v-for="task in item.evaluations" :key="task.taskId">
          {{ $ui('员工 #') }}{{ task.employeeId }} · {{ task.replaced ? $ui('已改派') : task.submitted ? task.score == null ? $ui('已提交') : task.score + $ui(' 分 · ') + task.comment : task.drafted ? $ui('草稿未交') : $ui('未起草') }}
          <a-button v-if="!changed && item.round === current && !current.decision && !task.replaced && !task.submitted"
            type="link" @click="reset(task.taskId)">{{ $ui('改派') }}</a-button>
        </p>
        <p v-if="item.round.decision">{{ $ui('复核人 #') }}{{ item.round.reviewedBy }} · {{ decisions[item.round.decision as keyof typeof decisions] }} · {{ item.round.basis }}</p>
        <a-divider />
      </section>
      <template v-if="changed || replacing">
        <template v-if="!replacing">
          <h3>{{ $ui('材料 #') }}{{ data.resumeId }} {{ $ui('· 核准匿名摘要') }}</h3>
          <a-checkbox-group v-model:value="summary" :options="data.fields" />
          <p><a-checkbox v-model:checked="approved">{{ $ui('已核对本版材料，确认以上内容可供匿名评估') }}</a-checkbox></p>
        </template>
        <h3>{{ replacing ? $ui('选择接替人') : $ui('选择评估人') }}</h3>
        <div v-for="(_, index) in employees" :key="index" class="person">
          <StaffPicker v-model:value="employees[index]" purpose="screen" :company-id="data.companyId" :department-id="data.departmentId" />
          <a-button v-if="employees.length > 1 && index === employees.length - 1" @click="employees.splice(index, 1)">{{ $ui('移除') }}</a-button>
        </div>
        <a-space wrap>
          <a-button v-if="!replacing && employees.length < 6" @click="employees.push('')">{{ $ui('添加评估人') }}</a-button>
          <a-button v-if="replacing" @click="reset()">{{ $ui('取消改派') }}</a-button>
          <a-button type="primary" :loading="busy" :disabled="employees.some(id => !id) || (!replacing && (!approved || !summary.length))"
            @click="save(false)">{{ replacing ? $ui('确认改派') : $ui('确认派单') }}</a-button>
        </a-space>
      </template>
      <template v-else-if="current && !current.decision">
        <h3>{{ $ui('人工复核') }}</h3>
        <a-radio-group v-model:value="decision">
          <a-radio v-for="(label, value) in decisions" :key="value" :value="value">{{ $ui(label) }}</a-radio>
        </a-radio-group>
        <p><a-textarea v-model:value="basis" :maxlength="500" :rows="3" :placeholder="decision === 'RETURN' ? $ui('请填写候选人可见的补充要求') : $ui('填写复核依据')" /></p>
        <a-button type="primary" :loading="busy" :disabled="!decision || !basis.trim()" @click="save(true)">{{ $ui('确认复核') }}</a-button>
      </template>
      <a-alert v-else-if="current" :message="current.decision === 'PASS' ? $ui('已通过，可回看板推进') : current.decision === 'RETURN' ? $ui('等待候选人补件') : $ui('未通过，请按流程办理淘汰')" />
    </template>
  </a-drawer>
</template>
<style scoped>
  .person { display: flex; gap: 8px; margin-bottom: 12px; }
  .person :deep(.ant-select) { flex: 1; min-width: 0; }
  section { overflow-wrap: anywhere; }
</style>
