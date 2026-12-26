import type { PageQuery, Page, TimeFilter } from '/@/types/api-types';
import type { MessageRequest, MessageItem } from '/@/types/notification/message-types';
import { getRequest, postRequest } from '/@/api/http-client';

export const messageApi = {
  // 通知消息-分页查询
  getMyPage: (param: PageQuery & TimeFilter & { searchWord?: string; messageType?: number; readFlag?: boolean | null }) => {
    return postRequest<Page<MessageItem>>('/support/message/queryMyMessage', param);
  },
  // 通知消息-查询未读消息数
  getUnreadCount: () => {
    return getRequest<number>('/support/message/getUnreadCount');
  },
  // 通知消息-标记已读
  updateReadFlag: (messageId: number) => {
    return getRequest(`/support/message/read/${messageId}`);
  },

  //通知消息-分页查询
  getPage: (param: PageQuery & TimeFilter & { searchWord?: string; messageType?: number; readFlag?: number }) => {
    return postRequest<Page<MessageItem>>('/message/query', param);
  },

  //通知消息-新建
  sendMessages: (param: MessageRequest[]) => {
    return postRequest('/message/sendMessages', param);
  },

  //通知消息-删除
  remove: (messageId: number) => {
    return getRequest(`/message/delete/${messageId}`);
  },
};
