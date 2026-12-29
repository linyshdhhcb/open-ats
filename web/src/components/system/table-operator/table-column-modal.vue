<!--
  *  表格列设置
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
  *
-->
<template>
  <a-modal :width="800" :open="visible" :title="$ui('设置列')" :destroyOnClose="true" :closable="false">
    <div v-if="!tableId">
      <a-alert type="error" show-icon class="ats-margin-bottom10">
        <template #message> {{ $ui('您尚未设置 TableOperator 组件的 tableId') }}</template>
      </a-alert>
      <a-alert type="error" class="ats-margin-bottom10">
        <template #message>
          {{ $ui('1. 请在 src/constants/system/table-id-constants.ts 中配置 tableId 常量') }}
          <br />
          <br />
          {{ $ui('2. 在自己的业务表格页面组件中使用如下：') }}
          <br />
          {{ $ui('导入: import { TABLE_ID_CONST } from \'/@/constants/system/table-id-constants\';') }}
          <br />
          {{ $ui('使用:') }} {{ '<TableOperator v-model="columns" :tableId="TABLE_ID_CONST.BUSINESS.XXX" :refresh="queryData" />' }}
          <br />
          <br />
          {{ $ui('3. 具体用法可参考员工管理') }}
        </template>
      </a-alert>
    </div>
    <div v-else>
      <a-alert type="info" show-icon class="ats-margin-bottom10">
        <template #icon><smile-outlined /></template>
        <template #message> {{ $ui('可以通过拖拽行直接修改顺序哦；（') }} <pushpin-outlined />{{ $ui('为固定列，不可拖拽 ）') }}</template>
      </a-alert>
      <a-table
        id="tableColumnModalTable"
        rowKey="columnKey"
        row-class-name="column-row"
        :columns="tableColumns"
        :dataSource="tableData"
        :rowSelection="{ checkStrictly: false, selectedRowKeys: selectedRowKeyList, onChange: onSelectChange }"
        :pagination="false"
        size="small"
        bordered
      >
        <template #bodyCell="{ text, record, index, column }">
          <template v-if="column.dataIndex === 'title'">
            <a-button type="text" :class="record.fixed ? '' : 'handle'" size="small" style="width: 100%; text-align: left">
              <template #icon>
                <drag-outlined v-if="!record.fixed" />
                <pushpin-outlined v-else />
              </template>
              {{ text }}
            </a-button>
          </template>
          <template v-if="column.dataIndex === 'width'">
            <a-input-number v-model:value="record.width" style="width: 90px; margin-left: 10px; margin-right: 3px" size="small" />px
          </template>
          <template v-if="column.dataIndex === 'operate'">
            <div class="ats-table-operate" v-if="!record.fixed">
              <a-button @click="up(index)" v-show="index > 0" type="link" class="handle" size="small" style="margin-right: 12px"> {{ $ui('上移') }} </a-button>
              <a-button @click="down(index)" type="link" class="handle" size="small" v-show="index !== tableData.length - 1"> {{ $ui('下移') }}</a-button>
            </div>
          </template>
        </template>
      </a-table>
    </div>

    <template #footer>
      <a-button key="back" @click="hide">{{ $ui('取消') }}</a-button>
      <a-button v-if="tableId" key="submit" type="primary" :loading="submitLoading" @click="save">{{ $ui('保存') }}</a-button>
      <a-button v-if="tableId" key="back" :loading="submitLoading" @click="reset" danger style="margin-left: 20px">{{ $ui('恢复默认') }}</a-button>
    </template>
  </a-modal>
</template>
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import type { TableColumn, SavedColumn } from '/@/types/system/table-column-types';
  import { useLoading } from '/@/composables/use-loading';
  import { tableColumnApi } from '/@/api/system/table-column-api';
  import { nextTick, ref } from 'vue';
  import cloneDeep from 'lodash/cloneDeep.js';
  import sortBy from 'lodash/sortBy.js';
  import Sortable from 'sortablejs';
  import { message, Modal } from 'ant-design-vue';
  import { mergeColumn, parseSavedColumns } from './table-column-merge';
  import { errorReporter } from '/@/utils/error-reporting-utils';

  const pageLoading = useLoading();

  const emit = defineEmits<{ change: [columns: SavedColumn[]] }>();

  defineExpose({ show });

  // ---------------- 显示 / 隐藏 --------------------
  let tableId: number;
  const visible = ref(false);
  //显示
  function show(columns: TableColumn[], showTableId: number) {
    tableId = showTableId;
    visible.value = true;
    getUserTableColumns(tableId, cloneDeep(columns));
  }

  //隐藏
  function hide() {
    visible.value = false;
  }
  const saveFlag = ref(false);
  //获取用户的列数据
  async function getUserTableColumns(tableId: number, columns: TableColumn[]) {
    if (!tableId) {
      return;
    }
    pageLoading.show();
    let userTableColumnArray: SavedColumn[] = [];
    try {
      const res = await tableColumnApi.getList(tableId);
      userTableColumnArray = parseSavedColumns(res.data);
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      pageLoading.hide();
    }

    //根据前端列和后端列构建新的列数据
    let obj = mergeColumn(columns, userTableColumnArray);
    tableData.value = obj.newColumns;
    saveFlag.value = obj.saveFlag;
    //将已经显示的展示出来
    selectedRowKeyList.value = [];
    for (const item of tableData.value) {
      if (item.showFlag) {
        selectedRowKeyList.value.push(item.columnKey ?? item.dataIndex);
      }
    }
    if (saveFlag.value) {
      save(false);
    }

    nextTick(() => {
      initDrag();
    });
  }

  // --------------------- 表格渲染 --------------------------------
  const tableData = ref<TableColumn[]>([]);

  const tableColumns = [
    {
      get title() { return ui('列'); },
      dataIndex: 'title',
    },
    {
      get title() { return ui('宽度(像素)'); },
      dataIndex: 'width',
      width: 150,
    },
    {
      get title() { return ui('操作'); },
      dataIndex: 'operate',
      width: 150,
      rowDrag: true,
    },
  ];

  // --------------------- 表格移动【拖拽移动、上移、下移】 --------------------------------
  //初始化拖拽
  function initDrag() {
    let tbody = document.querySelector('#tableColumnModalTable tbody');
    if (!(tbody instanceof HTMLElement)) return;
    Sortable.create(tbody, {
      animation: 300,
      dragClass: 'ats-ghost-class', //设置拖拽样式类名
      ghostClass: 'ats-ghost-class', //设置拖拽停靠样式类名
      chosenClass: 'ats-ghost-class', //设置选中样式类名
      handle: '.handle',
      onEnd({ newIndex, oldIndex }) {
        if (newIndex == null || oldIndex == null || newIndex === oldIndex) {
          return;
        }
        moveTableData(oldIndex, newIndex);
      },
    });
  }
  //上移
  function up(oldIndex: number) {
    let newIndex = oldIndex - 1;
    if (newIndex < 0) {
      return;
    }
    //如果下一个是固定列，则也不可移动
    if (tableData.value[newIndex].fixed) {
      return;
    }
    moveTableData(oldIndex, newIndex);
  }

  //下移
  function down(oldIndex: number) {
    let newIndex = oldIndex + 1;
    if (newIndex >= tableData.value.length) {
      return;
    }

    //如果下一个是固定列，则也不可移动
    if (tableData.value[newIndex].fixed) {
      return;
    }

    moveTableData(oldIndex, newIndex);
  }

  //移动表格数据
  function moveTableData(oldIndex: number, newIndex: number) {
    const currRow = tableData.value.splice(oldIndex, 1)[0];
    tableData.value.splice(newIndex, 0, currRow);
  }

  // ----------- table 批量操作 start -----------
  const selectedRowKeyList = ref<string[]>([]);

  function onSelectChange(keyArray: string[]) {
    selectedRowKeyList.value = keyArray;
  }

  // -------------------------提交表单【恢复默认、保存、取消】 ------------------------
  const submitLoading = ref(false);

  //重置
  function reset() {
    Modal.confirm({
      get title() { return ui('确定要恢复默认吗？'); },
      content: '确定恢复默认后，该信息将不可恢复',
      okText: '确定恢复',
      okType: 'danger',
      onOk() {
        (async () => {
          submitLoading.value = true;
          try {
            await tableColumnApi.remove(tableId);
            message.success(ui('恢复默认成功'));
            emit('change', []);
            hide();
          } catch (e) {
            errorReporter.captureError(e);
          } finally {
            submitLoading.value = false;
          }
        })();
      },
      cancelText: '取消',
      onCancel() {},
    });
  }

  //保存
  async function save(closeFlag = true) {
    submitLoading.value = true;
    try {
      let columnList: SavedColumn[] = [];
      for (let index = 0; index < tableData.value.length; index++) {
        let item = tableData.value[index];
        const columnKey = item.columnKey ?? item.dataIndex;
        const column: SavedColumn = {
          columnKey,
          showFlag: selectedRowKeyList.value.includes(columnKey),
          sort: index + 1,
        };
        if (item.width) {
          column.width = item.width;
        }
        columnList.push(column);
      }

      columnList = sortBy(columnList, (e) => e.sort);

      await tableColumnApi.update({
        tableId,
        columnList,
      });

      emit('change', columnList);
      if (closeFlag) {
        message.success(ui('保存成功'));
        hide();
      }
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      submitLoading.value = false;
    }
  }
</script>
<style scoped lang="less">
  .column-row:hover {
    background-color: red !important;
  }
  .column-row {
    cursor: pointer;
  }
  :deep(.ant-table-tbody) {
    .ant-table-row-selected > td {
      background-color: #ffffff;
    }
  }
</style>
