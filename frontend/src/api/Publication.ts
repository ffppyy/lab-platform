import Request from '@/utils/Request'
import type { http, Paginate } from '@/types/Response'
import type {
  Publication,
  PublicationClaim,
  DoiFetchResult,
  PublicationQueryParams,
  ClaimPublicationData
} from '@/types/Publication'

const request = Request.instance.request

export const publicationAPI = {
  /**
   * 获取论文列表
   */
  getPublications: (params?: PublicationQueryParams): http<Paginate<Publication>> =>
    request.get('/publication/list', { params }),

  /**
   * 获取论文详情
   */
  getPublication: (id: number): http<Publication> =>
    request.get(`/publication/${id}`),

  /**
   * 添加论文
   */
  addPublication: (data: Partial<Publication>): http<Publication> =>
    request.post('/publication', data),

  /**
   * 更新论文
   */
  updatePublication: (id: number, data: Partial<Publication>): http<Publication> =>
    request.put(`/publication/${id}`, data),

  /**
   * 删除论文
   */
  deletePublication: (id: number): http<void> =>
    request.delete(`/publication/${id}`),

  /**
   * 获取用户的论文列表
   */
  getUserPublications: (userId: number, params?: PublicationQueryParams): http<Paginate<Publication>> =>
    request.get(`/publication/user/${userId}`, { params }),

  /**
   * 通过 DOI 获取论文信息
   */
  fetchByDoi: (doi: string): http<DoiFetchResult> =>
    request.post('/publication/fetch-doi', { doi }),

  // === 认领相关 ===

  /**
   * 认领论文
   */
  claimPublication: (id: number, data: ClaimPublicationData): http<PublicationClaim> =>
    request.post(`/publication/${id}/claim`, data),

  /**
   * 取消认领
   */
  cancelClaim: (id: number, userId: number): http<void> =>
    request.delete(`/publication/${id}/claim`, { params: { userId } }),

  /**
   * 获取论文的认领列表
   */
  getPublicationClaims: (id: number): http<PublicationClaim[]> =>
    request.get(`/publication/${id}/claims`),

  /**
   * 检查认领状态
   */
  checkClaimStatus: (id: number, userId: number): http<boolean> =>
    request.get(`/publication/${id}/claim-status`, { params: { userId } }),

  // === 团队相关 ===

  /**
   * 获取团队的论文列表
   */
  getGroupPublications: (groupId: number): http<Publication[]> =>
    request.get(`/publication/group/${groupId}`)
}
