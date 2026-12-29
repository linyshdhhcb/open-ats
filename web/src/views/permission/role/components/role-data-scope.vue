<!--
  * 角色 数据范围
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
  *
-->
<template>
  <div>
    <div class="btn-group">
      <a-button class="button-style" type="primary" v-if="canWrite" :disabled="!ready" :loading="saving" @click="updateDataScope"> {{ $ui('保存') }} </a-button>
      <a-button class="button-style" :loading="loading" :disabled="saving" @click="refresh"> {{ $ui('刷新') }} </a-button>
    </div>
    <a-row class="header">
      <a-col class="tab-margin" :span="4">{{ $ui('业务单据') }}</a-col>
      <a-col class="tab-data" :span="8">{{ $ui('查看数据范围') }}</a-col>
      <a-col class="tab-margin" :span="12" />
    </a-row>
    <div class="data-container">
      <a-row class="data" align="middle" justify="center" v-for="(item, index) in dataScopeList" :key="item.dataScopeType">
        <a-col class="tab-margin" :span="4">
          {{ item.dataScopeTypeName }}
        </a-col>
        <a-col class="tab-data" :span="8">
          <a-radio-group v-model:value="selectedDataScopeList[index].viewType" :disabled="!canWrite || saving">
            <a-radio
              v-for="scope in item.viewTypeList"
              :key="`${item.dataScopeType}-${scope.viewType}`"
              class="radio-style"
              :value="scope.viewType"
              >{{ scope.viewTypeName }}</a-radio
            >
          </a-radio-group>
        </a-col>
        <a-col class="tab-margin tab-desc" :span="12">
          <p>{{ item.dataScopeTypeDesc }}</p>
        </a-col>
      </a-row>
    </div>
  </div>
</template>
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import type { DataScope, ScopeChoice } from '/@/types/permission/role-types';
  import { useSelectedRoleId } from '../composables/use-selected-role-id';
  import { message } from 'ant-design-vue';
  import { computed, ref, shallowRef, watch } from 'vue';
  import { roleApi } from '/@/api/permission/role-api';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { hasWebPermission } from '/@/directives/permission-directive';

  const selectRoleId = useSelectedRoleId();
  const canWrite = computed(() => hasWebPermission('system:role:dataScope:update'));
  const saving = shallowRef(false);
  const { data, ready, refresh, capture, loading } = useAuthorizedQuery(
    () => hasWebPermission('system:role:dataScope:query') ? selectRoleId.value : null,
    async (roleId) => {
      const [options, choices] = await Promise.all([roleApi.getDataScopeList(), roleApi.getDataScopeByRoleId(roleId)]);
      return { options: options.data, choices: choices.data };
    }
  );
  const dataScopeList = computed<DataScope[]>(() => data.value?.options ?? []);
  const selectedDataScopeList = ref<{ dataScopeType: number; viewType?: number }[]>([]);
  watch(data, (value) => {
    selectedDataScopeList.value = value?.options.map(({ dataScopeType }) => ({
      dataScopeType,
      viewType: value.choices.find((choice) => choice.dataScopeType === dataScopeType)?.viewType,
    })) ?? [];
  }, { flush: 'sync' });

  async function updateDataScope() {
    const roleId = selectRoleId.value;
    if (!roleId || !ready.value || !canWrite.value || saving.value) return;
    const current = capture();
    saving.value = true;
    try {
      await roleApi.updateDataScope({
        roleId,
        dataScopeItemList: selectedDataScopeList.value.filter((e): e is ScopeChoice => e.viewType !== undefined),
      });
      if (current()) {
        message.success(ui('保存成功'));
        await refresh();
      }
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      saving.value = false;
    }
  }
</script>
<style scoped lang="less">
  .btn-group {
    text-align: right;
  }

  .button-style {
    margin: 0 10px;
  }
  .header {
    border-bottom: 1px solid #f2f2f2;
    font-weight: 600;
    margin: 10px 0px;
  }
  .tab-data {
    margin: 10px 0px;
  }

  .data-container {
    height: 680px;
    overflow-y: scroll;
  }
  .data {
    border-bottom: 1px solid #f2f2f2;
    margin: 10px 0px;
  }
  .radio-style {
    display: block;
    height: 30px;
    line-height: 30px;
  }
  .tab-margin {
    text-align: center;
    margin: 10px 0px;
  }
  .tab-desc {
    line-height: 30px;
    font-size: 16px;
    text-align: left;
  }
</style>
