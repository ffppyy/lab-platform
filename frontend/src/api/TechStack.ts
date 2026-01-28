import Request from '@/utils/Request'

export interface TechStack {
  id: number
  userId: number
  name: string
  icon: string
  background: string
  category: string
  proficiency: number
  sortOrder: number
  isShow: number
  createdAt: string
  updatedAt: string
}

export interface TechStackStats {
  total: number
  categoryStats: Array<{ category: string; count: number }>
}

export const techStackAPI = {
  // 获取所有技术栈
  getAll(category?: string) {
    return Request.instance.request<TechStack[]>({
      url: '/tech-stack/list',
      method: 'get',
      params: { category }
    })
  },

  // 获取用户的技术栈
  getUserTechStacks(userId: number, category?: string) {
    return Request.instance.request<TechStack[]>({
      url: `/tech-stack/user/${userId}`,
      method: 'get',
      params: { category }
    })
  },

  // 获取我的技术栈
  getMyTechStacks(category?: string) {
    return Request.instance.request<TechStack[]>({
      url: '/tech-stack/my',
      method: 'get',
      params: { category }
    })
  },

  // 添加技术栈
  add(data: Partial<TechStack>) {
    return Request.instance.request<TechStack>({
      url: '/tech-stack',
      method: 'post',
      data
    })
  },

  // 更新技术栈
  update(id: number, data: Partial<TechStack>) {
    return Request.instance.request<TechStack>({
      url: `/tech-stack/${id}`,
      method: 'put',
      data
    })
  },

  // 删除技术栈
  delete(id: number) {
    return Request.instance.request({
      url: `/tech-stack/${id}`,
      method: 'delete'
    })
  },

  // 获取统计信息
  getStats() {
    return Request.instance.request<TechStackStats>({
      url: '/tech-stack/stats',
      method: 'get'
    })
  }
}
