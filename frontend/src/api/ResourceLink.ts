import Request from '@/utils/Request'

// 资源链接分类
export interface ResourceLinkCategory {
  id: number
  name: string
  icon: string
  color: string
  sortOrder: number
  linkCount?: number
}

// 资源链接
export interface ResourceLink {
  id?: number
  title: string
  description: string
  url: string
  icon: string
  categoryId: number
  userId?: number
  status?: number  // 0-待审核 1-已通过 2-已拒绝
  isFeatured?: number
  clickCount?: number
  sortOrder?: number
  createdAt?: string
  updatedAt?: string
  // 关联字段
  categoryName?: string
  categoryIcon?: string
  categoryColor?: string
  submitterName?: string
}

export const resourceLinkAPI = {
  // 获取所有分类
  getCategories() {
    return Request.instance.request<ResourceLinkCategory[]>({
      url: '/resource-link/categories',
      method: 'get'
    })
  },

  // 获取所有链接和分类
  getAllLinks() {
    return Request.instance.request<{ links: ResourceLink[], categories: ResourceLinkCategory[] }>({
      url: '/resource-link/list',
      method: 'get'
    })
  },

  // 按分类获取链接
  getLinksByCategory(categoryId: number) {
    return Request.instance.request<ResourceLink[]>({
      url: `/resource-link/category/${categoryId}`,
      method: 'get'
    })
  },

  // 搜索链接
  searchLinks(keyword: string) {
    return Request.instance.request<ResourceLink[]>({
      url: '/resource-link/search',
      method: 'get',
      params: { keyword }
    })
  },

  // 提交新链接
  submitLink(data: Partial<ResourceLink>) {
    return Request.instance.request<ResourceLink>({
      url: '/resource-link/submit',
      method: 'post',
      data
    })
  },

  // 获取我的链接
  getMyLinks() {
    return Request.instance.request<ResourceLink[]>({
      url: '/resource-link/my',
      method: 'get'
    })
  },

  // 删除链接
  deleteLink(id: number) {
    return Request.instance.request({
      url: `/resource-link/${id}`,
      method: 'delete'
    })
  },

  // 更新链接
  updateLink(id: number, data: Partial<ResourceLink>) {
    return Request.instance.request({
      url: `/resource-link/${id}`,
      method: 'put',
      data
    })
  },

  // 记录点击
  recordClick(id: number) {
    return Request.instance.request({
      url: `/resource-link/${id}/click`,
      method: 'post'
    })
  },

  // ========== 管理员接口 ==========

  // 获取待审核链接
  getPendingLinks() {
    return Request.instance.request<ResourceLink[]>({
      url: '/resource-link/admin/pending',
      method: 'get'
    })
  },

  // 审核链接
  reviewLink(id: number, status: number) {
    return Request.instance.request({
      url: `/resource-link/admin/review/${id}`,
      method: 'post',
      params: { status }
    })
  }
}
