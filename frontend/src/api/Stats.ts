import Request from '@/utils/Request'

export interface OverviewStats {
  publicationCount: number
  userCount: number
  awardCount: number
  projectCount: number
  documentCount: number
  momentCount: number
  photoCount: number
  milestoneCount: number
  siteStartDate: string  // 建站日期
}

export interface YearlyPublicationStats {
  year: number
  journal: number
  conference: number
  total: number
}

export interface MemberComposition {
  name: string
  value: number
}

export interface ResearchDirections {
  indicators: string[]
  values: number[]
}

export interface ActivityTrend {
  months: string[]
  documentReads: number[]
  momentPosts: number[]
  docContributions: number[]
}

export interface RecentActivity {
  type: string
  title: string
  time: string
  icon: string
}

export const statsAPI = {
  // 获取平台总览统计
  getOverview() {
    return Request.instance.request<OverviewStats>({
      url: '/stats/overview',
      method: 'get'
    })
  },

  // 获取论文年度统计
  getPublicationYearlyStats() {
    return Request.instance.request<YearlyPublicationStats[]>({
      url: '/stats/publications/yearly',
      method: 'get'
    })
  },

  // 获取成员构成统计
  getMemberComposition() {
    return Request.instance.request<MemberComposition[]>({
      url: '/stats/members/composition',
      method: 'get'
    })
  },

  // 获取研究方向分布
  getResearchDirections() {
    return Request.instance.request<ResearchDirections>({
      url: '/stats/research/directions',
      method: 'get'
    })
  },

  // 获取平台活跃度趋势
  getActivityTrend() {
    return Request.instance.request<ActivityTrend>({
      url: '/stats/activity/trend',
      method: 'get'
    })
  },

  // 获取最近活动
  getRecentActivities() {
    return Request.instance.request<RecentActivity[]>({
      url: '/stats/recent-activities',
      method: 'get'
    })
  }
}
