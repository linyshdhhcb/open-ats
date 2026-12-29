<!--
  * 菜单列表
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <a-result v-if="!canRead" status="403" :title="$ui('无权查看菜单配置')" />
  <div v-else-if="active">
    <a-form class="ats-query-form">
      <a-row class="ats-query-form-row">
        <a-form-item :label="$ui('关键字')" class="ats-query-form-item">
          <a-input style="width: 300px" v-model:value="queryForm.keywords" :placeholder="$ui('菜单名称/路由地址/组件路径/权限字符串')" />
        </a-form-item>

        <a-form-item :label="$ui('类型')" class="ats-query-form-item">
          <EnumSelect width="120px" v-model:value="queryForm.menuType" :placeholder="$ui('请选择类型')" enum-name="MENU_TYPE_ENUM" />
        </a-form-item>

        <a-form-item :label="$ui('禁用')" class="ats-query-form-item">
          <EnumSelect width="120px" enum-name="FLAG_NUMBER_ENUM" v-model:value="queryForm.disabledFlag" />
        </a-form-item>

        <a-form-item class="ats-query-form-item ats-margin-left10">
          <a-button-group>
            <a-button type="primary" @click="query">
              <template #icon>
                <SearchOutlined />
              </template>
              {{ $ui('查询') }}
            </a-button>

            <a-button @click="resetQuery">
              <template #icon>
                <ReloadOutlined />
              </template>
              {{ $ui('重置') }}
            </a-button>
          </a-button-group>
          <a-button class="ats-margin-left20" @click="moreQueryConditionFlag = !moreQueryConditionFlag">
            <template #icon>
              <MoreOutlined />
            </template>
            {{ moreQueryConditionFlag ? $ui('收起') : $ui('展开') }}
          </a-button>
        </a-form-item>
      </a-row>

      <a-row class="ats-query-form-row" v-show="moreQueryConditionFlag">
        <a-form-item :label="$ui('外链')" class="ats-query-form-item">
          <EnumSelect width="120px" enum-name="FLAG_NUMBER_ENUM" v-model:value="queryForm.frameFlag" />
        </a-form-item>

        <a-form-item :label="$ui('缓存')" class="ats-query-form-item">
          <EnumSelect width="120px" enum-name="FLAG_NUMBER_ENUM" v-model:value="queryForm.cacheFlag" />
        </a-form-item>

        <a-form-item :label="$ui('显示')" class="ats-query-form-item">
          <EnumSelect width="120px" enum-name="FLAG_NUMBER_ENUM" v-model:value="queryForm.visibleFlag" />
        </a-form-item>
      </a-row>
    </a-form>

    <a-card size="small" :bordered="false" :hoverable="true">
      <a-row class="ats-table-btn-block">
        <div class="ats-table-operate-block">
          <a-button v-if="canAdd" :disabled="!ready" type="primary" @click="showDrawer()">
            <template #icon>
              <PlusOutlined />
            </template>
            {{ $ui('添加菜单') }}
          </a-button>

          <a-button v-if="canDelete" type="primary" danger @click="batchDelete" :disabled="!hasSelected">
            <template #icon>
              <DeleteOutlined />
            </template>
            {{ $ui('批量删除') }}
          </a-button>
        </div>
        <div class="ats-table-setting-block">
          <TableOperator v-model="columns" :tableId="TABLE_ID_CONST.SYSTEM.MENU" :refresh="query" />
        </div>
      </a-row>

      <a-table
        :row-selection="canDelete ? { selectedRowKeys, onChange: onSelectChange } : undefined"
        size="small"
        :scroll="{ y: 800 }"
        :defaultExpandAllRows="true"
        :dataSource="tableData ?? []"
        bordered
        :columns="columns"
        :loading="tableLoading"
        rowKey="menuId"
        :pagination="false"
      >
        <template #bodyCell="{ text, record, column }">
          <template v-if="column.dataIndex === 'menuType'">
            <a-tag :color="menuTypeColorArray[text]">{{ $enumPlugin.getDescByValue('MENU_TYPE_ENUM', text) }}</a-tag>
          </template>

          <template v-if="column.dataIndex === 'component'">
            <span>{{ record.frameFlag ? record.frameUrl : record.component }}</span>
          </template>

          <template v-if="column.dataIndex === 'frameFlag'">
            <span>{{ $enumPlugin.getDescByValue('FLAG_NUMBER_ENUM', text) }}</span>
          </template>

          <template v-if="column.dataIndex === 'permsType'">
            <span>{{ $enumPlugin.getDescByValue('MENU_PERMS_TYPE_ENUM', text) }}</span>
          </template>

          <template v-if="column.dataIndex === 'cacheFlag'">
            <span>{{ $enumPlugin.getDescByValue('FLAG_NUMBER_ENUM', text) }}</span>
          </template>

          <template v-if="column.dataIndex === 'visibleFlag'">
            <span>{{ $enumPlugin.getDescByValue('FLAG_NUMBER_ENUM', text) }}</span>
          </template>

          <template v-if="column.dataIndex === 'disabledFlag'">
            <span>{{ $enumPlugin.getDescByValue('FLAG_NUMBER_ENUM', text) }}</span>
          </template>

          <template v-if="column.dataIndex === 'icon'">
            <component :is="$antIcons[text]" />
          </template>

          <template v-if="column.dataIndex === 'operate'">
            <div class="ats-table-operate">
              <a-button
                v-if="canAdd && record.menuType !== MENU_TYPE_ENUM.POINTS.value"
                type="link"
                size="small"
                @click="showAddSub(record)"
              >
                {{ $ui('添加下级') }}
              </a-button>
              <a-button v-if="canUpdate" type="link" size="small" @click="showDrawer(record)">{{ $ui('编辑') }}</a-button>
              <a-button v-if="canDelete" danger type="link" @click="singleDelete(record)">{{ $ui('删除') }}</a-button>
            </div>
          </template>
        </template>
      </a-table>
    </a-card>

    <MenuOperateModal ref="menuOperateModal" @reloadList="query" />
  </div>
</template>
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import type { MenuEntry } from '/@/types/permission/menu-types';
  import { ExclamationCircleOutlined } from '@ant-design/icons-vue';
  import { message, Modal } from 'ant-design-vue';
  import join from 'lodash/join.js';
  import { computed, createVNode, onActivated, onDeactivated, reactive, ref, shallowRef, watch } from 'vue';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import MenuOperateModal from './components/menu-operate-modal.vue';
  import { buildMenuTableTree, filterMenuByQueryForm, type MenuFilter } from './menu-utils';
  import { columns } from './menu-columns';
  import { menuApi } from '/@/api/permission/menu-api';
  import EnumSelect from '/@/components/common/enum-select.vue';
  import { useLoading } from '/@/composables/use-loading';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import TableOperator from '/@/components/system/table-operator/table-operator.vue';
  import { TABLE_ID_CONST } from '/@/constants/system/table-id-constants';
  import { MENU_TYPE_ENUM } from '/@/constants/permission/menu-constants';

  const pageLoading = useLoading();

  // ------------------------ 表格渲染 ------------------------
  const menuTypeColorArray = ['red', 'blue', 'orange', 'green'];

  // ------------------------ 查询表单 ------------------------
  const queryFormState: MenuFilter = {
    keywords: '',
    menuType: undefined,
    frameFlag: undefined,
    cacheFlag: undefined,
    visibleFlag: undefined,
    disabledFlag: undefined,
  };
  const queryForm = reactive({ ...queryFormState });
  //展开更多查询参数
  const moreQueryConditionFlag = ref(true);

  // ------------------------ table表格数据和查询方法 ------------------------

  const active = shallowRef(true);
  onActivated(() => { active.value = true; });
  onDeactivated(() => { active.value = false; });
  const canRead = computed(() => hasWebPermission('system:menu:query'));
  const canAdd = computed(() => hasWebPermission('system:menu:add'));
  const canUpdate = computed(() => hasWebPermission('system:menu:update'));
  const canDelete = computed(() => hasWebPermission('system:menu:batchDelete'));
  const { data: tableData, loading: tableLoading, ready, refresh: query, capture } = useAuthorizedQuery(
    () => active.value && canRead.value ? true : null,
    async () => {
      const { data } = await menuApi.getList();
      return buildMenuTableTree(filterMenuByQueryForm(data, queryForm));
    }
  );

  function resetQuery() {
    Object.assign(queryForm, queryFormState);
    query();
  }

  // -------------- 多选操作 --------------
  const selectedRowKeys = ref<number[]>([]);
  let selectedRows: MenuEntry[] = [];
  const hasSelected = computed(() => ready.value && selectedRowKeys.value.length > 0);
  watch([tableData, canDelete], () => {
    selectedRowKeys.value = [];
    selectedRows = [];
  }, { flush: 'sync' });

  function onSelectChange(keyArray: number[], selectRows: MenuEntry[]) {
    selectedRowKeys.value = keyArray;
    selectedRows = selectRows;
  }

  function singleDelete(record: MenuEntry) {
    confirmBatchDelete([record]);
  }

  function batchDelete() {
    confirmBatchDelete(selectedRows);
  }

  function confirmBatchDelete(menuArray: MenuEntry[]) {
    if (!canDelete.value || !ready.value || !menuArray.length) return;
    const current = capture();
    const menuNameArray = menuArray.map((e) => e.menuName);
    Modal.confirm({
      get title() { return ui('确定要删除如下菜单吗?'); },
      icon: createVNode(ExclamationCircleOutlined),
      content: join(menuNameArray, '、'),
      okText: '删除',
      okType: 'danger',
      onOk() {
        if (!current() || !canDelete.value) return;
        const menuIdList = menuArray.map((e) => e.menuId);
        requestBatchDelete(menuIdList);
        selectedRows = [];
      },
      cancelText: '取消',
      onCancel() {},
    });

    async function requestBatchDelete(menuIdList: number[]) {
      pageLoading.show();
      try {
        await menuApi.batchRemove(menuIdList);
        if (!current()) return;
        message.success(ui('删除成功!'));
        query();
      } catch (e) {
        errorReporter.captureError(e);
      } finally {
        pageLoading.hide();
      }
    }
  }

  // -------------- 添加、修改 右侧抽屉 --------------
  const menuOperateModal = ref<InstanceType<typeof MenuOperateModal>>();
  function showDrawer(rowData?: MenuEntry) {
    if (ready.value && (rowData ? canUpdate.value : canAdd.value)) menuOperateModal.value?.showDrawer(rowData);
  }

  function showAddSub(rowData: MenuEntry) {
    if (!ready.value || !canAdd.value) return;
    const subData = {
      parentId: rowData.menuId,
      menuType: rowData.menuType === MENU_TYPE_ENUM.CATALOG.value ? MENU_TYPE_ENUM.MENU.value : MENU_TYPE_ENUM.POINTS.value,
      contextMenuId: rowData.menuType === MENU_TYPE_ENUM.MENU.value ? rowData.menuId : undefined,
    };
    menuOperateModal.value?.showDrawer(subData);
  }
</script>
