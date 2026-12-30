<script setup lang="ts">
  import { computed, onActivated, onDeactivated, shallowRef, watch } from 'vue';
  import { assignmentApi } from '/@/api/recruiting/assignment-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { useUserStore } from '/@/store/auth/user-store';
  import { offerAccess } from './offer-policy';
  import MyReviews from './components/my-reviews.vue';
  import OfferWorkspace from './components/offer-workspace.vue';
  import OfferDetail from './components/offer-detail.vue';
  import WorkTargetStatus from '/@/components/workspace/work-target-status.vue';
  import { useWorkTarget } from '/@/composables/use-work-target';

  const user = useUserStore();
  const { linked, focus, loading: locating, clear, refresh: locate } = useWorkTarget('/offer');
  const active = shallowRef(true);
  onActivated(() => { active.value = true; });
  onDeactivated(() => { active.value = false; });
  const review = computed(() => hasWebPermission('offer:review'));
  const read = computed(() => hasWebPermission('offer:query'));
  const create = computed(() => hasWebPermission('offer:create') &&
    hasWebPermission('opening:query') && hasWebPermission('application:board'));
  const detail = computed(() => hasWebPermission('offer:detail'));
  const companyId = shallowRef<number>();
  const { data, loading, ready, refresh } = useAuthorizedQuery(
    () => active.value && (read.value || create.value || review.value) ? user.employeeId : null,
    async () => (await assignmentApi.context()).data
  );
  const companies = computed(() => (data.value?.companies ?? []).map(company => ({
    value: company.companyId, label: company.companyName, access: offerAccess(company, user.employeeId),
  })).filter(item => (create.value && item.access.create) || (item.access.read && read.value) || (review.value && item.access.review)));
  const approvalTarget = computed(() => focus.value?.itemKey.startsWith('APPROVE-') && review.value);
  const selected = computed(() => linked.value
    ? companies.value.find(c => c.value === focus.value?.companyId)
    : companies.value.find(c => c.value === companyId.value) ?? companies.value[0]);
  watch(() => user.token, () => { companyId.value = undefined; }, { flush: 'sync' });
</script>

<template>
  <a-card v-if="active">
    <template v-if="linked">
      <WorkTargetStatus :loading="locating || loading" :available="!!focus?.offerId && !!selected && (approvalTarget || (read && detail))" @clear="clear" />
      <MyReviews v-if="approvalTarget && selected && focus" :key="focus.itemKey" :company="selected.value"
        :target="focus.itemKey" @close="clear" />
      <OfferDetail v-else-if="focus?.offerId && selected && read && detail" :key="focus.itemKey" :id="focus.offerId"
        :access="selected.access" @denied="locate" @close="clear" />
    </template>
    <template v-else>
    <header>
      <div>
        <h2>{{ $ui('录用单') }}</h2>
        <span>{{ $ui('草稿不占名额。发放后请通知候选人，可通过本人自助或线下答复。') }}</span>
      </div>
      <a-space wrap>
        <a-select v-if="selected" class="company" :aria-label="$ui('选择公司')" :options="companies" :value="selected.value"
          @change="(id: number) => companyId = id" />
        <a-button :loading="loading" @click="refresh"><template #icon><ReloadOutlined /></template>{{ $ui('刷新') }}</a-button>
      </a-space>
    </header>
    <a-result v-if="!read && !create && !review" status="403" :title="$ui('无权管理录用单')" />
    <a-spin v-else-if="loading" />
    <a-result v-else-if="!ready" status="warning" :title="$ui('录用分工加载失败')">
      <template #extra><a-button @click="refresh">{{ $ui('重新加载') }}</a-button></template>
    </a-result>
    <template v-else-if="selected">
    <MyReviews v-if="review && selected.access.review" :key="'review-' + selected.value" :company="selected.value" />
    <OfferWorkspace v-if="(read && selected.access.read) || (create && selected.access.create)" :key="selected.value" :company-id="selected.value" :access="selected.access"
      :read="read" :create="create && selected.access.create" :detail="detail" @denied="refresh" />
    </template>
    <a-empty v-else :description="$ui('暂无有效的录用分工')" />
    </template>
  </a-card>
</template>

<style scoped lang="less">
  header { display: flex; flex-wrap: wrap; gap: 12px; align-items: center; justify-content: space-between; margin-bottom: 20px; }
  h2 { margin: 0 0 4px; font-size: 20px; color: inherit; font-weight: 600; }
  header span { opacity: .7; }
  .company { width: 210px; }
</style>
