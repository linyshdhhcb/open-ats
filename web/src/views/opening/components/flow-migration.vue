<script setup lang="ts">
  import { computed, onScopeDispose, ref, shallowRef } from 'vue';
  import { message } from 'ant-design-vue';
  import { ui } from '/@/i18n/ui';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { vFocusError } from '/@/directives/focus-error-directive';
  import { requestId } from '/@/utils/recruiting-id-utils';
  import { displayStage, stageLabels } from '/@/utils/application-stage-utils';
  import { flowMigrationApi, type MigrationCommand, type MigrationPreview } from '/@/api/application/flow-migration-api';
  import type { Opening } from '/@/types/opening/opening-types';

  const props = defineProps<{ opening: Opening; capture: () => () => boolean }>();
  const emit = defineEmits<{ saved: []; denied: [] }>();
  const blockers: Record<string, string> = {
    TERMINAL: '申请已终结', COMMITMENT: '录用承诺尚未结清', CLOSED: '本轮职位已关闭', PAUSED: '应聘已暂停',
    CASE: '待核实撤回、转荐或更正', SCREEN: '筛选尚未结束', INVITE: '面试邀约结果待核实', INTERVIEW: '本次访问已有面试',
    OFFER: '已有录用单或未结占用', CLOCK: '现有期限无法迁移', CHANGED: '迁移后已办理，需人工核对',
    UNAVAILABLE: '目标流程已停用或不可用', CURRENT: '已在目标流程', GATE: '阶段关口不等价',
  };
  const systemStages = new Set(['WAIT_RESPONSE', 'PENDING_ARRIVAL', 'REJECTED', 'ARRIVED', 'OFFER_CLOSED']);
  function stageName(stage: string, flowVersion?: number) {
    // A business node in a custom flow can reuse a v1 code with a different meaning.
    const builtin = (flowVersion === 1 || systemStages.has(stage)) && Object.hasOwn(stageLabels, stage);
    const names = (preview.value ?? list.value)?.stageLabels;
    const label = flowVersion == null ? undefined : names?.[flowVersion]?.[stage];
    return displayStage({ stage, flowVersion, stageLabel: label || (builtin ? stageLabels[stage] : stage) });
  }
  const selected = ref<number[]>([]);
  const list = shallowRef<MigrationPreview>();
  const preview = shallowRef<MigrationPreview>();
  const retry = shallowRef<MigrationCommand>();
  const revert = ref(false);
  const busy = ref(false);
  const reason = ref('');
  const error = ref('');
  const current = shallowRef<() => boolean>();
  const base = computed(() => hasWebPermission('application:board') && hasWebPermission('application:advance'));
  const migrate = computed(() => base.value && hasWebPermission('application:migrate')
    && props.opening.allowedActions?.includes('APPLICATION_MIGRATE'));
  const compensate = computed(() => base.value && hasWebPermission('application:migrateRevert')
    && props.opening.allowedActions?.includes('APPLICATION_MIGRATE_REVERT'));
  const canConfirm = computed(() => revert.value ? compensate.value : migrate.value && hasWebPermission('application:migrateExecute'));
  const viewing = computed(() => !!current.value?.() && (revert.value ? compensate.value : migrate.value));
  const rows = computed(() => preview.value?.rows ?? list.value?.rows ?? []);

  function reset() {
    current.value = undefined;
    selected.value = [];
    list.value = preview.value = retry.value = undefined;
    reason.value = error.value = '';
  }
  onScopeDispose(reset);

  function toggle(id: number) {
    selected.value = selected.value.includes(id)
      ? selected.value.filter(item => item !== id) : [...selected.value, id];
  }

  function start(undo: boolean) {
    reset();
    revert.value = undo;
    current.value = props.capture();
    load();
  }

  function failed(e: unknown, command?: MigrationCommand) {
    const response = e as { data?: { code?: number }; response?: { status?: number } };
    if (response?.data?.code === 30005 || response?.response?.status === 403) {
      reset();
      emit('denied');
      return;
    }
    if (command && !response?.data?.code) {
      retry.value = command;
      error.value = '结果待核实，请按原请求重试';
    } else {
      retry.value = preview.value = undefined;
      error.value = '办理条件已变化，请重新预览';
    }
  }

  async function load(after?: number, check = false) {
    if (!viewing.value || busy.value) return;
    const checkSession = current.value!;
    busy.value = true;
    error.value = '';
    if (!check) {
      preview.value = list.value = undefined;
      selected.value = [];
    }
    try {
      const result = await flowMigrationApi.preview(revert.value, {
        openingId: props.opening.openingId, ids: check ? [...selected.value] : undefined, after,
      });
      if (!viewing.value || !checkSession()) return;
      if (check) preview.value = result.data;
      else list.value = result.data;
    } catch (e) {
      if (viewing.value && checkSession()) failed(e);
    } finally {
      busy.value = false;
    }
  }

  async function confirm() {
    if (busy.value || !viewing.value || !canConfirm.value || !preview.value?.allowed
      || !preview.value.digest || !reason.value.trim()) return;
    const checkSession = current.value!;
    const command = retry.value ?? {
      openingId: props.opening.openingId,
      mappings: preview.value.rows.map(({ blocker: _blocker, ...mapping }) => mapping),
      requestId: requestId(),
      previewDigest: preview.value.digest, reason: reason.value.trim(),
    };
    busy.value = true;
    try {
      const result = await flowMigrationApi.execute(revert.value, command);
      if (!viewing.value || !checkSession()) return;
      message.success(ui('办理成功，批次') + ' ' + result.data[0].batchId);
      reset();
      emit('saved');
    } catch (e) {
      if (viewing.value && checkSession()) failed(e, command);
    } finally {
      busy.value = false;
    }
  }
</script>

<template>
  <a-button v-if="migrate" @click="start(false)">{{ $ui('迁移在途应聘') }}</a-button>
  <a-button v-if="compensate" @click="start(true)">{{ $ui('回退在途迁移') }}</a-button>
  <a-modal v-if="viewing" :open="true" :title="revert ? $ui('回退在途迁移') : $ui('迁移在途应聘')"
    width="min(850px, 96vw)" :mask-closable="false" :closable="!busy" :keyboard="!busy" @cancel="!busy && reset()">
    <p>{{ opening.title }} · {{ $ui('已选应聘') }} {{ selected.length }}</p>
    <a-alert type="info" :message="$ui('仅迁移等价阶段。保留历史访问和实际截止日，不发送邀约。')" />
    <a-table :loading="busy" :data-source="rows" row-key="applicationId" size="small"
      :pagination="false" :scroll="{ x: 640, y: 345 }">
      <a-table-column :title="$ui('应聘编号')" :width="122">
        <template #default="{ record }">
          <a-checkbox v-if="!preview" :checked="selected.includes(record.applicationId)" :disabled="busy || !!record.blocker"
            @change="toggle(record.applicationId)">
            #{{ record.applicationId }}
          </a-checkbox>
          <span v-else>#{{ record.applicationId }}</span>
        </template>
      </a-table-column>
      <a-table-column :title="$ui('原流程与访问')">
        <template #default="{ record }">
          <span class="stage">v{{ record.sourceFlow }} · {{ $ui(stageName(record.sourceStage, record.sourceFlow)) }}</span>
          <span v-if="record.visitId"> #{{ record.visitId }}</span>
        </template>
      </a-table-column>
      <a-table-column :title="$ui('目标流程')">
        <template #default="{ record }">
          <span v-if="record.targetStage" class="stage">v{{ record.targetFlow }} · {{ $ui(stageName(record.targetStage, record.targetFlow)) }}</span>
          <span v-else>—</span>
        </template>
      </a-table-column>
      <a-table-column :title="$ui('核对结果')">
        <template #default="{ record }">
          <span v-if="record.blocker">{{ $ui(blockers[record.blocker] ?? '待核实') }}</span>
          <a-tag v-else color="success">{{ $ui('可办理') }}</a-tag>
          <span v-if="revert && record.compensates">{{ $ui('原迁移项') }} #{{ record.compensates }}</span>
        </template>
      </a-table-column>
    </a-table>
    <a-form v-if="preview?.allowed" layout="vertical">
      <a-form-item required :label="$ui('办理原因')">
        <a-input v-model:value="reason" :maxlength="200" :disabled="busy || !!retry" />
      </a-form-item>
    </a-form>
    <a-alert v-if="error" v-focus-error="error" type="error" :message="$ui(error)" />
    <template #footer>
      <a-space wrap>
        <a-button :disabled="busy" @click="reset">{{ $ui('关闭') }}</a-button>
        <a-button v-if="!retry" :disabled="busy" @click="load()">{{ $ui('重新加载') }}</a-button>
        <a-button v-if="list?.next && !preview" :disabled="busy" @click="load(list?.next)">{{ $ui('下一页') }}</a-button>
        <a-button v-if="!preview" type="primary" :disabled="busy || !selected.length" @click="load(undefined, true)">
          {{ $ui('预览所选应聘') }}
        </a-button>
        <a-button v-if="preview?.allowed && canConfirm" type="primary" :disabled="!reason.trim()" :loading="busy" @click="confirm">
          {{ retry ? $ui('按原请求重试') : revert ? $ui('确认回退') : $ui('确认迁移') }} ({{ selected.length }})
        </a-button>
      </a-space>
    </template>
  </a-modal>
</template>

<style scoped>
  .ant-table-wrapper, .ant-alert, .ant-form { margin-block: 14px; }
  .stage { overflow-wrap: anywhere; }
</style>
