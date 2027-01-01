<script setup lang="ts">
  import { ref, watch } from 'vue';
  import { ui } from '/@/i18n/ui';
  import { message } from 'ant-design-vue';
  import { screenApi, type Work } from '/@/api/application/screen-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';

  const props = defineProps<{ initialTaskId?: number }>();
  const emit = defineEmits<{ finish: [] }>();
  const open = ref(!!props.initialTaskId);
  watch(open, visible => { if (!visible && props.initialTaskId) emit('finish'); });
  const busy = ref(false);
  const selected = ref<Work>();
  const { data, loading, refresh } = useAuthorizedQuery(() => open.value ? true : null,
    async () => (await screenApi.mine()).data);
  watch(data, tasks => {
    const ownTask = tasks?.find(task => task.taskId === props.initialTaskId);
    selected.value = ownTask && { ...ownTask };
  }, { flush: 'sync' });
  async function save(submit: boolean) {
    const item = selected.value;
    if (!item || busy.value) return;
    busy.value = true;
    try {
      await screenApi.rate(item, submit);
      message.success(ui(submit ? '评分已提交' : '草稿已暂存'));
      refresh();
    } catch {
      selected.value = undefined;
      refresh();
    } finally {
      busy.value = false;
    }
  }
</script>
<template>
  <a-button v-if="!initialTaskId" @click="open = true">{{ $ui('我的简历评估') }}</a-button>
  <a-drawer v-model:open="open" :title="$ui('我的简历评估')" width="min(480px, 100vw)">
    <a-button :loading="loading" @click="refresh">{{ $ui('刷新任务') }}</a-button>
    <a-empty v-if="data && !data.length" :description="$ui('暂无评估任务')" />
    <a-alert v-if="initialTaskId && !loading && !selected" type="warning" :message="$ui('事项已更新或已无权查看')" />
    <p style="margin-top: 14px" v-for="task in initialTaskId ? [] : data" :key="task.taskId">
      <a-button :disabled="busy" @click="selected = { ...task }">
        {{ $ui('任务 #') }}{{ task.taskId }} {{ $ui('· 第') }} {{ task.roundNo }} {{ $ui('轮 ·') }} {{ task.submitted ? $ui('已提交') : task.version > 1 ? $ui('草稿未交') : $ui('未起草') }}
      </a-button>
    </p>
    <section v-if="selected">
      <h3>{{ $ui('任务 #') }}{{ selected.taskId }} {{ $ui('· 匿名材料') }}</h3>
      <p>{{ selected.summary }}</p>
      <a-radio-group v-model:value="selected.score" :disabled="selected.submitted || busy" :aria-label="$ui('岗位匹配度')">
        <a-radio :value="undefined">{{ $ui('未评') }}</a-radio>
        <a-radio v-for="n in 5" :key="n" :value="n">{{ n }} {{ $ui('分') }}</a-radio>
      </a-radio-group>
      <p>{{ $ui('1 分为不匹配，5 分为高度匹配') }}</p>
      <a-textarea :aria-label="$ui('填写与岗位要求相关的评语')" v-model:value="selected.comment" :disabled="selected.submitted || busy" :rows="4" :maxlength="500" :placeholder="$ui('填写与岗位要求相关的评语')" />
      <p v-if="!selected.submitted">
        <a-space>
          <a-button :disabled="busy" @click="save(false)">{{ $ui('暂存') }}</a-button>
          <a-button type="primary" :loading="busy" :disabled="!selected.score || !selected.comment?.trim()" @click="save(true)">{{ $ui('提交评分') }}</a-button>
        </a-space>
      </p>
    </section>
  </a-drawer>
</template>
