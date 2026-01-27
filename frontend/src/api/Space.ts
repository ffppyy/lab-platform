import Request from '@/utils/Request'
import type { http } from '@/types/Response'
import type {
  Galaxy,
  Planet,
  PlanetDetail,
  PlanetMember,
  UserProfile,
  UserQuote,
  QuoteComment,
  TimelineEvent,
  AddQuoteData,
  AddQuoteCommentData,
  AddTimelineData
} from '@/types/Space'

const request = Request.instance.request

export const spaceAPI = {
  /**
   * 获取星系（所有星球）
   */
  getGalaxy: (): http<Galaxy> =>
    request.get('/space/galaxy'),

  /**
   * 获取星球详情
   */
  getPlanet: (id: number): http<PlanetDetail> =>
    request.get(`/space/planet/${id}`),

  /**
   * 获取星球成员列表
   */
  getPlanetMembers: (id: number): http<PlanetMember[]> =>
    request.get(`/space/planet/${id}/members`),

  /**
   * 获取用户资料（名片）
   */
  getUserProfile: (id: number): http<UserProfile> =>
    request.get(`/space/user/${id}`),

  // === 用户语录相关 ===

  /**
   * 获取用户语录列表
   */
  getUserQuotes: (userId: number): http<UserQuote[]> =>
    request.get(`/space/user/${userId}/quotes`),

  /**
   * 添加语录
   */
  addUserQuote: (userId: number, data: AddQuoteData): http<UserQuote> =>
    request.post(`/space/user/${userId}/quotes`, data),

  /**
   * 删除语录
   */
  deleteUserQuote: (userId: number, quoteId: number): http<void> =>
    request.delete(`/space/user/${userId}/quotes/${quoteId}`),

  // === 语录评论相关 ===

  /**
   * 获取语录评论列表
   */
  getQuoteComments: (quoteId: number): http<QuoteComment[]> =>
    request.get(`/space/user/-/quotes/${quoteId}/comments`),

  /**
   * 批量获取语录评论数量
   */
  getQuoteCommentCounts: (quoteIds: number[]): http<{ [key: number]: number }> =>
    request.post('/space/quotes/comments/count', { quoteIds }),

  /**
   * 添加语录评论
   */
  addQuoteComment: (userId: number, quoteId: number, data: AddQuoteCommentData): http<QuoteComment> =>
    request.post(`/space/user/${userId}/quotes/${quoteId}/comments`, data),

  /**
   * 删除语录评论
   */
  deleteQuoteComment: (commentId: number, anonymousToken?: string): http<void> =>
    request.delete(`/space/quotes/comments/${commentId}`, {
      headers: anonymousToken ? { 'X-Anonymous-Token': anonymousToken } : {}
    }),

  // === 用户成长轨迹相关 ===

  /**
   * 获取用户成长轨迹
   */
  getUserTimeline: (userId: number): http<TimelineEvent[]> =>
    request.get(`/space/user/${userId}/timeline`),

  /**
   * 添加成长轨迹事件
   */
  addUserTimeline: (userId: number, data: AddTimelineData): http<TimelineEvent> =>
    request.post(`/space/user/${userId}/timeline`, data),

  /**
   * 更新成长轨迹事件
   */
  updateUserTimeline: (userId: number, timelineId: number, data: Partial<AddTimelineData>): http<TimelineEvent> =>
    request.put(`/space/user/${userId}/timeline/${timelineId}`, data),

  /**
   * 删除成长轨迹事件
   */
  deleteUserTimeline: (userId: number, timelineId: number): http<void> =>
    request.delete(`/space/user/${userId}/timeline/${timelineId}`)
}
