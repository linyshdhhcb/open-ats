<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import { computed, ref } from 'vue';
  import { message } from 'ant-design-vue';
  import { referralApi as api, type Work } from '/@/api/application/referral-api';
  const props = defineProps<{ work: Work }>();
  const emit = defineEmits<{ close: []; refresh: [] }>();
  const r = props.work.row;
  const busy = ref(false);
  const accepted = ref<boolean>();
  const evidence = ref('');
  const resume = ref('');
  const application = ref<number>();
  const separate = ref(false);
  const amount = ref<number>(Number(props.work.entries[0]?.amount ?? 0));
  const currency = ref(props.work.entries[0]?.currency ?? 'CNY');
  const actions: Record<string,string> = { ELIGIBLE:'登记奖励资格', DENIED:'记录不达标原因', PAID:'登记财务回执', REVERSED:'登记冲销' };
  const next = computed(() => {
    const last = props.work.entries.at(-1)?.action;
    if (!last) return r.arrived ? 'ELIGIBLE' : 'DENIED';
    return last === 'ELIGIBLE' ? 'PAID' : last === 'PAID' ? 'REVERSED' : '';
  });
  async function save(action: () => Promise<unknown>) {
    if (busy.value) return;
    busy.value = true;
    try {
      await action();
      message.success(ui('已记录'));
      emit('refresh');
    } finally { busy.value = false; }
  }
  function verify() {
    return save(() => api.verify(r.id, accepted.value!, evidence.value, application.value, resume.value, separate.value));
  }
  function reward() {
    return save(() => api.reward(r.id,r.version,next.value,amount.value,currency.value,evidence.value));
  }
</script>

<template>
  <a-drawer open :title="$ui('内推办理')" width="min(560px,100vw)" @close="emit('close')">
    <a-space direction="vertical" :size="14" style="width:100%">
      <strong>{{ r.name }} · {{ r.title }}</strong>
      <div>{{ $ui('推荐人') }} {{ r.employeeName }} · {{ new Date(r.createdAt).toLocaleString() }}</div>
      <div>{{ r.email }}</div>
      <div v-if="r.application">{{ $ui('应聘 #') }}{{ r.application }} {{ $ui('· 规则 v') }}{{ r.rule }} · {{ r.arrived ? $ui('已核实到岗') : $ui('未核实到岗') }}</div>
      <div v-if="r.confirmed">{{ new Date(r.confirmed).toLocaleString() }} · {{ r.evidence }}</div>
      <div v-if="r.untilAt">{{ r.protectedNow ? $ui('保护至') : $ui('保护已结束') }} {{ new Date(r.untilAt).toLocaleString() }}</div>
      <div v-if="r.winner">{{ $ui('归属版本') }} {{ r.version }} {{ $ui('· 推荐 #') }}{{ r.winner }} · {{ r.reason }}</div>
      <a-alert v-if="r.disputed" type="warning" :message="$ui('归属争议中，暂停奖励办理。请对照相同应聘号的推荐记录。')" />
      <template v-if="work.verify && r.status === 'PENDING'">
        <a-alert v-if="r.expired" :message="$ui('当前职位已停止受理')" />
        <a-radio-group v-model:value="accepted">
          <a-radio :value="true" :disabled="r.expired">{{ $ui('本人同意投递') }}</a-radio>
          <a-radio :value="false">{{ $ui('本人拒绝') }}</a-radio>
        </a-radio-group>
        <template v-if="accepted">
          <a-input-number v-model:value="application" :min="1" :precision="0" style="width:100%" :placeholder="$ui('同次已有应聘请填写应聘编号，新应聘留空')" />
          <template v-if="!application">
            <a-textarea v-model:value="resume" :rows="6" :maxlength="10000" :placeholder="$ui('本人提供的简历正文（Markdown）')" />
            <a-checkbox v-model:checked="separate">{{ $ui('已核实同邮箱属于不同人，单独建档') }}</a-checkbox>
          </template>
        </template>
        <a-input v-model:value="evidence" :maxlength="120" :placeholder="$ui('本人意向与身份核实依据')" />
        <a-button type="primary" :loading="busy" :disabled="accepted == null || !evidence.trim() || (accepted && !application && !resume.trim())" @click="verify">{{ $ui('确认核实结果') }}</a-button>
      </template>
      <template v-if="work.decide && r.disputed && r.status === 'CONFIRMED'">
        <a-textarea v-model:value="evidence" :maxlength="240" :placeholder="$ui('裁定依据')" />
        <a-button :loading="busy" :disabled="!evidence.trim()" @click="save(() => api.decide(r.id,r.version,evidence))">{{ $ui('裁定归属推荐 #') }}{{ r.id }}</a-button>
      </template>
      <template v-if="work.finance && !r.disputed && r.winner === r.id">
        <a-divider>{{ $ui('奖励台账') }}</a-divider>
        <p v-for="item in work.entries" :key="item.action">{{ actions[item.action] }} · {{ item.currency }} {{ item.amount }} · {{ item.receipt }} · {{ new Date(item.createdAt).toLocaleString() }}</p>
        <template v-if="next">
          <p>{{ next === 'DENIED' ? $ui('仅在应聘已结束且未到岗时可记录不达标原因。') : $ui('仅登记财务结果，不触发支付。') }}</p>
          <a-space v-if="next === 'ELIGIBLE'">
            <a-input-number v-model:value="amount" :min="0.01" :precision="2" :placeholder="$ui('奖励金额')" />
            <a-input v-model:value="currency" :maxlength="3" :placeholder="$ui('币种')" />
          </a-space>
          <a-input v-model:value="evidence" :maxlength="120" :placeholder="$ui('依据、回执号或冲销原因')" />
          <a-button :loading="busy" :disabled="!evidence.trim()" @click="reward">{{ actions[next] }}</a-button>
        </template>
      </template>
    </a-space>
  </a-drawer>
</template>
