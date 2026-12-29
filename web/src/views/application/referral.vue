<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import { computed, onActivated, onDeactivated, ref, shallowRef, watch } from 'vue';
  import { message } from 'ant-design-vue';
  import { referralApi as api, type Work } from '/@/api/application/referral-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { requestId } from '/@/utils/recruiting-id-utils';
  import ReferralWork from './components/referral-work.vue';

  const active = ref(true);
  const busy = ref(false);
  const name = ref('');
  const email = ref('');
  const publication = ref<number>();
  const selected = shallowRef<Work>();
  const manage = computed(() => ['verify','decide','finance'].some(key => hasWebPermission('referral:' + key)));
  const labels: Record<string,string> = { PENDING:'待核实', CONFIRMED:'已受理', DECLINED:'未同意', EXISTING:'已关联', FINISHED:'已结束', EXPIRED:'暂停受理' };
  const { data, loading, refresh } = useAuthorizedQuery(() => active.value && hasWebPermission('referral:submit') ? true : null,
    async () => ({ ...(await api.home()).data, queue: manage.value ? (await api.queue()).data : [] }));
  const jobs = computed(() => data.value?.jobs.map(j => ({ value:j.publication, label:j.title + ' · ' + j.companyName + ' #' + j.publication })));
  const link = computed(() => location.origin + '/careers.html?id=' + publication.value);
  let request = '';
  watch([name,email,publication], () => { request = ''; });
  watch(data, () => { selected.value = undefined; });
  onDeactivated(() => { active.value = false; name.value = email.value = ''; publication.value = undefined; });
  onActivated(() => { active.value = true; });
  async function submit() {
    if (!publication.value || busy.value) return;
    busy.value = true;
    try {
      request ||= requestId().replace(/^(.{8})(.{4})(.{4})(.{4})(.{12})$/, '$1-$2-$3-$4-$5');
      await api.submit(publication.value, request, name.value.trim(), email.value.trim());
      name.value = email.value = '';
      message.success(ui('已登记推荐，等待核实本人意向'));
      await refresh();
    } finally { busy.value = false; }
  }
</script>

<template>
  <a-card :title="$ui('员工内推')">
    <template #extra><a-button :loading="loading" @click="refresh">{{ $ui('刷新') }}</a-button></template>
    <a-result v-if="!hasWebPermission('referral:submit')" status="403" :title="$ui('缺少内推入口权限')" />
    <a-spin v-else-if="loading" />
    <a-empty v-else-if="!data" :description="$ui('加载失败，请刷新')" />
    <a-tabs v-else>
      <a-tab-pane key="mine" :tab="$ui('我的推荐')">
        <a-space direction="vertical" style="width:100%">
          <a-select v-model:value="publication" :options="jobs" :placeholder="$ui('选择可推荐的公开职位')" show-search option-filter-prop="label" style="width:min(100%,440px)" />
          <a-typography-paragraph v-if="publication" :copyable="{ text: link }">
            {{ $ui('分享职位') }} <a :href="link" target="_blank" rel="noopener">{{ link }}</a> {{ $ui('· 分享后请单独登记推荐') }}
          </a-typography-paragraph>
          <a-space wrap>
            <a-input v-model:value="name" :placeholder="$ui('候选人姓名')" :maxlength="80" />
            <a-input v-model:value="email" :placeholder="$ui('候选人邮箱')" :maxlength="120" type="email" />
            <a-button type="primary" :loading="busy" :disabled="!publication || !name.trim() || !email.trim()" @click="submit">{{ $ui('提交推荐') }}</a-button>
          </a-space>
          <p>{{ $ui('请先取得本人同意。推荐线索经招聘人员核实后才会转为正式应聘。') }}</p>
          <a-list :data-source="data.mine" :pagination="{ pageSize: 10 }">
            <template #renderItem="{ item }">
              <a-list-item>#{{ item.id }} · {{ item.name }} · {{ item.title }} · {{ new Date(item.createdAt).toLocaleString() }} <a-tag>{{ $ui(labels[item.status]) }}</a-tag></a-list-item>
            </template>
          </a-list>
        </a-space>
      </a-tab-pane>
      <a-tab-pane v-if="manage" key="work" :tab="$ui('内推办理')">
        <a-list :data-source="data.queue" :pagination="{ pageSize: 10 }">
          <template #renderItem="{ item }">
            <a-list-item>
              <a-button type="link" @click="selected = item">#{{ item.row.id }} {{ item.row.name }}</a-button>
              {{ item.row.title }} {{ $ui('· 推荐人') }} {{ item.row.employeeName }}
              <a-tag>{{ item.row.disputed ? $ui('归属争议') : $ui(labels[item.row.status]) }}</a-tag>
            </a-list-item>
          </template>
        </a-list>
      </a-tab-pane>
    </a-tabs>
    <ReferralWork v-if="selected" :work="selected" @close="selected = undefined" @refresh="refresh" />
  </a-card>
</template>
