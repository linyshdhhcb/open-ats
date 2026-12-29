<!--
  * 操作记录 详情
  * 
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <a-modal :open="visible" :title="$ui('请求详情')" width="60%" :footer="null" @cancel="close">
    <div class="info-box">
      <a-row class="ats-margin-top10">
        <a-col :span="16">
          <a-row class="detail-info">
            <a-col :span="12"> {{ $ui('用户id：') }}{{ detail.operateUserId }}</a-col>
            <a-col :span="12"> {{ $ui('用户名称：') }} {{ detail.operateUserName }}</a-col>
          </a-row>
          <a-row class="detail-info">
            <a-col :span="12"> {{ $ui('请求url：') }} {{ detail.url }}</a-col>
            <a-col :span="12"> {{ $ui('请求日期：') }} {{ detail.createTime }}</a-col>
          </a-row>
          <a-row class="detail-info">
            <a-col :span="12"> {{ $ui('请求IP：') }} {{ detail.ip }}</a-col>
            <a-col :span="12"> {{ $ui('IP地区：') }} {{ detail.ipRegion }}</a-col>
          </a-row>
          <a-row class="detail-info">
            <a-col :span="12"> {{ $ui('客户端：') }} {{ detail.os }} / {{ detail.browser }}  {{ detail.device ? '/' + detail.device : detail.device }}</a-col>
          </a-row>
        </a-col>
        <a-col :span="8">
          <p class="detail-right-title">{{ $ui('请求状态') }}</p>
          <a-typography-text class="detail-right" :type="detail.successFlag ? 'success' : 'danger'">
            {{ detail.successFlag ? $ui('成功') : $ui('失败') }}
          </a-typography-text>
        </a-col>
      </a-row>
      <a-row class="detail-info">
        <a-col :span="24"> {{ $ui('方法：') }} {{ detail.method }}</a-col>
      </a-row>
      <a-row class="detail-info">
        <a-col :span="24"> {{ $ui('说明：') }} {{ detail.module }} - {{ detail.content }}</a-col>
      </a-row>
    </div>
    <div class="info-box" v-if="detail.response">
      <h4>{{ $ui('响应状态') }}</h4>
      <pre>{{ detail.response }}</pre>
    </div>
    <div class="info-box" v-if="detail.failReason">
      <h4>{{ $ui('请求失败原因：') }}</h4>
      <a-card>
        {{ detail.failReason }}
      </a-card>
    </div>
  </a-modal>
</template>

<script setup lang="ts">
  import type { ClientInfo } from '/@/types/api-types';
  import type { AuditLog } from '/@/types/audit/operation-types';
  import { ref } from 'vue';
  import { operationApi } from '/@/api/audit/operation-api';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import { useLoading } from '/@/composables/use-loading';
  import uaparser from 'ua-parser-js';

  const pageLoading = useLoading();

  defineExpose({
    show,
  });

  const visible = ref(false);

  function show(operateLogId: number) {
    visible.value = true;
    detail.value = {};
    getDetail(operateLogId);
  }

  function close() {
    visible.value = false;
  }

  const detail = ref<Partial<AuditLog> & ClientInfo>({});

  async function getDetail(operateLogId: number) {
    try {
      pageLoading.show();
      let res = await operationApi.getDetail(operateLogId);
      const ua = uaparser(res.data.userAgent);
      detail.value = {
        ...res.data,
        browser: ua.browser.name,
        os: ua.os.name,
        device: ua.device.vendor ? ua.device.vendor + (ua.device.model ?? '') : '',
      };
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      pageLoading.hide();
    }
  }
</script>

<style scoped lang="less">
  .detail-title {
    display: flex;
    align-items: center;
    font-size: 20px;
    font-weight: bold;
  }

  .info-box {
    padding: 10px 8px;
  }

  .detail-info {
    .ant-col {
      line-height: 1.46;
      margin-bottom: 12px;
      padding-right: 5px;
    }
  }

  .detail-right-title {
    text-align: right;
    color: grey;
  }

  :deep(.ant-modal-body) {
    padding: 10px !important;
  }

  .detail-right {
    padding-left: 5px;
    font-size: 20px;
    font-weight: bold;
    text-align: right;
    float: right;
  }
</style>
