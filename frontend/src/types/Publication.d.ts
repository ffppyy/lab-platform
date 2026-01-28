// 论文相关类型定义

export interface Publication {
  id: number;
  title: string;
  authors: string;
  venue?: string; // 发表期刊/会议（统一字段）
  publication_date?: string; // 发表日期（后端返回的下划线格式）
  year?: number; // 年份（从publication_date提取）
  doi?: string;
  arxiv_id?: string;
  abstractContent?: string; // 摘要
  citation_count?: number;
  pdf_url?: string;
  code_url?: string;
  dataset_url?: string;
  project_url?: string;
  type: 'journal' | 'conference' | 'preprint' | 'other';
  status?: 'published' | 'in_review' | 'prepared';
  keywords?: string;
  isHighlight?: boolean; // 是否精选（前端计算）
  groupId?: number;
  groupName?: string;
  created_at: string;
  updated_at: string;
  claims?: PublicationClaim[];
}

export interface PublicationClaim {
  id: number;
  publicationId: number;
  userId: number;
  userName: string;
  userAvatar?: string;
  authorOrder?: number;
  isCorresponding: boolean;
  createdAt: string;
}

export interface DoiFetchResult {
  title: string;
  authors: string;
  journal?: string;
  year?: number;
  volume?: string;
  issue?: string;
  pages?: string;
  abstract?: string;
  type?: string;
}

export interface PublicationQueryParams {
  page?: number;
  size?: number;
  year?: number;
  type?: string;
  keyword?: string;
  groupId?: number;
  userId?: number;
  sortBy?: 'year' | 'citations' | 'latest';
}

export interface ClaimPublicationData {
  userId?: number;
  authorOrder?: number;
  isCorresponding?: boolean;
}
