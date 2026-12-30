<!--
  * 消息通知
  *
  * @Author linyi
  * @Date 2026年12月27日
  * @Email jingshuihuayue@qq.com
-->

<template>
  <div>
    <a-popover v-model:open="show" trigger="click" placement="bottomLeft" :getPopupContainer="getPopupContainer">
      <a-button type="text" style="padding: 4px 5px" :aria-label="$ui('未读消息')">
        <a-badge :count="unreadMessageCount">
          <div style="width: 26px; height: 26px">
            <BellOutlined :style="{ fontSize: '16px' }" />
          </div>
        </a-badge>
      </a-button>

      <template #content>
        <a-spin :spinning="loading">
          <a-tabs class="dropdown-tabs" centered :tabBarStyle="{ textAlign: 'center' }" style="width: 300px; z-index: 1030">
            <a-tab-pane key="message">
              <template #tab>
                {{ $ui('未读消息') }}
                <a-badge :count="unreadMessageCount" :show-zero="false" :offset="[-5, -15]" />
              </template>
              <a-list class="tab-pane" size="small">
                <a-list-item v-for="item in messageList" :key="item.messageId">
                  <a-list-item-meta>
                    <template #title>
                      <div class="title">
                        <a-badge status="error" />
                        <a @click="showMessageDetail(item)">{{ item.workCompanyId ? $ui(item.title) : item.title }}</a>
                      </div>
                    </template>
                    <template #description>
                      <span> {{ timeago(item.createTime) }}</span>
                    </template>
                  </a-list-item-meta>
                </a-list-item>
                <a-list-item v-if="unreadMessageCount > 3">
                  <a-button type="link" @click="gotoMessage" style="margin: 0 auto"> {{ $ui('查看更多') }}</a-button>
                </a-list-item>
              </a-list>
            </a-tab-pane>
          </a-tabs>
        </a-spin>
      </template>
    </a-popover>
    <MessageDetail ref="messageDetailModalRef" @refresh="queryMessage" />
  </div>
</template>

<script setup lang="ts">
  import type { MessageItem } from '/@/types/notification/message-types';
  import { computed, ref, watch } from 'vue';
  import { BellOutlined } from '@ant-design/icons-vue';
  import { useUserStore } from '/@/store/auth/user-store';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { messageApi } from '/@/api/notification/message-api';
  import dayjs from 'dayjs';
  import { theme } from 'ant-design-vue';
  import { useRouter } from 'vue-router';
  import MessageDetail from '/@/components/notification/message-detail.vue';
  import { useI18n } from 'vue-i18n';

  const { useToken } = theme;
  const { token } = useToken();

  function getPopupContainer() {
    return document.body;
  }

  const user = useUserStore();
  const show = ref(false);
  const unreadMessageCount = computed(() => user.unreadMessageCount);
  // Closing or reopening the popover must invalidate previous responses, including in the same session.
  watch(() => user.token, () => { show.value = false; }, { flush: 'sync' });
  watch(show, open => { if (open) user.queryUnreadMessageCount(); });
  const { data: messageList, loading, refresh: queryMessage } = useAuthorizedQuery(
    () => show.value && user.token ? user.token : null,
    async () => (await messageApi.getMyPage({ pageNum: 1, pageSize: 3, readFlag: false })).data.list
  );

  const messageDetailModalRef = ref<InstanceType<typeof MessageDetail>>();

  function showMessageDetail(data: MessageItem) {
    messageDetailModalRef.value?.show(data);
    show.value = false;
  }

  const router = useRouter();

  function gotoMessage() {
    show.value = false;
    router.push({ path: '/account', query: { menuId: 'message' } });
  }

  // ------------------------- 时间计算  -------------------------
  const { locale } = useI18n();
  function timeago(dateStr: string) {
    const created = dayjs(dateStr);
    if (!created.isValid()) return dateStr;
    const format = new Intl.RelativeTimeFormat(locale.value.replace('_', '-'), { numeric: 'auto' });
    const elapsed = dayjs();
    if (elapsed.diff(created, 'day') > 30) return created.format('YYYY-MM-DD');
    for (const unit of ['week', 'day', 'hour', 'minute'] as const) {
      const amount = elapsed.diff(created, unit);
      if (amount > 0) return format.format(-amount, unit);
    }
    return format.format(0, 'second');
  }
</script>

<style lang="less" scoped>
  @ats-page-tag-operate-width: 40px;
  @color-primary: v-bind('token.colorPrimary');

  .message-icon-div {
    cursor: pointer;
    height: 32px;
    width: 42px;
    padding-left: 10px;
  }

  .message-icon-div:hover {
    background: @hover-bg-color !important;
  }

  .header-notice {
    display: inline-block;
    transition: all 0.3s;

    span {
      vertical-align: initial;
    }

    .notice-badge {
      color: inherit;
    }
  }

  .title {
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    cursor: pointer;
  }

  .dropdown-tabs {
    border-radius: 4px;
  }

  .tab-pane {
    height: auto;
  }
</style>
