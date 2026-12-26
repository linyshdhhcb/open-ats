<!--
  * 枚举 下拉框
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
  *
-->
<template>
  <a-select
    v-model:value="selectValue"
    :style="`width: ${width}`"
    :placeholder="props.placeholder"
    :showSearch="true"
    :allowClear="true"
    :size="size"
    @change="handleChange"
    :disabled="disabled"
  >
    <a-select-option v-for="item in valueDescList" :key="item.value" :value="item.value" :disabled="disabledOption.includes(item.value)">
      {{ item.desc }}
    </a-select-option>
  </a-select>
</template>

<script setup lang="ts">
  import type { EnumPlugin } from '/@/types/enum';
  import { type PropType, ref, watch, computed, inject } from 'vue';

  type OptionValue = string | number;
  const props = defineProps({
    enumName: { type: String, required: true },
    value: [Number, String],
    width: {
      type: String,
      default: '100%',
    },
    placeholder: {
      type: String,
      default: '请选择',
    },
    size: {
      type: String,
      default: 'default',
    },
    // 禁用整个下拉选择框
    disabled: {
      type: Boolean,
      default: false,
    },
    // 需要禁用的选项枚举值
    disabledOption: {
      type: Array as PropType<OptionValue[]>,
      default: () => [],
    },
    // 需要隐藏的选项枚举值
    hiddenOption: {
      type: Array as PropType<OptionValue[]>,
      default: () => [],
    },
  });

  const enums = inject<EnumPlugin>('enumPlugin');
  const valueDescList = computed(() => enums?.getValueDescList(props.enumName).filter((item) => !props.hiddenOption.includes(item.value)) ?? []);

  const selectValue = ref(props.value);

  watch(
    () => props.value,
    (newValue) => {
      // 如果传入的值是被禁用或被隐藏的选项，则移除该选项
      selectValue.value = newValue == null || props.disabledOption.includes(newValue) || props.hiddenOption.includes(newValue) ? undefined : newValue;
    },
    { immediate: true }
  );

  const emit = defineEmits(['update:value', 'change']);

  function handleChange(value?: string | number) {
    emit('update:value', value);
    emit('change', value);
  }
</script>
