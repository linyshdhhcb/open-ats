<!--
  * 职位
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <a-select
    v-model:value="selectValue"
    :style="`width: ${width}`"
    :placeholder="props.placeholder"
    :showSearch="true"
    :allowClear="true"
    :size="size"
    @change="onChange"
  >
    <a-select-option v-for="item in positionList" :key="item.positionId" :value="item.positionId">
      {{ item.positionName }}
    </a-select-option>
  </a-select>
</template>

<script setup lang="ts">
  import type { Position } from '/@/types/organization/position-types';
  import { onMounted, ref, watch } from 'vue';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import { positionApi } from '/@/api/organization/position-api';

  // =========== 属性定义 和 事件方法暴露 =============

  const props = defineProps({
    value: [Number, Array],
    placeholder: {
      type: String,
      default: '请选择',
    },
    width: {
      type: String,
      default: '100%',
    },
    size: {
      type: String,
      default: 'default',
    },
  });

  const emit = defineEmits(['update:value', 'change']);

  // =========== 查询数据 =============

  //员工列表数据
  const positionList = ref<Position[]>([]);
  async function query() {
    try {
      let resp = await positionApi.getList();
      positionList.value = resp.data;
    } catch (e) {
      errorReporter.captureError(e);
    }
  }
  onMounted(query);

  // =========== 选择 监听、事件 =============

  const selectValue = ref(props.value);
  watch(
    () => props.value,
    (newValue) => {
      selectValue.value = newValue;
    }
  );

  function onChange(value?: number) {
    emit('update:value', value);
    emit('change', value);
  }
</script>
