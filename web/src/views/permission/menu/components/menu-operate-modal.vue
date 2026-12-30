<!--
  * 菜单 表单弹窗
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->
<template>
  <a-drawer
    :body-style="{ paddingBottom: '80px' }"
    :maskClosable="true"
    :title="form.menuId ? $ui('编辑') : $ui('添加')"
    :open="visible"
    :width="600"
    @close="onClose"
    destroyOnClose
  >
    <a-form ref="formRef" :labelCol="{ span: 5 }" :labelWrap="true" :model="form" :rules="rules">
      <a-form-item :label="$ui('菜单类型')" name="menuType">
        <a-radio-group v-model:value="form.menuType" button-style="solid">
          <a-radio-button v-for="item in MENU_TYPE_ENUM" :key="item.value" :value="item.value">
            {{ item.desc }}
          </a-radio-button>
        </a-radio-group>
      </a-form-item>
      <a-form-item :label="form.menuType === MENU_TYPE_ENUM.CATALOG.value ? $ui('上级目录') : $ui('上级菜单')">
        <MenuTreeSelect :treeData="options ?? []" v-model:value="form.parentId" />
      </a-form-item>
      <!--      目录 菜单 start   -->
      <template v-if="form.menuType === MENU_TYPE_ENUM.CATALOG.value || form.menuType === MENU_TYPE_ENUM.MENU.value">
        <a-form-item :label="$ui('菜单名称')" name="menuName">
          <a-input v-model:value="form.menuName" :placeholder="$ui('请输入菜单名称')" />
        </a-form-item>
        <a-form-item :label="$ui('菜单图标')" name="icon">
          <IconSelect @updateIcon="selectIcon">
            <template #iconSelect>
              <a-input v-model:value="form.icon" :placeholder="$ui('请输入菜单图标')" style="width: 200px" />
              <component :is="$antIcons[form.icon ?? '']" class="ats-margin-left15" style="font-size: 20px" />
            </template>
          </IconSelect>
        </a-form-item>
        <a-form-item v-if="form.menuType === MENU_TYPE_ENUM.MENU.value" :label="$ui('路由地址')" name="path">
          <a-input v-model:value="form.path" :placeholder="$ui('请输入路由地址')" />
        </a-form-item>
        <template v-if="form.menuType === MENU_TYPE_ENUM.MENU.value">
          <a-form-item :label="$ui('组件地址')" name="component" required :extra="$ui('比如 部门管理：/organization/department/department-list.vue')">
            <a-input v-model:value="form.component" :placeholder="$ui('请输入以 / 开头的完整组件路径')" />
          </a-form-item>
        </template>
        <a-form-item v-if="form.menuType === MENU_TYPE_ENUM.MENU.value" :label="$ui('是否缓存')" name="cacheFlag">
          <a-switch v-model:checked="form.cacheFlag" :checked-children="$ui('开启缓存')" :un-checked-children="$ui('不缓存')" />
        </a-form-item>
        <a-form-item :label="$ui('显示状态')" name="visibleFlag">
          <a-switch v-model:checked="form.visibleFlag" :checked-children="$ui('显示')" :un-checked-children="$ui('不显示')" />
        </a-form-item>
        <a-form-item :label="$ui('禁用状态')" name="disabledFlag">
          <a-switch
            v-model:checked="form.disabledFlag"
            :checkedValue="false"
            :unCheckedValue="true"
            :checked-children="$ui('启用')"
            :un-checked-children="$ui('禁用')"
          />
        </a-form-item>
      </template>
      <!--      目录 菜单 end   -->
      <!--      功能点 start   -->
      <template v-if="form.menuType === MENU_TYPE_ENUM.POINTS.value">
        <a-form-item :label="$ui('功能点名称')" name="menuName">
          <a-input v-model:value="form.menuName" :placeholder="$ui('请输入功能点名称')" />
        </a-form-item>
        <a-form-item :label="$ui('功能点关联菜单')">
          <MenuTreeSelect :treeData="options ?? []" v-model:value="form.contextMenuId" />
        </a-form-item>
        <a-form-item :label="$ui('功能点状态')" name="funcDisabledFlag">
          <a-switch
            v-model:checked="form.disabledFlag"
            :checkedValue="false"
            :unCheckedValue="true"
            :checked-children="$ui('启用')"
            :un-checked-children="$ui('禁用')"
          />
        </a-form-item>
        <a-form-item :label="$ui('权限类型')" name="permsType">
          <a-radio-group v-model:value="form.permsType">
            <a-radio v-for="item in MENU_PERMS_TYPE_ENUM" :key="item.value" :value="item.value">
              {{ item.desc }}
            </a-radio>
          </a-radio-group>
        </a-form-item>
        <a-form-item :label="$ui('前端权限')" name="webPerms" :help="$ui('用于前端按钮等功能的展示和隐藏，搭配v-privilege使用')">
          <a-input v-model:value="form.webPerms" :placeholder="$ui('请输入前端权限')" />
        </a-form-item>
        <a-form-item :label="$ui('后端权限')" name="apiPerms" :help="$ui('填写后端 @PreAuthorize 校验的权限码，多个权限码用英文逗号分隔')">
          <a-input v-model:value="form.apiPerms" :placeholder="$ui('请输入后端权限')" />
        </a-form-item>
      </template>
      <!--      功能点 end   -->
      <a-form-item :label="$ui('排序')" name="sort" :help="$ui('值越小越靠前')">
        <a-input-number v-model:value="form.sort" :min="0" :placeholder="$ui('请输入排序')" style="width: 100px" />
      </a-form-item>
    </a-form>
    <div class="footer">
      <a-button style="margin-right: 8px" @click="onClose">{{ $ui('取消') }}</a-button>
      <a-button style="margin-right: 8px" type="primary" :disabled="!ready || saving" @click="onSubmit(false)">{{ $ui('提交') }} </a-button>
      <a-button v-if="!form.menuId" type="primary" :disabled="!ready || saving" @click="onSubmit(true)">{{ $ui('提交并添加下一个') }} </a-button>
    </div>
  </a-drawer>
</template>
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import type { FormInstance } from 'ant-design-vue';
  import type { MenuEntry } from '/@/types/permission/menu-types';
  import { message } from 'ant-design-vue';
  import cloneDeep from 'lodash/cloneDeep.js';
  import isEmpty from 'lodash/isEmpty.js';
  import { computed, reactive, ref, shallowRef, watch } from 'vue';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import MenuTreeSelect from './menu-tree-select.vue';
  import { menuApi } from '/@/api/permission/menu-api';
  import IconSelect from '/@/components/common/icon-select.vue';
  import { MENU_DEFAULT_PARENT_ID, MENU_PERMS_TYPE_ENUM, MENU_TYPE_ENUM } from '/@/constants/permission/menu-constants';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import { menuView } from '/@/router/menu-views';
  import { useLoading } from '/@/composables/use-loading';

  const pageLoading = useLoading();

  // ----------------------- 以下是字段定义 emits props ------------------------
  // emit
  const emit = defineEmits(['reloadList']);

  // ----------------------- 展开、隐藏编辑窗口 ------------------------

  // 是否展示抽屉
  const visible = ref(false);

  const saving = shallowRef(false);

  //展开编辑窗口
  async function showDrawer(rowData?: Partial<MenuEntry>) {
    Object.assign(form, formDefault);
    if (rowData && !isEmpty(rowData)) {
      Object.assign(form, rowData);
      if (form.parentId === MENU_DEFAULT_PARENT_ID) {
        form.parentId = undefined;
      }
    }
    visible.value = true;
  }

  // 隐藏窗口
  function onClose() {
    visible.value = false;
    formRef.value?.resetFields();
    Object.assign(form, formDefault);
  }

  // ----------------------- form表单相关操作 ------------------------

  const formRef = ref<FormInstance>();
  const formDefault = {
    menuId: undefined,
    menuName: undefined,
    menuType: MENU_TYPE_ENUM.CATALOG.value,
    icon: undefined,
    parentId: undefined,
    path: undefined,
    permsType: MENU_PERMS_TYPE_ENUM.SPRING_SECURITY.value,
    webPerms: undefined,
    apiPerms: undefined,
    sort: undefined,
    visibleFlag: true,
    cacheFlag: false,
    component: undefined,
    contextMenuId: undefined,
    disabledFlag: false,
    frameFlag: false,
    frameUrl: undefined,
  };
  const form = reactive<Partial<MenuEntry>>({ ...formDefault });

  const canEdit = computed(() => hasWebPermission('system:menu:query') &&
    hasWebPermission(form.menuId ? 'system:menu:update' : 'system:menu:add'));
  const { data: options, ready, capture, refresh } = useAuthorizedQuery(
    () => visible.value && canEdit.value ? true : null,
    async () => (await menuApi.getTree(true)).data
  );
  watch(canEdit, (allowed) => { if (!allowed && visible.value) onClose(); });

  function continueResetForm() {
    refresh();
    const menuType = form.menuType;
    const parentId = form.parentId;
    const webPerms = form.webPerms;
    Object.assign(form, formDefault);
    formRef.value?.resetFields();
    form.menuType = menuType;
    form.parentId = parentId;
    if (form.menuType === MENU_TYPE_ENUM.POINTS.value) {
      form.contextMenuId = parentId;
    }
    // 移除最后一个：后面的内容
    if (webPerms && webPerms.lastIndexOf(':')) {
      form.webPerms = webPerms.substring(0, webPerms.lastIndexOf(':') + 1);
    }
  }

  const rules = {
    menuType: [{ required: true, get message() { return ui('菜单类型不能为空'); } }],
    permsType: [{ required: true, get message() { return ui('权限类型不能为空'); } }],
    menuName: [
      { required: true, get message() { return ui('菜单名称不能为空'); } },
      { max: 20, get message() { return ui('菜单名称不能大于20个字符'); }, trigger: 'blur' },
    ],
    path: [
      { required: true, get message() { return ui('路由地址不能为空'); } },
      { max: 100, get message() { return ui('路由地址不能大于100个字符'); }, trigger: 'blur' },
    ],
  };

  function validateForm(formRef: FormInstance) {
    return new Promise((resolve) => {
      formRef
        .validate()
        .then(() => {
          resolve(true);
        })
        .catch(() => {
          resolve(false);
        });
    });
  }

  const onSubmit = async (continueFlag = false) => {
    if (!formRef.value || !ready.value || saving.value) return;
    const current = capture();
    const validateFormRes = await validateForm(formRef.value);
    if (!current() || saving.value) return;
    if (!validateFormRes) {
      message.error(ui('参数验证错误，请仔细填写表单数据!'));
      return;
    }
    if (form.menuType === MENU_TYPE_ENUM.MENU.value && !form.frameFlag && !menuView(form.component)) {
      message.error(ui('组件路径不存在，请核对当前版本的页面路径'));
      return;
    }
    saving.value = true;
    pageLoading.show();
    try {
      const params = cloneDeep(form);
      // 若无父级ID 默认设置为0
      if (!params.parentId) {
        params.parentId = 0;
      }
      if (params.menuId) {
        await menuApi.update(params);
      } else {
        await menuApi.create(params);
      }
      if (!current()) return;
      message.success(`${params.menuId ? '修改' : '添加'}成功`);
      if (continueFlag) {
        continueResetForm();
      } else {
        onClose();
      }
      emit('reloadList');
    } catch (error) {
      errorReporter.captureError(error);
    } finally {
      saving.value = false;
      pageLoading.hide();
    }
  };

  function selectIcon(icon: string) {
    form.icon = icon;
  }

  // ----------------------- 以下是暴露的方法内容 ------------------------
  defineExpose({
    showDrawer,
  });
</script>
<style lang="less" scoped>
  .footer {
    position: absolute;
    right: 0;
    bottom: 0;
    width: 100%;
    border-top: 1px solid #e9e9e9;
    padding: 10px 16px;
    background: #fff;
    text-align: left;
    z-index: 1;
  }
</style>
