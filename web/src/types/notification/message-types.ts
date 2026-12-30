export interface MessageRequest {
  messageType: number;
  receiverUserType: number;
  receiverUserId: number;
  title: string;
  content: string;
  dataId?: string;
}

export interface MessageItem extends MessageRequest {
  messageId: number;
  workCompanyId?: number;
  readFlag: boolean;
  readTime?: string;
  createTime: string;
}
