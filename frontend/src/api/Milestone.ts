import Request from '@/utils/Request'

export interface Milestone {
  id: number
  userId: number
  title: string
  description: string
  category: string
  eventDate: string
  icon: string
  isHighlight: number
  sortOrder: number
  createdAt: string
  updatedAt: string
  creatorName?: string
}

export interface MilestoneListResponse {
  page: number
  size: number
  total: number
  records: Milestone[]
}

export interface MilestoneStats {
  total: number
  highlights: number
  categoryStats: Array<{ category: string; count: number }>
  years: number[]
}

export const milestoneAPI = {
  // 获取里程碑列表（分页）
  getMilestones(params: { category?: string; year?: number; pageNum?: number; pageSize?: number }) {
    return Request.instance.request<MilestoneListResponse>({
      url: '/milestone/list',
      method: 'get',
      params
    })
  },

  // 获取所有里程碑（不分页）
  getAllMilestones(params: { category?: string; year?: number }) {
    return Request.instance.request<Milestone[]>({
      url: '/milestone/all',
      method: 'get',
      params
    })
  },

  // 获取所有年份
  getAllYears() {
    return Request.instance.request<number[]>({
      url: '/milestone/years',
      method: 'get'
    })
  },

  // 获取里程碑详情
  getMilestone(id: number) {
    return Request.instance.request<Milestone>({
      url: `/milestone/${id}`,
      method: 'get'
    })
  },

  // 添加里程碑
  addMilestone(data: Partial<Milestone>) {
    return Request.instance.request<Milestone>({
      url: '/milestone',
      method: 'post',
      data
    })
  },

  // 更新里程碑
  updateMilestone(id: number, data: Partial<Milestone>) {
    return Request.instance.request<Milestone>({
      url: `/milestone/${id}`,
      method: 'put',
      data
    })
  },

  // 删除里程碑
  deleteMilestone(id: number) {
    return Request.instance.request({
      url: `/milestone/${id}`,
      method: 'delete'
    })
  },

  // 获取统计信息
  getStats() {
    return Request.instance.request<MilestoneStats>({
      url: '/milestone/stats',
      method: 'get'
    })
  }
}
