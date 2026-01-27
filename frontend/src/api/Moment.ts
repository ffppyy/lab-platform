import Request from '@/utils/Request'
import type { http, Paginate } from '@/types/Response'
import type {
  Moment,
  MomentComment,
  ReactionStats,
  MyReaction,
  MomentQueryParams,
  PublishMomentData,
  AddMomentCommentData,
  ReactionType
} from '@/types/Moment'

const request = Request.instance.request

export const momentAPI = {
  /**
   * 获取动态时间线
   */
  getTimeline: (params?: MomentQueryParams): http<Paginate<Moment>> =>
    request.get('/moment/timeline', { params }),

  /**
   * 获取用户的动态列表
   */
  getUserMoments: (userId: number, params?: MomentQueryParams): http<Paginate<Moment>> =>
    request.get(`/moment/user/${userId}`, { params }),

  /**
   * 发布动态
   */
  publishMoment: (data: PublishMomentData): http<Moment> =>
    request.post('/moment', data),

  /**
   * 删除动态
   */
  deleteMoment: (id: number, anonymousToken?: string): http<void> =>
    request.delete(`/moment/${id}`, {
      headers: anonymousToken ? { 'X-Anonymous-Token': anonymousToken } : {}
    }),

  // === 评论相关 ===

  /**
   * 获取动态的评论列表
   */
  getComments: (momentId: number): http<MomentComment[]> =>
    request.get(`/moment/${momentId}/comments`),

  /**
   * 批量获取评论数量
   */
  getCommentCounts: (momentIds: number[]): http<{ [key: number]: number }> =>
    request.post('/moment/comments/count', { momentIds }),

  /**
   * 添加评论
   */
  addComment: (momentId: number, data: AddMomentCommentData): http<MomentComment> =>
    request.post(`/moment/${momentId}/comments`, data),

  /**
   * 删除评论
   */
  deleteComment: (commentId: number, anonymousToken?: string): http<void> =>
    request.delete(`/moment/comments/${commentId}`, {
      headers: anonymousToken ? { 'X-Anonymous-Token': anonymousToken } : {}
    }),

  /**
   * 获取用户的评论列表
   */
  getUserComments: (userId: number, params?: { page?: number; size?: number }): http<Paginate<MomentComment>> =>
    request.get(`/moment/comments/user/${userId}`, { params }),

  // === 收藏相关 ===

  /**
   * 收藏动态
   */
  addFavorite: (momentId: number): http<void> =>
    request.post(`/moment/${momentId}/favorite`),

  /**
   * 取消收藏
   */
  removeFavorite: (momentId: number): http<void> =>
    request.delete(`/moment/${momentId}/favorite`),

  /**
   * 批量检查收藏状态
   * 返回已收藏的动态ID列表
   */
  checkFavorited: (momentIds: number[]): http<number[]> =>
    request.post('/moment/favorites/check', { momentIds }),

  /**
   * 获取用户的收藏列表
   */
  getUserFavorites: (userId: number, params?: { page?: number; size?: number }): http<Paginate<Moment>> =>
    request.get(`/moment/favorites/user/${userId}`, { params }),

  // === 表情反应相关 ===

  /**
   * 获取动态的反应统计
   */
  getReactionStats: (momentId: number): http<ReactionStats> =>
    request.get(`/moment/${momentId}/reactions/stats`),

  /**
   * 获取我的反应
   */
  getMyReaction: (momentId: number): http<MyReaction> =>
    request.get(`/moment/${momentId}/reactions/my`),

  /**
   * 切换反应（点击同类型取消，点击不同类型切换）
   */
  toggleReaction: (momentId: number, reactionType: ReactionType): http<ReactionStats> =>
    request.post(`/moment/${momentId}/reactions`, null, { params: { reactionType } })
}
