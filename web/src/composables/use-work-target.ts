import { computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { workbenchApi } from '/@/api/workbench/workbench-api';
import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
import { positiveId } from '/@/utils/recruiting-id-utils';
import { workLocation } from '/@/utils/workspace-utils';

export async function lookupWork(lookup: { companyId: number; itemKey: string }) {
  const result = (await workbenchApi.queryPage({ ...lookup, scope: 'MINE', pageNum: 1, pageSize: 1 })).data;
  return result.list.find(item => item.companyId === lookup.companyId && item.itemKey === lookup.itemKey);
}

export function useWorkTarget(path: string) {
  const route = useRoute();
  const router = useRouter();
  const linked = computed(() => route.path === path && route.query.work !== undefined);
  const key = computed(() => {
    const { work, company } = route.query;
    const companyId = typeof company === 'string' && positiveId(company);
    if (!linked.value || !companyId || typeof work !== 'string' || !work) return null;
    return { companyId, itemKey: work };
  });
  const { data: focus, loading, refresh } = useAuthorizedQuery(() => key.value, async lookup => {
    const item = await lookupWork(lookup);
    return item && workLocation(item)?.path === path ? item : undefined;
  });
  function clear() {
    if (linked.value) router.replace({ path });
  }
  return { linked, focus, loading, refresh, clear };
}
