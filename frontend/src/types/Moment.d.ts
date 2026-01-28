// 动态相关类型定义

export interface Moment {
  id: number;
  content: string;
  images?: string; // JSON string of image URLs
  userId: number;
  username?: string;
  nickname?: string;
  realName?: string;
  avatar?: string;
  isAnonymous: number; // 0-否 1-是
  anonymousToken?: string;
  topic?: string;
  isPinned?: number;
  linkUrl?: string;
  linkTitle?: string;
  linkDesc?: string;
  linkImage?: string;
  createdAt: string;
  updatedAt: string;

  // Computed display fields (for backwards compatibility)
  authorId?: number;
  authorName?: string;
  authorAvatar?: string;
  anonymousName?: string;
  commentCount?: number;
  favoriteCount?: number;
  reactions?: ReactionStats;
}

export interface MomentComment {
  id: number;
  momentId: number;
  content: string;
  userId?: number;
  username?: string;
  nickname?: string;
  realName?: string;
  avatar?: string;
  isAnonymous: number; // 0-否 1-是
  anonymousToken?: string;
  parentId?: number;
  replyToUserId?: number;
  replyToUsername?: string;
  createdAt: string;

  // Legacy fields for backwards compatibility
  userName?: string;
  userAvatar?: string;
  anonymousName?: string;
  replyToId?: number;
  replyToName?: string;
}

export interface ReactionStats {
  [reactionType: string]: number;
}

export interface MyReaction {
  reactionType: string | null;
}

export type ReactionType = 'like' | 'love' | 'haha' | 'wow' | 'sad' | 'angry';

export interface MomentQueryParams {
  pageNum?: number;
  pageSize?: number;
  keyword?: string;
  userId?: number;
}

export interface PublishMomentData {
  content: string;
  images?: string; // JSON string of image URLs
  isAnonymous?: number; // 0-否 1-是
  anonymousToken?: string;
}

export interface AddMomentCommentData {
  content: string;
  isAnonymous?: number; // 0-否 1-是
  anonymousToken?: string;
  parentId?: number; // 被回复的评论ID
}
