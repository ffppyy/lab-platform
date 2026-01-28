// 生日相关类型定义

export interface BirthdayUser {
  id?: number;
  userId: number;
  username?: string;
  realName?: string;
  avatar?: string;
  nickname?: string;
  // 兼容旧字段
  userName?: string;
  userAvatar?: string;
  birthdayMonth?: number;
  birthdayDay?: number;
}

export interface BirthdayWish {
  id: number;
  toUserId: number;
  fromUserId?: number;
  fromUserName?: string;
  fromUserAvatar?: string;
  isAnonymous: boolean;
  anonymousName?: string;
  content: string;
  year: number;
  createdAt: string;
}

export interface SendWishData {
  content: string;
  isAnonymous?: boolean;
}
