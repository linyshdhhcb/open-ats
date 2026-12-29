<!--
  * 头像
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->

<template>
  <a-dropdown class="header-trigger" :get-popup-container="getPopupContainer">
    <div class="wrapper">
      <img class="avatar-image" :src="avatar" v-if="avatar" />
      <a-avatar v-else style="margin: 0 5px" :size="20" id="openAtsAvatar">
        {{ avatarName }}
      </a-avatar>
      <span class="name">{{ actualName }}</span>
    </div>
    <template #overlay>
      <a-menu :class="['avatar-menu']">
        <a-menu-item @click="toAccount()">
          <span>{{ $ui('个人中心') }}</span>
        </a-menu-item>
        <a-menu-item @click="toAccount(ACCOUNT_MENU.PASSWORD.menuId)">
          <span>{{ $ui('修改密码') }}</span>
        </a-menu-item>
        <a-menu-item @click="onLogout">
          <span>{{ $ui('退出登录') }}</span>
        </a-menu-item>
      </a-menu>
    </template>
  </a-dropdown>
</template>
<script setup lang="ts">
  import { computed, ref, onMounted } from 'vue';
  import { loginApi } from '/@/api/auth/login-api';
  import { useUserStore } from '/@/store/auth/user-store';
  import { useAvatar } from '/@/composables/use-private-image';
  import { errorReporter } from '/@/utils/error-reporting-utils';
  import { useRouter } from 'vue-router';
  import { ACCOUNT_MENU } from '/@/config/account-menu-config';

  // 头像背景颜色
  const AVATAR_BACKGROUND_COLOR_ARRAY = ['#87d068', '#00B853', '#f56a00', '#1890ff'];

  //监听退出登录方法
  async function onLogout() {
    const user = useUserStore();
    const token = user.token;
    if (!token || !user.isCurrentSession(token)) return;
    try {
      await loginApi.logout();
    } catch (e) {
      errorReporter.captureError(e);
    } finally {
      if (user.logout(token)) location.reload();
    }
  }

  // ------------------------ 个人中心 ------------------------
  const router = useRouter();
  function toAccount(menuId?: string) {
    router.push({
      path: '/account',
      query: { menuId },
    });
  }

  function getPopupContainer() {
    return document.body;
  }

  // ------------------------ 以下是 头像和姓名 相关 ------------------------

  const avatarName = ref('');
  const avatar = useAvatar();
  const actualName = computed(() => useUserStore().actualName);

  // 更新头像信息
  function updateAvatar() {
    if (useUserStore().actualName) {
      avatarName.value = useUserStore().actualName.substr(0, 1);
      const avatar = document.getElementById('openAtsAvatar');
      if (avatar) {
        avatar.style.backgroundColor = AVATAR_BACKGROUND_COLOR_ARRAY[hashcode(avatarName.value) % 4];
      }
    }
  }

  /**
   * 通过计算固定字符串的hash，来选择颜色，这也每次登录的颜色是相同的
   */
  function hashcode(str: string) {
    let hash = 1,
      i,
      chr;
    if (str.length === 0) return hash;
    for (i = 0; i < str.length; i++) {
      chr = str.charCodeAt(i);
      hash = (hash << 5) - hash + chr;
      hash |= 0; // Convert to 32bit integer
    }
    return hash;
  }

  onMounted(updateAvatar);
</script>
<style lang="less" scoped>
  .wrapper {
    cursor: pointer;
    display: flex;
    align-items: center;

    .avatar-image {
      width: 20px;
      height: 20px;
      object-fit: cover;
      border-radius: 50%;
    }
  }

  .header-trigger {
    height: @header-user-height;
    line-height: @header-user-height;

    .avatar {
      vertical-align: middle;
    }

    .name {
      margin-left: 5px;
      font-weight: 500;
    }
  }
</style>
