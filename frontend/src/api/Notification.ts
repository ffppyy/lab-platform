import Request from '@/utils/Request'
import type { http, Paginate } from '@/types/Response'
import type { Notification, NotificationQueryParams, UnreadCount } from '@/types/Notification'

const request = Request.instance.request

export const notificationAPI = {
  /**
   * 获取通知列表
   */
  getNotifications: (params?: NotificationQueryParams): http<Paginate<Notification>> =>
    request.get('/notification/list', { params }),

  /**
   * 获取未读消息数量
   */
  getUnreadCount: (): http<number> =>
    request.get('/notification/unread-count'),

  /**
   * 获取详细的未读统计
   */
  getUnreadStats: (): http<UnreadCount> =>
    request.get('/notification/unread-stats'),

  /**
   * 标记消息为已读
   */
  markAsRead: (id: number): http<void> =>
    request.put(`/notification/${id}/read`),

  /**
   * 标记所有消息为已读
   */
  markAllAsRead: (): http<void> =>
    request.put('/notification/read-all'),

  /**
   * 删除通知
   */
  deleteNotification: (id: number): http<void> =>
    request.delete(`/notification/${id}`)
}
