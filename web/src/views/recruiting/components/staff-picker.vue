<script setup lang="ts">
  import { computed, ref, watch } from 'vue';
  import type { GrantScope } from '/@/types/recruiting/assignment-types';
  import { assignmentApi } from '/@/api/recruiting/assignment-api';

  const props = defineProps<{ value?: string; members?: string[]; purpose: string; companyId?: number; departmentId?: number; exclude?: number }>();
  const emit = defineEmits<{ 'update:value': [value: string]; 'update:members': [ids: string[]]; scope: [grant: GrantScope | undefined] }>();
  const options = ref<{ value: string; label: string }[]>([]);
  const loading = ref(false);
  const failed = ref(false);
  const retry = ref(0);
  const query = computed(() => ({ purpose: props.purpose, companyId: props.companyId, departmentId: props.departmentId }));
  watch([query, retry], async ([params], _, cleanup) => {
    let active = true;
    cleanup(() => { active = false; });
    options.value = [];
    emit('scope', undefined);
    if (props.members) emit('update:members', []);
    else emit('update:value', '');
    failed.value = loading.value = false;
    if (!params.companyId || (!params.departmentId && !params.purpose.startsWith('R'))) return;
    loading.value = true;
    try {
      const { data } = await assignmentApi.choices(params);
      if (!active) return;
      options.value = data.people.filter(p => p.id !== props.exclude).map(p => ({
        value: String(p.id), label: p.name + ' · ' + p.department + ' · #' + p.id,
      }));
      emit('scope', { grantableActions: data.grantableActions, grantableFields: data.grantableFields });
    } catch {
      if (active) failed.value = true;
    } finally {
      if (active) loading.value = false;
    }
  }, { immediate: true });
</script>

<template>
  <a-select show-search allow-clear option-filter-prop="label" :placeholder="$ui('搜索姓名、部门或编号')"
    :mode="members ? 'multiple' : undefined" :value="members ?? (value || undefined)" :options="options" :loading="loading" :not-found-content="$ui('暂无符合条件的人员')"
    @change="(id: string | string[] | undefined) => Array.isArray(id) ? emit('update:members', id) : emit('update:value', id || '')" />
  <a-button v-if="failed" type="link" @click="retry++">{{ $ui('人员加载失败，重试') }}</a-button>
</template>
