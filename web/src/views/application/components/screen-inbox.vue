<script setup lang="ts">
  import { ref, watch } from 'vue';
  import { message } from 'ant-design-vue';
  import { screenApi, type Work } from '/@/api/application/screen-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';

  const open = ref(false);
  const busy = ref(false);
  const selected = ref<Work>();
  const { data, loading, refresh } = useAuthorizedQuery(() => open.value ? true : null,
    async () => (await screenApi.mine()).data);
  watch(data, () => { selected.value = undefined; }, { flush: 'sync' });
  async function save(submit: boolean) {
    const item = selected.value;
    if (!item || busy.value) return;
    busy.value = true;
    try {
      await screenApi.rate(item, submit);
      message.success(submit ? '评分已提交' : '草稿已暂存');
      refresh();
    } finally {
      busy.value = false;
    }
  }
</script>
<template>
  <a-button @click="open = true">我的简历评估</a-button>
  <a-drawer v-model:open="open" title="我的简历评估" width="min(480px, 100vw)">
    <a-button :loading="loading" @click="refresh">刷新任务</a-button>
    <a-empty v-if="data && !data.length" description="暂无评估任务" />
    <p v-for="task in data" :key="task.taskId">
      <a-button :disabled="busy" @click="selected = { ...task }">
        任务 #{{ task.taskId }} · 第 {{ task.roundNo }} 轮 · {{ task.submitted ? '已提交' : '待评分' }}
      </a-button>
    </p>
    <section v-if="selected">
      <h3>任务 #{{ selected.taskId }} · 匿名材料</h3>
      <p>{{ selected.summary }}</p>
      <a-radio-group v-model:value="selected.score" :disabled="selected.submitted || busy" aria-label="岗位匹配度">
        <a-radio :value="undefined">未评</a-radio>
        <a-radio v-for="n in 5" :key="n" :value="n">{{ n }} 分</a-radio>
      </a-radio-group>
      <p>1 分为不匹配，5 分为高度匹配</p>
      <a-textarea v-model:value="selected.comment" :disabled="selected.submitted || busy" :rows="4" :maxlength="500" placeholder="填写与岗位要求相关的评语" />
      <p v-if="!selected.submitted">
        <a-space>
          <a-button :disabled="busy" @click="save(false)">暂存</a-button>
          <a-button type="primary" :loading="busy" :disabled="!selected.score || !selected.comment?.trim()" @click="save(true)">提交评分</a-button>
        </a-space>
      </p>
    </section>
  </a-drawer>
</template>
