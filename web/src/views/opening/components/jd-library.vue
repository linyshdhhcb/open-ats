<script setup lang="ts">
  import { uiDateTime } from '/@/i18n/ui';
  import { computed, shallowRef, watch } from 'vue';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { openingApi } from '/@/api/opening/opening-api';
  import type { RecruitingCompany } from '/@/types/recruiting/assignment-types';
  import type { JdTemplate, TemplateQuery } from '/@/types/opening/jd-types';
  import { templateInScope } from '../jd-policy';
  import JdContent from './jd-content.vue';
  import JdDialog from './jd-dialog.vue';

  const props = defineProps<{ company: RecruitingCompany; writable: boolean }>();
  const emit = defineEmits<{ denied: []; close: [] }>();
  const filters = shallowRef<TemplateQuery>({ companyId: props.company.companyId, pageNum: 1, pageSize: 10 });
  const history = shallowRef<JdTemplate>();
  const selected = shallowRef<JdTemplate>();
  const dialog = shallowRef<{ row?: JdTemplate; disable?: boolean; valid: () => boolean }>();
  const departments = computed(() => props.company.departmentIds.map(value => ({
    label: props.company.departmentNames?.[value] ?? '部门 ' + value, value,
  })));
  const { data, loading, ready, refresh, capture } = useAuthorizedQuery(() => filters.value, async key => {
    const page = (await openingApi.templatePage(key)).data;
    if (!page.list.every(row => templateInScope(props.company, row) && (!key.templateId || row.templateId === key.templateId)))
      throw new Error('模板范围已变化');
    return page;
  }, () => emit('denied'));
  watch(filters, () => { selected.value = undefined; dialog.value = undefined; }, { flush: 'sync' });
  function inspect(row?: JdTemplate) {
    history.value = row;
    filters.value = { companyId: props.company.companyId, pageNum: 1, pageSize: 10, templateId: row?.templateId };
  }
  function current() {
    return props.writable && !history.value && !!dialog.value?.valid();
  }
  function saved() {
    dialog.value = undefined;
    selected.value = undefined;
    refresh();
  }
</script>

<template>
  <a-drawer :open="true" :title="company.companyName + (history ? $ui(' · 模板历史') : $ui(' · JD 模板'))" width="min(950px, 100vw)"
    :mask-closable="false" @close="emit('close')">
    <div class="ats-list-toolbar">
      <a-button v-if="history" @click="inspect()">{{ $ui('返回模板列表') }}</a-button>
      <template v-else>
        <a-input-search :placeholder="$ui('按模板名称搜索')" style="width: 210px" :maxlength="100" allow-clear
          @search="(value: string) => filters = { ...filters, keyword: value.trim() || undefined, pageNum: 1 }" />
        <a-select :placeholder="$ui('全部部门')" style="width: 150px" allow-clear :options="departments"
          @change="(departmentId?: number) => filters = { ...filters, departmentId, pageNum: 1 }" />
        <a-select :placeholder="$ui('全部状态')" style="width: 130px" allow-clear
          :options="[{ label: $ui('启用'), value: 'ACTIVE' }, { label: $ui('停用'), value: 'DISABLED' }]"
          @change="(status?: JdTemplate['status']) => filters = { ...filters, status, pageNum: 1 }" />
        <a-button v-if="writable && ready" type="primary" @click="dialog = { valid: capture() }">{{ $ui('新建模板') }}</a-button>
      </template>
    </div>
    <a-button v-if="!ready && !loading" @click="refresh">{{ $ui('重新加载') }}</a-button>
    <a-table v-else :data-source="data?.list ?? []" :loading="loading" :row-key="history ? 'revisionNo' : 'templateId'"
      :pagination="false" :scroll="{ x: 710 }" size="small">
      <a-table-column :title="$ui('模板名称')" key="name" data-index="name" :ellipsis="true" />
      <a-table-column :title="$ui('范围')" key="scope" :width="125">
        <template #default="{ record }">{{ record.departmentId ? company.departmentNames?.[record.departmentId] || $ui('部门 ') + record.departmentId : $ui('全公司') }}</template>
      </a-table-column>
      <a-table-column :title="$ui('版本')" key="revisionNo" data-index="revisionNo" :width="65" />
      <a-table-column :title="$ui('状态')" key="status" :width="70">
        <template #default="{ record }">{{ record.status === 'ACTIVE' ? $ui('启用') : $ui('停用') }}</template>
      </a-table-column>
      <a-table-column :title="$ui('修订时间')" key="createdAt" :width="165">
        <template #default="{ record }">{{ uiDateTime(record.createdAt) }}</template>
      </a-table-column>
      <a-table-column :title="$ui('操作')" key="actions" :width="180">
        <template #default="{ record }">
          <a-button type="link" size="small" @click="selected = record">{{ history ? $ui('对比') : $ui('预览') }}</a-button>
          <a-button v-if="!history" type="link" size="small" @click="inspect(record)">{{ $ui('历史') }}</a-button>
          <template v-if="!history && writable && record.status === 'ACTIVE'">
            <a-button type="link" size="small" @click="dialog = { row: record, valid: capture() }">{{ $ui('修订') }}</a-button>
            <a-button type="link" danger size="small" @click="dialog = { row: record, disable: true, valid: capture() }">{{ $ui('停用') }}</a-button>
          </template>
        </template>
      </a-table-column>
    </a-table>
    <a-pagination :current="filters.pageNum" :total="data?.total" :page-size="10" hide-on-single-page :show-size-changer="false"
      @change="(pageNum: number) => filters = { ...filters, pageNum }" />
    <a-row v-if="selected" :gutter="18">
      <a-col :xs="24" :sm="history ? 12 : 24">
        <h3>{{ selected.name }} · v{{ selected.revisionNo }}</h3><JdContent :body="selected" />
      </a-col>
      <a-col v-if="history" :xs="24" :sm="12">
        <h3>{{ $ui('当前版本 · v') }}{{ history.revisionNo }}</h3><JdContent :body="history" />
      </a-col>
    </a-row>
    <JdDialog v-if="dialog && current()" :company="company" :target="{ row: dialog.row, disable: dialog.disable }"
      :current="current" @close="dialog = undefined" @denied="emit('denied')" @saved="saved" />
  </a-drawer>
</template>

<style scoped>
  h3, .ant-pagination { margin-top: 20px; overflow-wrap: anywhere; }
</style>
