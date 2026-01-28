// 文档相关类型定义

export interface Document {
  id: number;
  title: string;
  content: string;
  summary?: string;
  categoryId?: number;
  categoryName?: string;
  authorId: number;
  authorName?: string;
  authorNickname?: string;
  authorRealName?: string;
  authorAvatar?: string;
  viewCount: number;
  likeCount: number;
  dislikeCount: number;
  commentCount: number;
  tags?: string[];
  isPublic: boolean;
  isTop?: number;
  sortOrder?: number;
  createdAt: string;
  updatedAt: string;
}

export interface DocumentVersion {
  id: number;
  documentId: number;
  versionNumber: number;
  content: string;
  summary?: string;
  changeLog?: string;
  editorId: number;
  editorName: string;
  createdAt: string;
}

export interface DocumentComment {
  id: number;
  documentId: number;
  content: string;
  userId: number;
  userName: string;
  userAvatar?: string;
  createdAt: string;
}

export interface DocumentCategory {
  id: number;
  name: string;
  description?: string;
  parentId?: number;
  order: number;
  documentCount?: number;
  children?: DocumentCategory[];
}

// 分组文档中的单个文档（带已读状态）
export interface GroupedDocumentItem {
  id: number;
  title: string;
  authorName: string;
  authorAvatar?: string;
  viewCount: number;
  likeCount: number;
  commentCount: number;
  isTop: number;
  createdAt: string;
  updatedAt: string;
  isRead: boolean;
  coverImage?: string;  // 从文档内容提取的第一张图片
}

// 按分类分组的文档数据
export interface GroupedCategory {
  id: number;
  name: string;
  description?: string;
  documentCount: number;
  documents: GroupedDocumentItem[];
}

export interface DocumentVote {
  documentId: number;
  userId: number;
  voteType: 'up' | 'down';
}

export interface DocumentQueryParams {
  page?: number;
  size?: number;
  categoryId?: number;
  keyword?: string;
  authorId?: number;
  sortBy?: 'latest' | 'popular' | 'votes';
}
