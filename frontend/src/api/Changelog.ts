import Request from '@/utils/Request'

export interface Changelog {
  id: number
  version: string
  title: string
  content: string
  type: string
  releaseDate: string
  isMajor: number
  createdBy: number
  createdAt: string
  updatedAt: string
  creatorName?: string
  creatorAvatar?: string
}

export interface ChangelogListResponse {
  page: number
  size: number
  total: number
  records: Changelog[]
}

export interface ChangelogStats {
  total: number
  majorUpdates: number
  typeStats: Array<{ type: string; count: number }>
  years: number[]
  latestVersion: Changelog | null
}

export const changelogAPI = {
  // 获取更新日志列表（分页）
  getChangelogs(params: { type?: string; year?: number; pageNum?: number; pageSize?: number }) {
    return Request.instance.request<ChangelogListResponse>({
      url: '/changelog/list',
      method: 'get',
      params
    })
  },

  // 获取所有更新日志（不分页）
  getAllChangelogs(params: { type?: string; year?: number }) {
    return Request.instance.request<Changelog[]>({
      url: '/changelog/all',
      method: 'get',
      params
    })
  },

  // 获取所有年份
  getAllYears() {
    return Request.instance.request<number[]>({
      url: '/changelog/years',
      method: 'get'
    })
  },

  // 获取更新日志详情
  getChangelog(id: number) {
    return Request.instance.request<Changelog>({
      url: `/changelog/${id}`,
      method: 'get'
    })
  },

  // 获取最新版本
  getLatestVersion() {
    return Request.instance.request<Changelog>({
      url: '/changelog/latest',
      method: 'get'
    })
  },

  // 添加更新日志
  addChangelog(data: Partial<Changelog>) {
    return Request.instance.request<Changelog>({
      url: '/changelog',
      method: 'post',
      data
    })
  },

  // 更新更新日志
  updateChangelog(id: number, data: Partial<Changelog>) {
    return Request.instance.request<Changelog>({
      url: `/changelog/${id}`,
      method: 'put',
      data
    })
  },

  // 删除更新日志
  deleteChangelog(id: number) {
    return Request.instance.request({
      url: `/changelog/${id}`,
      method: 'delete'
    })
  },

  // 获取统计信息
  getStats() {
    return Request.instance.request<ChangelogStats>({
      url: '/changelog/stats',
      method: 'get'
    })
  }
}
