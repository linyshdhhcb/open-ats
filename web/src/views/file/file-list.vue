<!--
  * 文件
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <!---------- 查询表单form begin ----------->
  <a-form class="ats-query-form" v-privilege="'support:file:query'">
    <a-row class="ats-query-form-row">
      <a-form-item :label="$ui('文件夹类型')" class="ats-query-form-item">
        <EnumSelect width="150px" v-model:value="queryForm.folderType" enumName="FILE_FOLDER_TYPE_ENUM" :placeholder="$ui('文件夹类型')" />
      </a-form-item>
      <a-form-item :label="$ui('文件名')" class="ats-query-form-item">
        <a-input style="width: 150px" v-model:value="queryForm.fileName" :placeholder="$ui('文件名')" />
      </a-form-item>
      <a-form-item :label="$ui('文件Key')" class="ats-query-form-item">
        <a-input style="width: 150px" v-model:value="queryForm.fileKey" :placeholder="$ui('文件Key')" />
      </a-form-item>
      <a-form-item :label="$ui('文件类型')" class="ats-query-form-item">
        <a-input style="width: 150px" v-model:value="queryForm.fileType" :placeholder="$ui('文件类型')" />
      </a-form-item>
      <a-form-item :label="$ui('创建人')" class="ats-query-form-item">
        <a-input style="width: 150px" v-model:value="queryForm.creatorName" :placeholder="$ui('创建人')" />
      </a-form-item>
      <a-form-item :label="$ui('创建时间')" class="ats-query-form-item">
        <a-range-picker v-model:value="dateRange" :presets="defaultTimeRanges" style="width: 220px" @change="onChangeCreateTime" />
      </a-form-item>
      <a-form-item class="ats-query-form-item">
        <a-button-group>
          <a-button type="primary" @click="queryData">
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
      </a-form-item>
    </a-row>
  </a-form>
  <!---------- 查询表单form end ----------->

  <a-card size="small" :bordered="false" :hoverable="true">
    <!---------- 表格操作行 begin ----------->
    <a-row class="ats-table-btn-block">
      <div class="ats-table-operate-block">
        <a-button type="primary" @click="showUploadModal">
          <template #icon>
            <cloud-upload-outlined />
          </template>
          {{ $ui('上传文件') }}
        </a-button>
      </div>
      <div class="ats-table-setting-block">
        <TableOperator v-model="columns"  :refresh="queryData" />
      </div>
    </a-row>
    <!---------- 表格操作行 end ----------->

    <!---------- 表格 begin ----------->
    <a-table
      size="small"
      :scroll="{ x: 1300 }"
      :dataSource="tableData"
      :columns="columns"
      rowKey="fileId"
      bordered
      :loading="tableLoading"
      :pagination="false"
    >
      <template #bodyCell="{ text, record, column }">
        <template v-if="column.dataIndex === 'folderType'">
          <span>{{ $enumPlugin.getDescByValue('FILE_FOLDER_TYPE_ENUM', text) }}</span>
        </template>
        <template v-if="column.dataIndex === 'creatorUserType'">
          <span>{{ $enumPlugin.getDescByValue('USER_TYPE_ENUM', text) }}</span>
        </template>
        <template v-if="column.dataIndex === 'action'">
          <div class="ats-table-operate">
            <a-button @click="view(record)" type="link">{{ $ui('查看') }}</a-button>
            <a-button @click="download(record)" type="link">{{ $ui('下载') }}</a-button>
          </div>
        </template>
      </template>
    </a-table>
    <!---------- 表格 end ----------->

    <div class="ats-query-table-page">
      <a-pagination
        showSizeChanger
        showQuickJumper
        show-less-items
        :pageSizeOptions="PAGE_SIZE_OPTIONS"
        :defaultPageSize="queryForm.pageSize"
        v-model:current="queryForm.pageNum"
        v-model:pageSize="queryForm.pageSize"
        :total="total"
        @change="queryData"
        :show-total="(total: number) => $t('list.total', { count: total })"
      />
    </div>

    <FilePreviewModal ref="filePreviewModalRef" />

    <a-modal v-model:open="uploadModalFlag" :title="$ui('上传文件')" @onCancel="hideUploadModal" @ok="hideUploadModal">
      <FileUpload
        list-type="text"
        :maxUploadSize="5"
        :buttonText="$ui('点击上传文件')"
        :defaultFileList="[]"
        :multiple="true"
        :folder="FILE_FOLDER_TYPE_ENUM.COMMON.value"
      />
    </a-modal>
  </a-card>
</template>
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import type { Dayjs } from 'dayjs';
  import type { StoredFile } from '/@/types/file/file-types';
  import { onMounted, reactive, ref } from 'vue';
  import { fileApi } from '/@/api/file/file-api';
  import EnumSelect from '/@/components/common/enum-select.vue';
  import TableOperator from '/@/components/system/table-operator/table-operator.vue';
  import { PAGE_SIZE_OPTIONS } from '/@/constants/common-constants';
  import { useTimeRanges } from '/@/composables/use-time-ranges';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import FilePreviewModal from '/@/components/file/file-preview-modal.vue';
  import FileUpload from '/@/components/file/file-upload.vue';
  import { FILE_FOLDER_TYPE_ENUM } from '/@/constants/file/file-enums';

  const defaultTimeRanges = useTimeRanges();
  // ---------------------------- 表格列 ----------------------------

  const columns = ref([
    {
      get title() { return ui('主键ID'); },
      dataIndex: 'fileId',
      ellipsis: true,
      width: 70,
    },
    {
      get title() { return ui('文件夹'); },
      dataIndex: 'folderType',
      ellipsis: true,
      width: 70,
    },
    {
      get title() { return ui('文件名称'); },
      dataIndex: 'fileName',
      ellipsis: true,
      width: 200,
    },
    {
      get title() { return ui('文件大小'); },
      dataIndex: 'fileSize',
      customRender: ({ text }: { text: number }) => getFileSize(text),
      ellipsis: true,
      width: 100,
    },
    {
      get title() { return ui('文件类型'); },
      dataIndex: 'fileType',
      ellipsis: true,
      width: 80,
    },
    {
      get title() { return ui('上传时间'); },
      dataIndex: 'createTime',
      ellipsis: true,
      width: 150,
    },
    {
      get title() { return ui('文件Key'); },
      dataIndex: 'fileKey',
      ellipsis: true,
      width: 100,
    },
    {
      get title() { return ui('操作'); },
      dataIndex: 'action',
      width: 120,
      fixed: 'right',
    },
  ]);

  // ---------------------------- 查询数据表单和方法 ----------------------------

  const queryFormState = {
    folderType: undefined, //文件夹类型
    fileName: undefined, //文件名词
    fileKey: undefined, //文件Key
    fileType: undefined, //文件类型
    creatorName: undefined, //创建人
    createTimeBegin: undefined, //创建时间 开始
    createTimeEnd: undefined, //创建时间 结束
    pageNum: 1,
    pageSize: 10,
  };
  // 查询表单form
  const dateRange = ref<[Dayjs, Dayjs] | null>(null);
  const queryForm = reactive<Parameters<typeof fileApi.getPage>[0]>({ ...queryFormState });
  // 表格加载loading
  const tableLoading = ref(false);
  // 表格数据
  const tableData = ref<StoredFile[]>([]);
  // 总数
  const total = ref(0);

  // 重置查询条件
  function resetQuery() {
    let pageSize = queryForm.pageSize;
    dateRange.value = null;
    Object.assign(queryForm, queryFormState);
    queryForm.pageSize = pageSize;
    queryData();
  }

  // 查询数据

  async function queryData() {
    tableLoading.value = true;
    try {
      let queryResult = await fileApi.getPage(queryForm);
      tableData.value = queryResult.data.list;
      total.value = queryResult.data.total;
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      tableLoading.value = false;
    }
  }

  function onChangeCreateTime(_dates: unknown, dateStrings: [string, string]) {
    queryForm.createTimeBegin = dateStrings[0];
    queryForm.createTimeEnd = dateStrings[1];
  }

  function getFileSize(size: number) {
    //把字节转换成正常文件大小
    if (!size) return '';
    var num = 1024.0; //byte
    if (size < num) return size + 'B';
    if (size < Math.pow(num, 2)) return (size / num).toFixed(2) + 'KB'; //kb
    if (size < Math.pow(num, 3)) return (size / Math.pow(num, 2)).toFixed(2) + 'MB'; //M
    if (size < Math.pow(num, 4)) return (size / Math.pow(num, 3)).toFixed(2) + 'G'; //G
    return (size / Math.pow(num, 4)).toFixed(2) + 'T'; //T
  }

  // 查看文件
  const filePreviewModalRef = ref<InstanceType<typeof FilePreviewModal>>();
  function view(file: StoredFile) {
    filePreviewModalRef.value?.showPreview(file);
  }

  // 下载文件
  async function download(file: StoredFile) {
    try {
      await fileApi.download(file.fileKey);
    } catch (e) {
      errorReporter.captureError(e);
    }
  }

  onMounted(queryData);

  // ------------- 上传文件 --------------------
  const uploadModalFlag = ref(false);

  function showUploadModal() {
    uploadModalFlag.value = true;
  }

  function hideUploadModal() {
    uploadModalFlag.value = false;
    queryData();
  }
</script>
