<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import { computed, ref } from 'vue';
  import type { FlowDefinition, FlowNode } from '/@/types/application/flow-types';
  import { edgeFor, nextCode, systemNodes } from '../flow-policy';

  const props = defineProps<{ definition: FlowDefinition; editable: boolean }>();
  const d = computed(() => props.definition);
  const notice = ref('');
  const ordinary = computed(() => d.value.nodes.filter(row => !systemNodes.includes(row.key)));
  const options = computed(() => ordinary.value.map(row => ({ value: row.key, label: row.label + ' · ' + row.key })));
  const reasons = computed(() => d.value.reasons.map(row => ({ value: row.code, label: row.label + ' · ' + row.code })));
  const metrics = [{ value: 'SCREENING', get label() { return ui('初筛'); } }, { value: 'INTERVIEW', get label() { return ui('面试'); } }];
  const capabilities = [
    { value: 'ADVANCE', get label() { return ui('推进'); } }, { value: 'INTERVIEW', get label() { return ui('约面'); } },
    { value: 'DRAFT', get label() { return ui('拟稿'); } }, { value: 'ISSUE', get label() { return ui('发放'); } },
  ];
  const actions = [
    { value: 'ADVANCE', get label() { return ui('推进'); } }, { value: 'RETURN', get label() { return ui('退回'); } }, { value: 'ISSUE', get label() { return ui('发放'); } },
  ];
  const lockedActions: Record<string, string> = { ACCEPT: '接受', REJECT: '拒绝', ARRIVE: '到岗' };
  function reorder() {
    d.value.nodes.forEach((row, i) => { row.order = i + 1; });
    notice.value = '';
  }
  function move(node: FlowNode, offset: number) {
    const rows = d.value.nodes;
    const i = rows.indexOf(node);
    if (i < 0 || !rows[i + offset] || systemNodes.includes(rows[i + offset].key)) return;
    rows.splice(i, 1);
    rows.splice(i + offset, 0, node);
    reorder();
  }
  function addNode() {
    const key = nextCode('STAGE_', d.value.nodes.map(row => row.key));
    d.value.nodes.splice(ordinary.value.length, 0, {
      key, label: '', order: 0, metricKey: 'SCREENING', capabilities: ['ADVANCE'], start: false, terminal: false,
    });
    reorder();
  }
  function remove(code: string, reason = false) {
    const impacted = d.value.edges.flatMap((edge, i) =>
      (reason ? edge.reasonCodes.includes(code) : [edge.from, edge.to].includes(code)) ? [i + 1] : []);
    if (impacted.length) {
      notice.value = code + ' 被以下连线引用，请先调整连线 ' + impacted.join('、');
      return;
    }
    if (reason) d.value.reasons = d.value.reasons.filter(row => row.code !== code);
    else d.value.nodes = d.value.nodes.filter(row => row.key !== code);
    reorder();
  }
  function start(key: string) {
    d.value.nodes.forEach(row => { row.start = row.key === key; });
  }
  function addReason() {
    const code = nextCode('REASON_', d.value.reasons.map(row => row.code));
    d.value.reasons.push({ code, label: '', needsNote: false });
  }
</script>

<template>
  <a-alert v-if="notice" :message="notice" type="warning" closable @close="notice = ''" />
  <a-tabs>
    <a-tab-pane key="nodes" :tab="$ui('节点和统计')">
      <a-button v-if="editable" :disabled="d.nodes.length >= 64" @click="addNode">{{ $ui('新增节点') }}</a-button>
      <section v-for="(node, index) in ordinary" :key="node.key">
        <a-space wrap>
          <strong>{{ node.order }} · {{ node.key }}</strong>
          <a-input v-model:value="node.label" :aria-label="$ui('节点名称')" :placeholder="$ui('节点名称')" :maxlength="100" :disabled="!editable" />
          <a-radio name="flow-start" :checked="node.start" :disabled="!editable" @change="start(node.key)">{{ $ui('起点') }}</a-radio>
          <a-select v-model:value="node.metricKey" :aria-label="$ui('统计归组')" :disabled="!editable" :options="metrics" />
          <template v-if="editable">
            <a-button size="small" :disabled="index === 0" @click="move(node, -1)">{{ $ui('上移') }}</a-button>
            <a-button size="small" :disabled="index === ordinary.length - 1" @click="move(node, 1)">{{ $ui('下移') }}</a-button>
            <a-button size="small" danger @click="remove(node.key)">{{ $ui('删除') }}</a-button>
          </template>
        </a-space>
        <div>{{ $ui('办理能力') }}　<a-checkbox-group v-model:value="node.capabilities" :disabled="!editable" :options="capabilities" /></div>
      </section>
      <h4>{{ $ui('录用节点由系统维护') }}</h4>
      <a-space wrap>
        <a-tag v-for="node in d.nodes.filter(n => systemNodes.includes(n.key))" :key="node.key">
          {{ node.label }} · {{ node.key }}{{ node.terminal ? $ui(' · 终态') : '' }}
        </a-tag>
      </a-space>
    </a-tab-pane>
    <a-tab-pane key="edges" :tab="$ui('连线')">
      <p>{{ $ui('业务角色限招聘专员 R04。流程配置不会授予分工权限。系统答复和到岗路径只读。') }}</p>
      <a-button v-if="editable" :disabled="d.edges.length >= 256" @click="d.edges.push(edgeFor('ADVANCE'))">{{ $ui('新增连线') }}</a-button>
      <section v-for="(edge, i) in d.edges" :key="i">
        <template v-if="lockedActions[edge.action]">
          {{ i + 1 }} · {{ edge.from }} → {{ lockedActions[edge.action] }} → {{ edge.to }} · {{ edge.permission }}
        </template>
        <template v-else>
          <a-space wrap>
            <strong>{{ i + 1 }}</strong>
            <a-select v-model:value="edge.from" :options="options" :placeholder="$ui('来源')" :aria-label="$ui('来源节点')" :disabled="!editable" />
            <a-select :value="edge.action" :options="actions" :aria-label="$ui('动作')" :disabled="!editable"
              @change="(value: 'ADVANCE' | 'RETURN' | 'ISSUE') => d.edges[i] = edgeFor(value, edge.from, edge.action === 'ISSUE' ? '' : edge.to)" />
            <span v-if="edge.action === 'ISSUE'">{{ $ui('待答复') }}</span>
            <a-select v-else v-model:value="edge.to" :options="options" :placeholder="$ui('目标')" :aria-label="$ui('目标节点')" :disabled="!editable" />
            <a-button v-if="editable" size="small" danger @click="d.edges.splice(i, 1)">{{ $ui('删除连线') }}</a-button>
          </a-space>
          <div>{{ edge.permission }} · {{ edge.roles.join('、') }}</div>
          <a-space v-if="edge.action !== 'ISSUE'" wrap>
            <a-checkbox :checked="edge.conditions.includes('INTERVIEW_COMPLETED')" :disabled="!editable"
              @change="edge.conditions = edge.conditions.length ? [] : ['INTERVIEW_COMPLETED']">{{ $ui('须已完成面试') }}</a-checkbox>
            <a-checkbox v-model:checked="edge.reasonRequired" :disabled="!editable || edge.action === 'RETURN'">{{ $ui('原因必填') }}</a-checkbox>
            <a-select v-model:value="edge.reasonCodes" mode="multiple" :options="reasons" :aria-label="$ui('可选原因')"
              :placeholder="$ui('先在原因页新增')" :disabled="!editable" />
          </a-space>
        </template>
      </section>
    </a-tab-pane>
    <a-tab-pane key="reasons" :tab="$ui('原因')">
      <a-button v-if="editable" :disabled="d.reasons.length >= 64" @click="addReason">{{ $ui('新增原因') }}</a-button>
      <a-empty v-if="!d.reasons.length" :description="$ui('尚未配置原因')" />
      <section v-for="reason in d.reasons" :key="reason.code">
        <a-space wrap>
          <strong>{{ reason.code }}</strong>
          <a-input v-model:value="reason.label" :aria-label="$ui('原因名称')" :maxlength="100" :disabled="!editable" />
          <a-checkbox v-model:checked="reason.needsNote" :disabled="!editable">{{ $ui('另填说明') }}</a-checkbox>
          <a-button v-if="editable" size="small" danger @click="remove(reason.code, true)">{{ $ui('删除原因') }}</a-button>
        </a-space>
      </section>
    </a-tab-pane>
  </a-tabs>
</template>

<style scoped>
  section { padding: 12px 0; overflow-wrap: anywhere; }
  section > div + div { margin-top: 8px; }
  .ant-select { min-width: 148px; max-width: 260px; }
  .ant-select-multiple { min-width: 224px; }
</style>
