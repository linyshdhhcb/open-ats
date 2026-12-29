<!--
  * 图标 选择
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <div>
    <a-popover v-model:open="visible" placement="bottomLeft" trigger="click">
      <template #title>
        <a-form-item>
          <a-radio-group v-model:value="iconStyle" style="margin: 8px">
            <a-radio-button value="outlined">{{ $ui('线框风格') }}</a-radio-button>
            <a-radio-button value="filled">{{ $ui('实底风格') }}</a-radio-button>
            <a-radio-button value="twoTone">{{ $ui('双色风格') }}</a-radio-button>
          </a-radio-group>
        </a-form-item>
        <a-form-item>
          <a-input-search v-model:value="searchValue" :placeholder="$ui('输入英文关键词进行搜索')" />
        </a-form-item>
      </template>

      <template #content>
        <div class="icon-box">
          <div v-for="item in iconLoopArray" :key="item" @click="handleClick(item)" class="icon-content">
            <component :is="$antIcons[item]" />
          </div>
          <div v-if="visibleCount < matchingIcons.length">
            <a-button type="link" @click="showMore">{{ $ui('显示更多图标') }}</a-button>
          </div>
        </div>
      </template>
      <slot name="iconSelect"></slot>
    </a-popover>
  </div>
</template>

<script setup lang="ts">
  import { iconNames } from '/@/plugins/ant-icons-plugin';
  import { computed, ref, watch } from 'vue';

  const visible = ref(false);
  const iconStyle = ref('outlined');
  const searchValue = ref('');
  const pageSize = 35;
  const visibleCount = ref(pageSize);
  const matchingIcons = computed(() => {
    const query = searchValue.value.trim().toLowerCase();
    const suffix = iconStyle.value.toLowerCase();
    return iconNames.filter((name) => {
      const lower = name.toLowerCase();
      return lower.endsWith(suffix) && lower.includes(query);
    });
  });
  const iconLoopArray = computed(() => matchingIcons.value.slice(0, visibleCount.value));

  watch([iconStyle, searchValue], () => {
    visibleCount.value = pageSize;
  });

  function showMore() {
    visibleCount.value += pageSize;
  }

  // ------------ 对外抛出选择图标事件 ------------
  const emit = defineEmits(['updateIcon']);
  function handleClick(icon: string) {
    visible.value = false;
    emit('updateIcon', icon);
  }
</script>

<style scoped lang="less">
  .icon-box {
    overflow: auto;
    font-size: 20px;
    width: 410px;
    height: 300px;
    display: flex;
    flex-wrap: wrap;
    flex-direction: row;
    align-content: flex-start;
  }

  .icon-content {
    width: 45px;
    height: 40px;
    margin: 5px;
    cursor: pointer;
    text-align: center;
    border-radius: 6px;
    border: 1px solid #ccc;
    .more-icon {
      font-size: 14px;
      margin: 5px;
    }
  }
  .icon-content:hover {
    background: #1890ff;
  }
</style>
