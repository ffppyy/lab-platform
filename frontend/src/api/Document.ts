import Request from '@/utils/Request'
import type { http, Paginate } from '@/types/Response'
import type {
  Document,
  DocumentVersion,
  DocumentComment,
  DocumentCategory,
  DocumentQueryParams,
  DocumentVote,
  GroupedCategory
} from '@/types/Document'

const request = Request.instance.request

export const documentAPI = {
  /**
   * 获取文档列表
   */
  getDocuments: (params?: DocumentQueryParams): http<Paginate<Document>> =>
    request.get('/doc/documents', { params }),

  /**
   * 获取文档详情
   */
  getDocument: (id: number): http<Document> =>
    request.get(`/doc/documents/${id}`),

  /**
   * 创建文档
   */
  createDocument: (data: Partial<Document>): http<Document> =>
    request.post('/doc/documents', data),

  /**
   * 更新文档
   */
  updateDocument: (id: number, data: Partial<Document>): http<Document> =>
    request.put(`/doc/documents/${id}`, data),

  /**
   * 删除文档
   */
  deleteDocument: (id: number): http<void> =>
    request.delete(`/doc/documents/${id}`),

  /**
   * 搜索文档
   */
  searchDocuments: (params: { keyword: string; page?: number; size?: number }): http<Paginate<Document>> =>
    request.get('/doc/search', { params }),

  /**
   * 获取用户的文档列表
   */
  getUserDocuments: (userId: number, params?: DocumentQueryParams): http<Paginate<Document>> =>
    request.get(`/doc/documents/user/${userId}`, { params }),

  /**
   * 获取文档分类列表
   */
  getCategories: (): http<DocumentCategory[]> =>
    request.get('/doc/categories'),

  /**
   * 创建文档分类
   */
  createCategory: (data: { name: string; parentId?: number; sortOrder?: number }): http<DocumentCategory> =>
    request.post('/doc/categories', data),

  /**
   * 按分类分组获取文档（首页展示用）
   */
  getDocumentsGrouped: (limit?: number): http<GroupedCategory[]> =>
    request.get('/doc/documents/grouped', { params: { limit: limit || 6 } }),

  /**
   * 标记文档为已读
   */
  markAsRead: (documentId: number): http<void> =>
    request.post(`/doc/documents/${documentId}/read`),

  /**
   * 检查文档是否已读
   */
  checkRead: (documentId: number): http<boolean> =>
    request.get(`/doc/documents/${documentId}/read`),

  /**
   * 获取阅读统计
   */
  getReadStats: (): http<{ readCount: number; totalCount: number; readRate: number }> =>
    request.get('/doc/read/stats'),

  // === 文档版本相关 ===

  /**
   * 获取文档版本历史
   */
  getDocumentVersions: (documentId: number): http<DocumentVersion[]> =>
    request.get(`/doc/documents/${documentId}/versions`),

  /**
   * 获取特定版本内容
   */
  getDocumentVersion: (documentId: number, versionId: number): http<DocumentVersion> =>
    request.get(`/doc/documents/${documentId}/versions/${versionId}`),

  // === 文档投票相关 ===

  /**
   * 获取用户的投票状态
   */
  getUserVote: (documentId: number): http<DocumentVote | null> =>
    request.get(`/doc/documents/${documentId}/vote`),

  /**
   * 投票（赞/踩）
   */
  vote: (documentId: number, voteType: 'up' | 'down'): http<{ upvotes: number; downvotes: number }> =>
    request.post(`/doc/documents/${documentId}/vote`, null, { params: { voteType } }),

  /**
   * 取消投票
   */
  cancelVote: (documentId: number): http<void> =>
    request.delete(`/doc/documents/${documentId}/vote`),

  // === 文档评论相关 ===

  /**
   * 获取文档评论列表
   */
  getComments: (documentId: number): http<DocumentComment[]> =>
    request.get(`/doc/documents/${documentId}/comments`),

  /**
   * 添加评论
   */
  addComment: (documentId: number, content: string): http<DocumentComment> =>
    request.post(`/doc/documents/${documentId}/comments`, null, { params: { content } }),

  /**
   * 删除评论
   */
  deleteComment: (documentId: number, commentId: number): http<void> =>
    request.delete(`/doc/documents/${documentId}/comments/${commentId}`),

  /**
   * 获取用户的评论列表
   */
  getUserComments: (userId: number, params?: { page?: number; size?: number }): http<Paginate<DocumentComment>> =>
    request.get(`/doc/comments/user/${userId}`, { params }),

  // === 文档收藏相关 ===

  /**
   * 收藏文档
   */
  addFavorite: (documentId: number): http<void> =>
    request.post(`/doc/documents/${documentId}/favorite`),

  /**
   * 取消收藏
   */
  removeFavorite: (documentId: number): http<void> =>
    request.delete(`/doc/documents/${documentId}/favorite`),

  /**
   * 检查是否已收藏
   */
  checkFavorited: (documentId: number): http<boolean> =>
    request.get(`/doc/documents/${documentId}/favorite`),

  /**
   * 获取用户的收藏列表
   */
  getUserFavorites: (userId: number, params?: { page?: number; size?: number }): http<Paginate<Document>> =>
    request.get(`/doc/favorites/user/${userId}`, { params }),

  /**
   * 生成文档AI摘要
   */
  generateSummary: (documentId: number): http<string> =>
    request.post(`/doc/documents/${documentId}/summary`)
}
