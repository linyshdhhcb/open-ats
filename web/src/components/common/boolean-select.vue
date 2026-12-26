<!--
  *  布尔 树形选择组件
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
  *
-->
<template>
  <a-select
    v-model:value="selectValue"
    :style="`width: ${width}px`"
    :placeholder="placeholder"
    :showSearch="true"
    :allowClear="true"
    :size="size"
    :disabled="disabled"
    @change="handleChange"
  >
    <a-select-option v-for="item in $enumPlugin.getValueDescList('FLAG_NUMBER_ENUM')" :key="item.value" :value="item.value">
      {{ item.desc }}
    </a-select-option>
  </a-select>
</template>

<script setup lang="ts">
  import { ref, watch } from 'vue';

  const props = defineProps({
    value: { type: Boolean, default: undefined },
    width: {
      type: Number,
      default: 100,
    },
    placeholder: {
      type: String,
      default: '请选择',
    },
    size: {
      type: String,
      default: 'default',
    },
    disabled: {
      type: Boolean,
      default: false,
    },
  });

  const emit = defineEmits<{
    'update:value': [value?: boolean];
    change: [value?: boolean];
  }>();

  function convertBoolean2number(value?: boolean) {
    return value == null ? undefined : Number(value);
  }
  // 箭头value变化
  const selectValue = ref(convertBoolean2number(props.value));
  watch(
    () => props.value,
    (newValue) => {
      selectValue.value = convertBoolean2number(newValue);
    }
  );

  const handleChange = (value?: number) => {
    const booleanResult = value == null ? undefined : value === 1;
    emit('update:value', booleanResult);
    emit('change', booleanResult);
  };
</script>
