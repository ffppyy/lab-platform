// 通知相关类型定义

export interface Notification {
  id: number;
  userId: number;
  type: NotificationType;
  content: string;
  senderId?: number;
  senderName?: string;
  senderAvatar?: string;
  sourceType?: string;      // 来源类型：moment-动态, comment-评论, quote-名场面, document-文档
  sourceId?: number;        // 来源内容ID
  sourceContent?: string;   // 来源内容摘要（用于显示标题）
  isRead: boolean;
  createdAt: string;
  // 兼容旧字段名
  title?: string;           // 别名，映射到 sourceContent
  targetType?: string;      // 别名，映射到 sourceType
  targetId?: number;        // 别名，映射到 sourceId
}

export type NotificationType =
  | 'comment'           // 评论通知
  | 'reply'             // 回复通知
  | 'like'              // 点赞通知
  | 'follow'            // 关注通知
  | 'mention'           // @提及通知
  | 'system'            // 系统通知
  | 'birthday'          // 生日祝福通知
  | 'document'          // 文档相关通知
  | 'publication'       // 论文相关通知
  | 'claim'             // 认领通知
  | 'changelog';        // 更新日志通知

export interface NotificationQueryParams {
  page?: number;
  size?: number;
  type?: NotificationType;
  isRead?: boolean;
}

export interface UnreadCount {
  total: number;
  byType?: { [key in NotificationType]?: number };
}
