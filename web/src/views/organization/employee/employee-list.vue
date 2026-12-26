<!--
  * 组织架构
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <div class="height100">
    <a-row :gutter="16" class="height100">
      <a-col :span="6">
        <DepartmentTree ref="departmentTree" />
      </a-col>

      <a-col :span="18" class="height100">
        <div class="employee-box height100">
          <EmployeeTable style="flex-grow: 2.5" class="employee" :departmentId="selectedDepartmentId" />
        </div>
      </a-col>
    </a-row>
  </div>
</template>
<script setup lang="ts">
  import { computed, ref } from 'vue';
  import DepartmentTree from './components/department-tree.vue';
  import EmployeeTable from './components/employee-table.vue';

  const departmentTree = ref<InstanceType<typeof DepartmentTree>>();
  const selectedDepartmentId = computed(() => departmentTree.value?.selectedKeys[0]);
</script>
<style scoped lang="less">
  .height100 {
    height: 100%;
  }
  .employee-box {
    display: flex;
    flex-direction: column;

    .employee {
      flex-grow: 2;
    }
  }
</style>
