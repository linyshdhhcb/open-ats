<script setup lang="ts">
  import { computed, shallowRef } from 'vue';
  import { useUserStore } from '/@/store/auth/user-store';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import type { OpeningDetail, OpeningSeat, CapacityAction } from '/@/types/opening/opening-types';
  import type { RecruitingCompany } from '/@/types/recruiting/assignment-types';
  import { displayTime } from '/@/utils/application-stage-utils';
  import { balanced, canManageSeat, capacityMenus, pendingNotice, seatGroups } from '../opening-policy';
  import CapacityDialog from './capacity-dialog.vue';

  const props = defineProps<{ opening: OpeningDetail; company: RecruitingCompany; capture: () => () => boolean }>();
  const emit = defineEmits<{ refresh: []; denied: [] }>();
  const user = useUserStore();
  const pending = shallowRef<{ action: CapacityAction; seatId?: number; current: () => boolean }>();
  const historyAccess = computed(() => hasWebPermission('opening:unfreezeSeat') &&
    props.opening.allowedActions?.includes('OPENING_UNFREEZE_SEAT'));
  const freezes = computed(() => props.opening.seats.flatMap(seat =>
    (seat.freezes || []).map(item => ({ ...item, seatNo: seat.seatNo }))));
  const notice = computed(() => pendingNotice(props.opening) && props.opening.seats.length === props.opening.effectiveCount &&
    props.opening.seats.every(seat => seat.groupCode === 'ARRIVED' && !seat.anomaly));
  function allowed(action: CapacityAction, seatId?: number) {
    return hasWebPermission('opening:query') && hasWebPermission(capacityMenus[action]) &&
      canManageSeat(props.company, user.employeeId, props.opening, action, seatId);
  }
  function restriction(seat: OpeningSeat) {
    if (seat.anomaly) return '待核实';
    if (seat.frozen) return '已冻结';
    if (seat.available) return '可承诺';
    return seat.groupCode === 'IDLE' ? '暂不可承诺' : '不可重复承诺';
  }
</script>

<template>
  <section :aria-label="$ui('席位对账')">
    <h3>{{ $ui('有效席位') }} {{ opening.effectiveCount }} {{ $ui('· 可承诺') }} {{ opening.availableCount }} {{ $ui('· 已冻结') }} {{ opening.frozenCount }}</h3>
    <a-space wrap>
      <span>{{ $ui('空闲') }} {{ opening.idleCount }}</span>
      <span>{{ $ui('待答复') }} {{ opening.waitingResponseCount }}</span>
      <span>{{ $ui('待入职') }} {{ opening.pendingArrivalCount }}</span>
      <span>{{ $ui('待释放或异常') }} {{ opening.pendingReleaseCount }}</span>
      <span>{{ $ui('已到岗') }} {{ opening.arrivedCount }}</span>
    </a-space>
    <a-alert v-if="!balanced(opening)" type="warning" :message="$ui('席位数待核实，请刷新后核对。')" />
    <a-alert v-else-if="notice" type="info" :message="$ui('本轮全部有效席位已到岗，职位状态不自动改变。')">
      <template #description>
        {{ $ui('轮次 #') }}{{ opening.periodId }}
        <span v-if="opening.fullNotifiedAt"> · {{ displayTime(opening.fullNotifiedAt) }}{{ $ui('（北京）') }}</span>
        <a-button v-if="allowed('ackFullNotice')" type="link" size="small"
          @click="pending = { action: 'ackFullNotice', current: capture() }">{{ $ui('暂不关岗') }}</a-button>
      </template>
    </a-alert>
    <p v-else-if="opening.availableCount === 0">{{ $ui('暂无可承诺名额，收件状态以职位设置为准。') }}</p>
    <slot />
    <a-table row-key="seatId" :data-source="opening.seats" :pagination="false" size="small" :scroll="{ x: 830 }">
      <a-table-column :title="$ui('席位 / 编号')" key="seatNo">
        <template #default="{ record }">{{ record.seatNo }} / #{{ record.seatId }}</template>
      </a-table-column>
      <a-table-column :title="$ui('当前状态')" key="groupCode">
        <template #default="{ record }">{{ seatGroups[record.groupCode as OpeningSeat['groupCode']] || $ui('待核实') }}</template>
      </a-table-column>
      <a-table-column :title="$ui('承诺限制')" key="restriction">
        <template #default="{ record }">
          <a-tag :color="record.available ? 'success' : 'default'">{{ restriction(record) }}</a-tag>
          <a-tag v-if="record.anomaly && record.frozen">{{ $ui('已冻结') }}</a-tag>
        </template>
      </a-table-column>
      <a-table-column :title="$ui('负责人')" key="owner" data-index="ownerEmployeeId" />
      <a-table-column :title="$ui('首次开放（北京）')" key="openedAt">
        <template #default="{ record }">{{ displayTime(record.openedAt) }}</template>
      </a-table-column>
      <a-table-column :title="$ui('目标到岗日')" key="targetDate">
        <template #default="{ record }">{{ record.targetDate || $ui('未指定') }}</template>
      </a-table-column>
      <a-table-column :title="$ui('操作')" key="action" fixed="right" :width="70">
        <template #default="{ record }">
          <a-button v-if="allowed('freezeSeat', record.seatId)" type="link" size="small"
            @click="pending = { action: 'freezeSeat', seatId: record.seatId, current: capture() }">{{ $ui('冻结') }}</a-button>
          <a-button v-else-if="allowed('unfreezeSeat', record.seatId)" type="link" size="small"
            @click="pending = { action: 'unfreezeSeat', seatId: record.seatId, current: capture() }">{{ $ui('解冻') }}</a-button>
        </template>
      </a-table-column>
    </a-table>
    <details v-if="freezes.length">
      <summary>{{ $ui('冻结记录（北京） ·') }} {{ freezes.length }} {{ $ui('条') }}</summary>
      <div v-for="entry in freezes" :key="entry.freezeId">
        <strong>{{ $ui('第') }} {{ entry.seatNo }} {{ $ui('席') }}</strong> · {{ displayTime(entry.startedAt) }} {{ $ui('至') }} {{ entry.endedAt ? displayTime(entry.endedAt) : $ui('现在') }}
        <span v-if="historyAccess && entry.endedAt && entry.endedBy"> {{ $ui('· 解冻人 #') }}{{ entry.endedBy }}</span>
        <div v-if="historyAccess && entry.freezeReason">{{ $ui('冻结原因 ·') }} {{ entry.freezeReason }}</div>
        <div v-if="historyAccess && entry.unfreezeReason">{{ $ui('解冻原因 ·') }} {{ entry.unfreezeReason }}</div>
      </div>
    </details>
    <CapacityDialog v-if="pending && pending.current()" :company="company" :opening="opening"
      :action="pending.action" :seat-id="pending.seatId" :current="pending.current"
      @refresh="emit('refresh')" @close="pending = undefined" @denied="emit('denied')" />
  </section>
</template>

<style scoped>
  h3 { margin: 24px 0 12px; color: inherit; }
  .ant-alert, .ant-table-wrapper, p, details, details > div { margin-top: 12px; }
  details { overflow-wrap: anywhere; }
  summary { cursor: pointer; }
</style>
