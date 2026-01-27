// 树洞相关类型定义

export interface TreeHolePost {
  id: number;
  content: string;
  images?: string[];
  // 匿名名称（前端生成）
  anonymousName?: string;
  // 后端字段名
  upvoteCount: number;
  downvoteCount: number;
  // 兼容旧字段名
  upvotes?: number;
  downvotes?: number;
  commentCount: number;
  favoriteCount?: number;
  reportCount?: number;
  // 动态标签
  tags?: string | string[];
  status?: string;
  createdAt: string;
  updatedAt?: string;
}

export interface TreeHoleComment {
  id: number;
  postId: number;
  content: string;
  anonymousName: string;
  floor: number;
  replyToFloor?: number;
  replyToName?: string;
  createdAt: string;
}

export interface TreeHoleVote {
  postId: number;
  voteType: 'up' | 'down';
  fingerprint: string;
}

export interface TreeHoleVoteStatus {
  postId: number;
  voteType: 'up' | 'down' | null;
}

export interface TreeHoleQueryParams {
  page?: number;
  size?: number;
  sortBy?: 'latest' | 'hot' | 'controversial';
  tag?: string;
}

export interface PublishTreeHoleData {
  content: string;
  images?: string[];
  tags?: string[];
  fingerprint?: string;
}

export interface AddTreeHoleCommentData {
  content: string;
  fingerprint: string;
  replyToFloor?: number;
}
