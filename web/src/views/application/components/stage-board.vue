<script setup lang="ts">
  import { shallowRef, watch } from 'vue';
  import { message } from 'ant-design-vue';
  import type { ApplicationStage, BoardCard } from '/@/types/application/application-types';
  import ResumeDetail from '../../candidate/components/resume-detail.vue';
  import { canAdvance, type BoardAccess } from '../board-policy';
  import StageColumn from './stage-column.vue';
  import AdvanceDialog from './advance-dialog.vue';

  const props = defineProps<{ access: BoardAccess }>();
  const emit = defineEmits<{ denied: [] }>();
  const stages: ApplicationStage[] = ['SCREENING', 'INTERVIEW', 'WAIT_RESPONSE', 'PENDING_ARRIVAL'];
  const generation = shallowRef(0);
  const detail = shallowRef<number>();
  const target = shallowRef<BoardCard>();
  const conflict = shallowRef(false);
  watch(() => props.access, () => {
    detail.value = undefined;
    target.value = undefined;
  }, { flush: 'sync' });

  function reload(stale: boolean) {
    target.value = undefined;
    conflict.value = stale;
    generation.value++;
    if (!stale) message.success('已推进到面试');
  }
</script>

<template>
  <a-alert v-if="conflict" type="warning" show-icon closable class="conflict" @close="conflict = false"
    message="推进未完成，已重新加载看板。请核对最新阶段和填写内容。" />
  <div :key="generation" class="columns">
    <StageColumn v-for="stage in stages" :key="stage" :stage="stage" :access="access"
      @detail="id => detail = id" @advance="row => target = row" />
  </div>
  <ResumeDetail v-if="detail && access.detail" :application-id="detail" :opening-id="access.openingId"
    :contact="access.contact" @close="detail = undefined" @denied="emit('denied')" />
  <AdvanceDialog v-if="target && canAdvance(access, target)" :row="target" :access="access"
    @close="target = undefined" @denied="emit('denied')" @saved="reload(false)" @conflict="reload(true)" />
</template>

<style scoped lang="less">
  .conflict { margin-bottom: 16px; }
  .columns { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 20px; }
  @media (max-width: 1480px) { .columns { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
  @media (max-width: 920px) { .columns { grid-template-columns: minmax(0, 1fr); } }
</style>
