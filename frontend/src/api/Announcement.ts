import Request from '@/utils/Request'

const request = Request.instance.request

export interface Announcement {
  id: number
  title: string | null
  content: string
  type: 'notice' | 'activity' | 'update' | 'important'
  isTop: boolean
  isEnabled: boolean
  publisherId: number | null
  publisherName: string | null
  createdAt: string
  updatedAt: string
}

export interface CreateAnnouncementDto {
  title?: string
  content: string
  type?: string
  isTop?: boolean
  isEnabled?: boolean
}

export const announcementAPI = {
  /**
   * 获取首页公告
   */
  getHomeAnnouncements: (limit: number = 5): http<Announcement[]> => {
    return request.get('/announcement/home', { params: { limit } })
  },

  /**
   * 分页获取公告列表
   */
  getList: (page: number = 1, size: number = 10, type?: string): http<Paginate<Announcement>> => {
    return request.get('/announcement/list', { params: { page, size, type } })
  },

  /**
   * 获取公告详情
   */
  getDetail: (id: number): http<Announcement> => {
    return request.get(`/announcement/${id}`)
  },

  /**
   * 创建公告
   */
  create: (data: CreateAnnouncementDto): http<Announcement> => {
    return request.post('/announcement', data)
  },

  /**
   * 更新公告
   */
  update: (id: number, data: Partial<CreateAnnouncementDto>): http<void> => {
    return request.put(`/announcement/${id}`, data)
  },

  /**
   * 删除公告
   */
  delete: (id: number): http<void> => {
    return request.delete(`/announcement/${id}`)
  },

  /**
   * 切换公告状态
   */
  toggleStatus: (id: number): http<void> => {
    return request.put(`/announcement/${id}/toggle-status`)
  },

  /**
   * 切换置顶状态
   */
  toggleTop: (id: number): http<void> => {
    return request.put(`/announcement/${id}/toggle-top`)
  }
}
