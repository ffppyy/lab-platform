import Request from '@/utils/Request'
import type { http, Paginate } from '@/types/Response'
import type {
  Alumni,
  Company,
  AlumniStatistics,
  LocationStatistics,
  AlumniQueryParams,
  CreateAlumniData
} from '@/types/Alumni'

const request = Request.instance.request

export const alumniAPI = {
  // === 校友相关 ===

  /**
   * 获取校友列表
   */
  getAlumniList: (params?: AlumniQueryParams): http<Paginate<Alumni>> =>
    request.get('/alumni/list', { params }),

  /**
   * 获取校友详情
   */
  getAlumniDetail: (id: number): http<Alumni> =>
    request.get(`/alumni/${id}`),

  /**
   * 获取精选校友
   */
  getFeaturedAlumni: (limit: number = 6): http<Alumni[]> =>
    request.get('/alumni/featured', { params: { limit } }),

  /**
   * 获取统计信息
   */
  getStatistics: (): http<AlumniStatistics> =>
    request.get('/alumni/statistics'),

  /**
   * 获取地区统计信息（用于地图展示）
   */
  getLocationStatistics: (): http<LocationStatistics[]> =>
    request.get('/alumni/location-stats'),

  /**
   * 获取毕业年份列表
   */
  getGraduationYears: (): http<number[]> =>
    request.get('/alumni/graduation-years'),

  /**
   * 获取指定团队的校友
   */
  getByGroup: (groupId: number): http<Alumni[]> =>
    request.get(`/alumni/group/${groupId}`),

  /**
   * 获取指定企业的校友
   */
  getByCompany: (companyId: number): http<Alumni[]> =>
    request.get(`/alumni/company/${companyId}`),

  /**
   * 创建校友记录
   */
  createAlumni: (data: CreateAlumniData, userId?: number): http<Alumni> =>
    request.post('/alumni', data, { params: userId ? { userId } : {} }),

  /**
   * 更新校友信息
   */
  updateAlumni: (id: number, data: Partial<CreateAlumniData>): http<Alumni> =>
    request.put(`/alumni/${id}`, data),

  /**
   * 删除校友记录
   */
  deleteAlumni: (id: number): http<void> =>
    request.delete(`/alumni/${id}`),

  // === 认领相关 ===

  /**
   * 认领校友身份
   */
  claimAlumni: (id: number, userId: number): http<Alumni> =>
    request.post(`/alumni/${id}/claim`, null, { params: { userId } }),

  /**
   * 取消认领
   */
  cancelClaim: (id: number, userId: number): http<void> =>
    request.delete(`/alumni/${id}/claim`, { params: { userId } }),

  /**
   * 检查认领状态
   */
  checkClaimStatus: (id: number, userId: number): http<boolean> =>
    request.get(`/alumni/${id}/claim-status`, { params: { userId } }),

  /**
   * 获取我的认领
   */
  getMyClaim: (userId: number): http<Alumni | null> =>
    request.get('/alumni/my-claim', { params: { userId } }),

  /**
   * 获取未认领的校友列表
   */
  getUnclaimedAlumni: (params?: AlumniQueryParams): http<Paginate<Alumni>> =>
    request.get('/alumni/unclaimed', { params }),

  // === 企业相关 ===

  /**
   * 获取企业列表
   */
  getCompanyList: (): http<Company[]> =>
    request.get('/alumni/company/list'),

  /**
   * 获取知名企业
   */
  getFamousCompanies: (): http<Company[]> =>
    request.get('/alumni/company/famous'),

  /**
   * 获取有校友的企业列表
   */
  getCompaniesWithAlumni: (): http<Company[]> =>
    request.get('/alumni/company/with-alumni'),

  /**
   * 搜索企业
   */
  searchCompany: (keyword: string): http<Company[]> =>
    request.get('/alumni/company/search', { params: { keyword } }),

  /**
   * 获取企业详情
   */
  getCompanyDetail: (id: number): http<Company> =>
    request.get(`/alumni/company/${id}`),

  /**
   * 创建企业
   */
  createCompany: (data: Partial<Company>): http<Company> =>
    request.post('/alumni/company', data),

  /**
   * 更新企业信息
   */
  updateCompany: (id: number, data: Partial<Company>): http<Company> =>
    request.put(`/alumni/company/${id}`, data)
}
