<script setup lang="ts">
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { useUserStore } from '/@/store/auth/user-store';
  import { openingApi } from '/@/api/opening/opening-api';
  import type { RecruitingCompany } from '/@/types/recruiting/assignment-types';
  import { withinReadScope } from '../opening-policy';

  const props = defineProps<{ openingId: number; company: RecruitingCompany }>();
  const emit = defineEmits<{ close: []; denied: [] }>();
  const user = useUserStore();
  const { data, loading, refresh } = useAuthorizedQuery(
    () => hasWebPermission('opening:query') ? props.openingId : null,
    async id => {
      const opening = (await openingApi.detail(id)).data;
      if (opening.openingId !== id || !withinReadScope(props.company, user.employeeId, opening)) {
        throw new Error('职位范围已变更，请刷新');
      }
      return opening;
    },
    () => emit('denied')
  );
</script>

<template>
  <a-drawer title="职位详情" :open="true" width="min(680px, 100vw)" @close="emit('close')">
    <a-spin v-if="loading" />
    <a-result v-else-if="!data" status="warning" title="无法加载职位">
      <template #extra><a-button @click="refresh">重新加载</a-button></template>
    </a-result>
    <template v-else>
      <a-descriptions :title="data.title" :column="2" size="small">
        <a-descriptions-item label="公司">{{ company.companyName }}</a-descriptions-item>
        <a-descriptions-item label="职位编号">{{ data.openingId }}</a-descriptions-item>
        <a-descriptions-item label="所属部门">{{ company.departmentNames?.[data.departmentId] || '部门 ' + data.departmentId }}</a-descriptions-item>
        <a-descriptions-item label="工作地">{{ data.location }}</a-descriptions-item>
        <a-descriptions-item label="负责人员工编号">{{ data.ownerEmployeeId }}</a-descriptions-item>
        <a-descriptions-item label="目标到岗日">{{ data.targetDate || '未指定' }}</a-descriptions-item>
        <a-descriptions-item label="开放时间">{{ new Date(data.openedAt).toLocaleString() }}</a-descriptions-item>
      </a-descriptions>
      <h3>招聘名额　{{ data.availableCount }} / {{ data.seatCount }} 可用</h3>
      <a-table row-key="seatId" :data-source="data.seats" :pagination="false" size="small" :scroll="{ x: 530 }">
        <a-table-column title="序号" key="seatNo" data-index="seatNo" />
        <a-table-column title="名额编号" key="seatId" data-index="seatId" />
        <a-table-column title="状态" key="status">
          <template #default="{ record }">
            <a-badge v-if="record.status === 'OPEN'" status="success" text="可用" />
            <a-badge v-else-if="record.status === 'OCCUPIED'" status="processing" text="已占用" />
            <a-badge v-else-if="record.status === 'FILLED'" status="default" text="已填补" />
            <span v-else>待核实</span>
          </template>
        </a-table-column>
        <a-table-column title="负责人" key="owner" data-index="ownerEmployeeId" />
        <a-table-column title="首次开放" key="openedAt">
          <template #default="{ record }">{{ new Date(record.openedAt).toLocaleString() }}</template>
        </a-table-column>
        <a-table-column title="目标到岗日" key="targetDate">
          <template #default="{ record }">{{ record.targetDate || '未指定' }}</template>
        </a-table-column>
      </a-table>
    </template>
  </a-drawer>
</template>

<style scoped lang="less">
  h3 { margin: 24px 0 12px; color: inherit; font-weight: 600; }
  :deep(.ant-descriptions-item-content), :deep(.ant-descriptions-title) { overflow-wrap: anywhere; }
</style>
