<!--
  *  表格列设置
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
  *
-->

<template>
  <span>
    <a-tooltip :title="$ui('全屏')" v-if="!fullScreenFlag">
      <a-button type="text" @click="onFullScreen" size="small">
        <template #icon><fullscreen-outlined /></template>
      </a-button>
    </a-tooltip>
    <a-tooltip :title="$ui('取消全屏')" v-if="fullScreenFlag">
      <a-button type="text" @click="onFullScreen" size="small">
        <template #icon><fullscreen-exit-outlined /></template>
      </a-button>
    </a-tooltip>
    <a-tooltip :title="$ui('刷新')">
      <a-button type="text" @click="props.refresh" size="small">
        <template #icon><redo-outlined /></template>
      </a-button>
    </a-tooltip>
    <a-tooltip v-if="props.tableId != null" :title="$ui('列设置')">
      <a-button type="text" @click="showModal" size="small">
        <template #icon><setting-outlined /></template>
      </a-button>
    </a-tooltip>
    <TableColumnModal ref="tableColumnModal" @change="updateColumn" />
  </span>
</template>

<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import type { TableColumn, SavedColumn } from '/@/types/system/table-column-types';
  import cloneDeep from 'lodash/cloneDeep.js';
  import isEmpty from 'lodash/isEmpty.js';
  import { tableColumnApi } from '/@/api/system/table-column-api';
  import { onMounted, onBeforeUnmount, ref, watch, reactive } from 'vue';
  import TableColumnModal from './table-column-modal.vue';
  import { message } from 'ant-design-vue';
  import { mergeColumn, parseSavedColumns } from './table-column-merge';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import { useAppConfigStore } from '/@/store/system/app-config-store';

  const props = defineProps<{
    modelValue: TableColumn[];
    refresh: () => void;
    tableId?: number;
  }>();

  const emit = defineEmits<{ 'update:modelValue': [columns: TableColumn[]] }>();

  // 原始表格列数据（复制一份最原始的columns集合，以供后续各个地方使用）
  let originalColumn = reactive(cloneDeep(props.modelValue));
  // 存储最新的列数据
  let newColumn = reactive(cloneDeep(props.modelValue));

  // 用于监听表格拖拽后新的列数据
  watch(
    () => props.modelValue,
    (value) => {
      newColumn.forEach((item) => {
        value.forEach((itemNewColumns) => {
          if (item.dataIndex === itemNewColumns.dataIndex) {
            Object.assign(item, itemNewColumns);
          }
        });
      });
    },
    {
      deep: true,
    }
  );
  onMounted(buildUserTableColumns);

  //构建用户的数据列
  async function buildUserTableColumns() {
    if (!props.tableId) {
      return;
    }

    let userTableColumnArray: SavedColumn[] = [];
    try {
      const res = await tableColumnApi.getList(props.tableId);
      userTableColumnArray = parseSavedColumns(res.data);
    } catch (e) {
      errorReporter.captureError(e);
    }
    updateColumn(userTableColumnArray);
  }

  // ----------------- 全屏 -------------------
  const fullScreenFlag = ref(false);

  function setFullscreen(active: boolean) {
    const header = document.getElementById('openAtsHeader');
    if (header) header.style.display = active ? 'none' : 'block';
    fullScreenFlag.value = active;
    const config = useAppConfigStore();
    if (active) config.startFullScreen();
    else config.exitFullScreen();
  }

  // 保留旧浏览器的前缀实现，扩展仅在当前组件内生效。
  type FullscreenAction = () => void | Promise<void>;
  const body: HTMLElement & {
    webkitRequestFullScreen?: FullscreenAction;
    mozRequestFullScreen?: FullscreenAction;
    msRequestFullscreen?: FullscreenAction;
  } = document.body;
  const doc: Document & {
    webkitFullscreenElement?: Element;
    mozFullScreenElement?: Element;
    msFullscreenElement?: Element;
    webkitExitFullscreen?: FullscreenAction;
    mozCancelFullScreen?: FullscreenAction;
    msExitFullscreen?: FullscreenAction;
  } = document;
  const events = ['fullscreenchange', 'webkitfullscreenchange', 'mozfullscreenchange', 'MSFullscreenChange'];

  function fullscreenElement() {
    return doc.fullscreenElement ?? doc.webkitFullscreenElement ?? doc.mozFullScreenElement ?? doc.msFullscreenElement;
  }

  function resetFullscreen() {
    events.forEach((event) => doc.removeEventListener(event, handleFullscreenChange));
    if (fullScreenFlag.value) setFullscreen(false);
  }

  function handleFullscreenChange() {
    if (!fullscreenElement()) resetFullscreen();
  }

  async function onFullScreen() {
    try {
      if (fullscreenElement()) {
        const exit = doc.exitFullscreen ?? doc.webkitExitFullscreen ?? doc.mozCancelFullScreen ?? doc.msExitFullscreen;
        await exit.call(doc);
        resetFullscreen();
        return;
      }
      const enter = body.requestFullscreen ?? body.webkitRequestFullScreen ?? body.mozRequestFullScreen ?? body.msRequestFullscreen;
      if (!enter) {
        message.error(ui('当前浏览器不支持全屏'));
        return;
      }
      await enter.call(body);
      setFullscreen(true);
      events.forEach((event) => doc.addEventListener(event, handleFullscreenChange));
    } catch (error) {
      errorReporter.captureError(error);
      message.error(ui('无法切换全屏显示'));
    }
  }

  onBeforeUnmount(resetFullscreen);

  const tableColumnModal = ref<InstanceType<typeof TableColumnModal>>();

  function showModal() {
    if (props.tableId != null) tableColumnModal.value?.show(newColumn, props.tableId);
  }

  // 将弹窗修改的列数据，赋值给原表格 列数组
  function updateColumn(changeColumnArray: SavedColumn[]) {
    const source = isEmpty(changeColumnArray) ? originalColumn : newColumn;
    const obj = mergeColumn(cloneDeep(source), changeColumnArray);
    const newColumns = obj.newColumns;
    newColumn.forEach((item) => {
      obj.newColumns.forEach((itemNewColumns) => {
        if (item.dataIndex === itemNewColumns.dataIndex) {
          Object.assign(item, itemNewColumns);
        }
      });
    });
    emit(
      'update:modelValue',
      newColumns.filter((e) => e.showFlag)
    );
  }

  // ========= 定义 watch 监听 ===============
  watch(
    () => props.tableId,
    (e) => {
      if (e) {
        originalColumn = cloneDeep(props.modelValue);
        newColumn = cloneDeep(props.modelValue);
        buildUserTableColumns();
      }
    },
    { immediate: false }
  );
</script>
