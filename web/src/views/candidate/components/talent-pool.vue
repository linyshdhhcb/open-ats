<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import { computed, ref, watch } from 'vue';
  import { message, Popconfirm } from 'ant-design-vue';
  import type { Dayjs } from 'dayjs';
  import { talentApi as api } from '/@/api/application/talent-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import StaffPicker from '/@/views/recruiting/components/staff-picker.vue';
  import { hasWebPermission } from '/@/directives/permission-directive';

  const props = defineProps<{ company: number; target?: { title: string; openingId: number } }>();
  const open = ref(false);
  const id = ref<number>();
  const keyword = ref('');
  const filter = ref<string>();
  const selected = ref<string[]>([]);
  const starred = ref(false);
  const category = ref('');
  const tags = ref<string[]>([]);
  const person = ref('');
  const download = ref(false);
  const deadline = ref<Dayjs>();
  const expiry = ref<Dayjs>();
  const accepted = ref<boolean>();
  const evidence = ref('');
  const busy = ref(false);
  const states: Record<string,string> = { PENDING:'待联系', ACCEPTED:'已同意', DECLINED:'已拒绝', EXPIRED:'已过期', CANCELLED:'已取消', CONVERTED:'已转应聘' };
  const { data: cards, refresh, loading } = useAuthorizedQuery(() => open.value ? props.company : null, async c => (await api.list(c)).data);
  const { data: detail, refresh: reload, capture } = useAuthorizedQuery(() => id.value ?? null, async k => (await api.detail(k)).data,
    () => { id.value = undefined; refresh(); });
  const latest = computed(() => detail.value?.history[0]);
  const options = computed(() => Array.from(new Set(cards.value?.flatMap(c => c.tags))).map(value => ({value})));
  const categories = computed(() => Array.from(new Set(cards.value?.map(c => c.category).filter(Boolean))).map(value => ({value,title:value})));
  const rows = computed(() => cards.value?.filter(c => c.name.includes(keyword.value.trim()) && (!filter.value || c.category === filter.value)
    && selected.value.every(tag => c.tags.includes(tag)) && (!starred.value || c.favorite)) ?? []);
  watch(open, () => { id.value = filter.value = undefined; selected.value = []; keyword.value = ''; starred.value = false; });
  watch(detail, d => {
    category.value = d?.card.category ?? '';
    tags.value = [...(d?.card.tags ?? [])];
    person.value = evidence.value = '';
    download.value = false;
    accepted.value = deadline.value = expiry.value = undefined;
  });
  async function run(action: () => Promise<unknown>) {
    if (busy.value) return;
    busy.value = true;
    try { await action(); message.success(ui('已更新')); }
    finally { busy.value = false; await Promise.all([refresh(), reload()]); }
  }
  async function file() {
    const valid = capture();
    const result = await api.download(id.value!);
    if (!valid()) return;
    const link = document.createElement('a');
    link.href = URL.createObjectURL(new Blob([Uint8Array.from(atob(result.data), x => x.charCodeAt(0))], { type:'application/pdf' }));
    link.download = 'resume.pdf';
    link.click();
    setTimeout(() => URL.revokeObjectURL(link.href), 30000);
  }
</script>
<template>
  <a-button style="margin-bottom:16px" @click="open = true">{{ $ui('人才库') }}</a-button>
  <a-drawer v-model:open="open" :title="$ui('人才库')" width="min(760px,100vw)">
    <a-space wrap>
      <a-input v-model:value="keyword" :placeholder="$ui('搜索姓名')" allow-clear />
      <a-tree-select v-model:value="filter" :tree-data="categories" :placeholder="$ui('分类')" allow-clear style="width:140px" />
      <a-select v-model:value="selected" mode="multiple" :options="options" :placeholder="$ui('同时包含标签')" style="min-width:160px" />
      <a-checkbox v-model:checked="starred">{{ $ui('只看收藏') }}</a-checkbox>
      <a-button @click="refresh">{{ $ui('刷新') }}</a-button>
    </a-space>
    <a-list :data-source="rows" :loading="loading" :pagination="{ pageSize: 10 }">
      <template #renderItem="{ item }">
        <a-list-item>
          <a-button type="link" @click="id = item.id">{{ item.name }}</a-button>
          {{ item.mine ? item.category : $ui('共享至 ') + new Date(item.untilAt).toLocaleString() }}
          <a-tag v-for="tag in item.tags" :key="tag">{{ tag }}</a-tag>
          <a-button :disabled="busy" @click="run(() => api.favorite(item.id,!item.favorite))">{{ item.favorite ? $ui('取消收藏') : $ui('收藏') }}</a-button>
        </a-list-item>
      </template>
    </a-list>
    <a-drawer :open="!!id" :title="detail?.card.name || $ui('储备详情')" width="min(580px,100vw)" @close="id = undefined">
      <a-space v-if="detail" direction="vertical" style="width:100%" :size="14">
        <a-button @click="reload">{{ $ui('刷新资料') }}</a-button>
        <p style="white-space:pre-wrap;overflow-wrap:anywhere">{{ detail.text || $ui('暂无简历正文') }}</p>
        <a-button v-if="detail.download" @click="file">{{ $ui('下载原件') }}</a-button>
        <template v-if="detail.card.mine && hasWebPermission('application:register')">
          <div>{{ detail.source }} · {{ detail.appliedDate }} · {{ detail.email }}</div>
          <a-input v-model:value="category" :placeholder="$ui('分类')" :maxlength="64" />
          <a-select v-model:value="tags" mode="tags" :options="options" :placeholder="$ui('输入标签后回车')" style="width:100%" />
          <a-button :disabled="!category.trim()" @click="run(() => api.labels('classify',id!,category,tags))">{{ $ui('保存分类和标签') }}</a-button>
          <a-divider>{{ $ui('限期只读共享') }}</a-divider>
          <StaffPicker v-model:value="person" purpose="talent" :company-id="company" :department-id="detail.department" />
          <a-date-picker v-model:value="expiry" show-time :placeholder="$ui('共享截止时间')" />
          <a-checkbox v-if="detail.download" v-model:checked="download">{{ $ui('允许下载原件') }}</a-checkbox>
          <a-button :disabled="!person || !expiry" @click="run(() => api.share(id!,Number(person),expiry!.toISOString(),download))">{{ $ui('保存共享') }}</a-button>
          <div v-for="s in detail.shares" :key="s.employee">
            {{ s.name }} · {{ new Date(s.untilAt).toLocaleString() }} · {{ s.downloadable ? $ui('可下载') : $ui('只读') }}
            <Popconfirm :title="$ui('撤销后该 1 人将失去共享权限')" @confirm="run(() => api.unshare(id!,s.employee))"><a-button type="link">{{ $ui('撤销共享') }}</a-button></Popconfirm>
          </div>
          <a-divider>{{ $ui('岗位邀约') }}</a-divider>
          <template v-if="latest?.status === 'PENDING'">
            <a-radio-group v-model:value="accepted"><a-radio :value="true">{{ $ui('本人同意投递') }}</a-radio><a-radio :value="false">{{ $ui('本人拒绝') }}</a-radio></a-radio-group>
            <a-input v-model:value="evidence" :placeholder="$ui('线下核实依据')" :maxlength="120" />
            <a-button :disabled="accepted == null || !evidence.trim()" @click="run(() => api.verify(id!,latest!.id,accepted!,evidence))">{{ $ui('记录核实结果') }}</a-button>
          </template>
          <a-button v-else-if="latest?.status === 'ACCEPTED'" type="primary" @click="run(() => api.convert(id!,latest!.id))">{{ $ui('转为正式应聘') }}</a-button>
          <template v-else>
            <p>{{ $ui('请在简历页先选定目标职位。当前为') }} {{ target?.title || $ui('未选择可办理的职位') }}</p>
            <a-date-picker v-model:value="deadline" show-time :placeholder="$ui('邀约截止时间')" />
            <a-button :disabled="!target || !deadline" @click="run(() => api.invite(id!,target!.openingId,deadline!.toISOString()))">{{ $ui('建立线下联系计划') }}</a-button>
          </template>
          <div v-for="i in detail.history" :key="i.id">
            {{ i.title }} · {{ states[i.status] }} {{ $ui('· 截至') }} {{ new Date(i.untilAt).toLocaleString() }}
            <p v-if="i.verifiedAt">{{ new Date(i.verifiedAt).toLocaleString() }} {{ $ui('核实 ·') }} {{ i.evidence }} {{ i.result ? $ui('应聘 #') + i.result : '' }}</p>
          </div>
        </template>
      </a-space>
    </a-drawer>
  </a-drawer>
</template>
