<template>
  <div class="center-container">
    <!--  页面标题-->
    <div class="header-title">{{ $ui('个人中心') }}</div>

    <!--  内容区域-->
    <div class="center-form-area">
      <a-row>
        <a-col flex="350px">
          <a-form ref="formRef" :model="form" :rules="rules" layout="vertical">
            <a-form-item :label="$ui('登录账号')" name="loginName">
              <a-input class="form-item" v-model:value.trim="form.loginName" :placeholder="$ui('请输入登录账号')" disabled />
            </a-form-item>
            <a-form-item :label="$ui('部门')" name="departmentId">
              <DepartmentTreeSelect
                class="form-item"
                width="100%"
                :init="false"
                v-model:value="form.departmentId"
                disabled
              />
            </a-form-item>
            <a-form-item :label="$ui('员工名称')" name="actualName">
              <a-input class="form-item" v-model:value.trim="form.actualName" :placeholder="$ui('请输入员工名称')" />
            </a-form-item>
            <a-form-item :label="$ui('性别')" name="gender">
              <enum-select class="form-item" v-model:value="form.gender" :placeholder="$ui('请选择性别')" enum-name="GENDER_ENUM" />
            </a-form-item>
            <a-form-item :label="$ui('手机号码')" name="phone">
              <a-input class="form-item" v-model:value.trim="form.phone" :placeholder="$ui('请输入手机号码')" />
            </a-form-item>
            <a-form-item :label="$ui('邮箱')" name="email">
              <a-input v-model:value.trim="form.email" :placeholder="$ui('请输入邮箱')" />
            </a-form-item>
            <a-form-item :label="$ui('职务')" name="positionId">
              <PositionSelect v-model:value="form.positionId" :placeholder="$ui('请选择职务')" />
            </a-form-item>
            <a-form-item :label="$ui('备注')" name="remark">
              <a-textarea class="form-item" v-model:value="form.remark" :placeholder="$ui('请输入备注')" :rows="4" />
            </a-form-item>
          </a-form>
          <a-button type="primary" @click="onSubmit">{{ $ui('更新个人信息') }}</a-button>
        </a-col>
        <a-col flex="auto">
          <a-form style="padding-left: 80px" layout="vertical">
            <a-form-item :label="$ui('头像')" name="avatar">
              <br />
              <a-upload
                name="avatar"
                list-type="picture-card"
                class="avatar-uploader"
                :show-upload-list="false"
                :headers="{ Authorization: 'Bearer ' + useUserStore().getToken }"
                :customRequest="customRequest"
                :before-upload="beforeUpload"
              >
                <div v-if="avatarUrl" class="avatar-container">
                  <img :src="avatarUrl" class="avatar-image" alt="avatar" />
                  <div class="overlay">
                    <span>{{ $ui('更新头像') }}</span>
                  </div>
                </div>
                <div v-else>
                  <loading-outlined v-if="updateAvatarLoading" />
                  <plus-outlined v-else />
                  <div class="ant-upload-text">{{ $ui('上传头像') }}</div>
                </div>
              </a-upload>
            </a-form-item>
          </a-form>
        </a-col>
      </a-row>
    </div>
  </div>
</template>
<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import type { FormInstance } from 'ant-design-vue';
  import type { SessionInfo } from '/@/types/auth/login-types';
  import { onMounted, reactive, ref } from 'vue';
  import { regular } from '/@/constants/validation-constants';
  import DepartmentTreeSelect from '/@/components/organization/department-tree-select.vue';
  import PositionSelect from '/@/components/organization/position-select.vue';
  import EnumSelect from '/@/components/common/enum-select.vue';
  import { loginApi } from '/@/api/auth/login-api';
  import { useUserStore } from '/@/store/auth/user-store';
  import { message } from 'ant-design-vue';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import { employeeApi } from '/@/api/organization/employee-api';
  import { useLoading } from '/@/composables/use-loading';
  import { useAvatar } from '/@/composables/use-private-image';
  import { fileApi } from '/@/api/file/file-api';
  import { FILE_FOLDER_TYPE_ENUM } from '/@/constants/file/file-enums';

  const pageLoading = useLoading();

  // 组件ref
  const formRef = ref<FormInstance>();

  const formDefault = {
    // 员工ID
    employeeId: undefined,
    // 头像
    avatar: undefined,
    // 登录账号
    loginName: '',
    // 员工名称
    actualName: '',
    // 性别
    gender: undefined,
    // 手机号码
    phone: '',
    // 部门id
    departmentId: undefined,
    // 邮箱
    email: undefined,
    // 职务级别
    positionId: undefined,
    // 是否禁用
    disabledFlag: undefined,
    // 备注
    remark: '',
  };
  const form = reactive<Partial<SessionInfo>>({ ...formDefault });
  const rules = {
    actualName: [
      { required: true, get message() { return ui('姓名不能为空'); } },
      { max: 30, get message() { return ui('姓名不能大于30个字符'); }, trigger: 'blur' },
    ],
    phone: [
      { required: true, get message() { return ui('手机号不能为空'); } },
      { pattern: regular.phone, get message() { return ui('请输入正确的手机号码'); }, trigger: 'blur' },
    ],
    gender: [{ required: true, get message() { return ui('性别不能为空'); } }],
    email: [{ required: true, get message() { return ui('请输入邮箱'); } }],
  };
  // 头像地址
  const avatarUrl = useAvatar();

  // 查询登录信息
  async function getLoginInfo() {
    try {
      //获取登录用户信息
      const res = await loginApi.getLoginInfo();
      let data = res.data;
      //更新用户信息到pinia
      if (!useUserStore().setUserLoginInfo(data)) return;
      // 当前form展示
      form.employeeId = data.employeeId;
      form.loginName = data.loginName;
      form.actualName = data.actualName;
      form.gender = data.gender;
      form.phone = data.phone;
      form.departmentId = data.departmentId;
      form.email = data.email;
      form.positionId = data.positionId;
      form.remark = data.remark;
      form.disabledFlag = data.disabledFlag;
    } catch (e) {
      errorReporter.captureError(e);
    }
  }

  // 头像上传
  const accept = ref('.jpg,.jpeg,.png,.gif');
  const maxSize = ref(10);
  const folder = ref(FILE_FOLDER_TYPE_ENUM.COMMON.value);
  let updateAvatarLoading = ref(false);
  function beforeUpload(file: File) {
    const suffixIndex = file.name.lastIndexOf('.');
    const fileSuffix = file.name.substring(suffixIndex <= -1 ? 0 : suffixIndex);
    if (accept.value.indexOf(fileSuffix) === -1) {
      message.error(`只支持上传 ${accept.value.replaceAll(',', ' ')} 格式的文件`);
      return false;
    }

    const isLimitSize = file.size / 1024 / 1024 < maxSize.value;
    if (!isLimitSize) {
      message.error(`单个文件大小必须小于 ${maxSize.value} Mb`);
      return false;
    }
    return true;
  }

  async function customRequest(options: { file: File }) {
    updateAvatarLoading.value = true;
    try {
      const formData = new FormData();
      formData.append('file', options.file);
      let res = await fileApi.upload(formData, folder.value);
      let file = res.data;
      // 更新头像
      let updateAvatarForm = { avatar: file.fileKey };
      await employeeApi.updateAvatar(updateAvatarForm);
      useUserStore().avatarVersion++;
      message.success(ui('更新成功'));
      // 重新获取详情，刷新整体缓存
      await getLoginInfo();
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      updateAvatarLoading.value = false;
    }
  }

  // 更新员工信息
  async function updateEmployee() {
    pageLoading.show();
    try {
      await employeeApi.updateProfile(form);
      message.success(ui('更新成功'));
      // 重新获取详情，刷新整体缓存
      await getLoginInfo();
    } catch (error) {
      errorReporter.captureError(error);
    } finally {
      pageLoading.hide();
    }
  }

  // 表单提交
  function onSubmit() {
    formRef.value
      ?.validate()
      .then(() => {
        updateEmployee();
      })
      .catch(() => {
        message.error(ui('参数验证错误，请仔细填写表单数据!'));
      });
  }

  onMounted(() => {
    getLoginInfo();
  });
</script>
<style lang="less" scoped>
  .center-container {
    height: 100%;
    display: flex;
    flex-direction: column;

    .header-title {
      font-size: 20px;
      flex-shrink: 0;
    }

    .center-form-area {
      margin-top: 20px;
      flex: 1;
      overflow-y: auto;
      min-height: 0;


      .avatar-container {
        position: relative;
        border-radius: 50%;
        overflow: hidden;
        width: 100%;
        height: 100%;

        .avatar-image {
          width: 100%;
          height: 100%;
          object-fit: cover;
        }

        .overlay {
          position: absolute;
          top: 0;
          left: 0;
          right: 0;
          bottom: 0;
          background-color: rgba(0, 0, 0, 0.5);
          opacity: 0;
          transition: opacity 0.3s ease;
          display: flex;
          justify-content: center;
          align-items: center;
          color: #ffffff;
          font-size: 17px;
        }

        &:hover .overlay {
          opacity: 1; /* 鼠标悬停时显示蒙版 */
        }
      }

      .avatar-uploader {
        :deep(.ant-upload) {
          border-radius: 50%;
          width: 150px;
          height: 150px;
        }
      }

      .ant-upload-select-picture-card i {
        font-size: 32px;
        color: #999;
      }

      .ant-upload-select-picture-card .ant-upload-text {
        margin-top: 8px;
        color: #666;
      }
    }
  }
</style>
