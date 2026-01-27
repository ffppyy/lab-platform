import Request from '@/utils/Request'
import type { http, Paginate } from '@/types/Response'
import type {
  TreeHolePost,
  TreeHoleComment,
  TreeHoleVoteStatus,
  TreeHoleQueryParams,
  PublishTreeHoleData,
  AddTreeHoleCommentData
} from '@/types/TreeHole'

const request = Request.instance.request

// 分类类型
export interface TreeHoleCategory {
  value: string
  label: string
  count: number
}

export const treeHoleAPI = {
  /**
   * 获取分类列表（含数量统计）
   */
  getCategories: (): http<TreeHoleCategory[]> =>
    request.get('/treehole/categories'),

  /**
   * 获取树洞帖子列表
   * 后端参数: keyword, type, sortBy(time/hot), pageNum, pageSize
   */
  getPosts: (params?: TreeHoleQueryParams & { keyword?: string }): http<Paginate<TreeHolePost>> => {
    // 转换参数名和值以匹配后端
    const apiParams: Record<string, unknown> = {}
    if (params?.page) apiParams.pageNum = params.page
    if (params?.size) apiParams.pageSize = params.size
    if (params?.sortBy) {
      // 转换排序值: latest -> time, hot -> hot, controversial -> hot
      apiParams.sortBy = params.sortBy === 'latest' ? 'time' : 'hot'
    }
    if (params?.tag) apiParams.type = params.tag
    if (params?.keyword) apiParams.keyword = params.keyword
    return request.get('/treehole/posts', { params: apiParams })
  },

  /**
   * 获取帖子详情
   */
  getPost: (id: number): http<TreeHolePost> =>
    request.get(`/treehole/posts/${id}`),

  /**
   * 发布帖子
   * 后端期望: { content, tags(JSON字符串) }
   */
  publishPost: (data: PublishTreeHoleData): http<string> => {
    const postData = {
      content: data.content,
      tags: data.tags ? JSON.stringify(data.tags) : null
    }
    return request.post('/treehole/posts', postData)
  },

  // === 投票相关 ===

  /**
   * 投票（旧接口）
   * @param voteType 1=赞同 2=反对
   */
  vote: (id: number, voteType: 'up' | 'down'): http<{ upvotes: number; downvotes: number }> => {
    const voteTypeNum = voteType === 'up' ? 1 : 2
    return request.post(`/treehole/posts/${id}/vote`, null, { params: { voteType: voteTypeNum } })
  },

  /**
   * 投票（新接口，支持更改投票）
   * @param voteType 1=赞同 2=反对
   */
  voteWithRecord: (id: number, voteType: 'up' | 'down', fingerprint: string): http<{ upvotes: number; downvotes: number }> => {
    const voteTypeNum = voteType === 'up' ? 1 : 2
    return request.post(`/treehole/posts/${id}/vote2`, null, { params: { voteType: voteTypeNum, fingerprint } })
  },

  /**
   * 批量获取投票状态
   */
  getVoteStatus: (postIds: number[], fingerprint: string): http<TreeHoleVoteStatus[]> =>
    request.post('/treehole/posts/vote-status', { postIds }, { params: { fingerprint } }),

  // === 收藏相关 ===

  /**
   * 收藏帖子
   */
  addFavorite: (id: number): http<void> =>
    request.post(`/treehole/posts/${id}/favorite`),

  /**
   * 取消收藏
   */
  removeFavorite: (id: number): http<void> =>
    request.delete(`/treehole/posts/${id}/favorite`),

  /**
   * 批量检查收藏状态
   */
  checkFavorited: (postIds: number[]): http<{ [key: number]: boolean }> =>
    request.post('/treehole/favorites/check', { postIds }),

  /**
   * 获取我的收藏列表
   */
  getUserFavorites: (params?: { page?: number; size?: number }): http<Paginate<TreeHolePost>> =>
    request.get('/treehole/favorites/my', { params }),

  // === 评论相关 ===

  /**
   * 获取帖子评论列表
   */
  getComments: (postId: number): http<TreeHoleComment[]> =>
    request.get(`/treehole/posts/${postId}/comments`),

  /**
   * 添加评论
   */
  addComment: (postId: number, data: AddTreeHoleCommentData): http<TreeHoleComment> =>
    request.post(`/treehole/posts/${postId}/comments`, data),

  /**
   * 删除评论
   */
  deleteComment: (commentId: number): http<void> =>
    request.delete(`/treehole/comments/${commentId}`)
}
