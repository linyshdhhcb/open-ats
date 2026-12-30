<script setup lang="ts">
  import dayjs, { type Dayjs } from 'dayjs';
  import { theme } from 'ant-design-vue';
  import { computed, shallowRef, watch } from 'vue';
  import { useI18n } from 'vue-i18n';
  import type { WorkItem } from '/@/types/workspace/workspace-types';
  import { workAgenda, workDay } from '/@/utils/workspace-utils';

  const { token } = theme.useToken();
  const { locale } = useI18n();
  const props = defineProps<{ items: WorkItem[]; range?: [string, string] }>();
  const emit = defineEmits<{ filter: [range?: [string, string]] }>();
  const today = () => dayjs(workDay(new Date().toISOString()));
  const cursor = shallowRef(today());
  const days = computed(() => workAgenda(props.items));
  const month = computed(() => cursor.value.toDate().toLocaleDateString(locale.value.replace('_', '-'), {
    year: 'numeric', month: 'long',
  }));
  watch(() => props.range, range => {
    if (range?.length) cursor.value = dayjs(range[0]);
  }, { immediate: true });

  function pick(day: Dayjs) {
    const date = day.format('YYYY-MM-DD');
    cursor.value = day;
    emit('filter', [date, date]);
  }
</script>

<template>
  <a-card size="small">
    <header>
      <h3>{{ $ui('事项日历') }}</h3>
      <a-button size="small" @click="pick(today())">{{ $ui('今天') }}</a-button>
    </header>
    <a-calendar :value="cursor" :fullscreen="false" @select="pick">
      <template #headerRender>
        <nav>
          <a-button size="small" type="text" :aria-label="$ui('上个月')" @click="cursor = cursor.subtract(1, 'month')">
            <template #icon><LeftOutlined /></template>
          </a-button>
          <strong>{{ month }}</strong>
          <a-button size="small" type="text" :aria-label="$ui('下个月')" @click="cursor = cursor.add(1, 'month')">
            <template #icon><RightOutlined /></template>
          </a-button>
        </nav>
      </template>
      <template #dateFullCellRender="{ current }">
        <span class="ant-picker-cell-inner day">
          {{ current.date() }}
          <small v-if="days.has(current.format('YYYY-MM-DD'))">{{ days.get(current.format('YYYY-MM-DD'))?.length }}</small>
        </span>
      </template>
    </a-calendar>
    <footer>
      <span>{{ $ui('已排入日历') }} {{ items.length }} · {{ $ui('北京时间') }}</span>
      <a-button v-if="range?.length" size="small" type="link" @click="emit('filter')">{{ $ui('清除日期') }}</a-button>
    </footer>
  </a-card>
</template>

<style scoped lang="less">
  header, nav, footer { display: flex; align-items: center; justify-content: space-between; gap: 6px; }
  h3 { font-size: 16px; font-weight: 600; margin: 0; color: inherit; }
  nav { margin: 16px 0 8px; }
  footer { margin-top: 12px; flex-wrap: wrap; font-size: 12px; }
  footer span { opacity: .75; }
  :deep(.ant-picker-calendar-mini .ant-picker-cell .ant-picker-cell-inner.day) {
    display: inline-grid; align-content: center; height: 38px; width: 100%; max-width: 34px; line-height: 16px; border-radius: 6px;
  }
  .day small { display: block; font-size: 11px; line-height: 12px; font-weight: 600; color: v-bind('token.colorPrimary'); }
  :deep(.ant-picker-cell-selected) small { color: inherit; }
</style>
