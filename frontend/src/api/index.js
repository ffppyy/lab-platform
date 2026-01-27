import request from '@/utils/request'

// 认证相关
export const authAPI = {
  login: (data) => request.post('/auth/login', data),
  register: (userData, inviteCode) => {
    // 从userData中提取inviteCode，如果没有单独传的话
    const code = inviteCode || userData.inviteCode
    const { inviteCode: _, ...restUserData } = userData
    return request.post('/auth/register', restUserData, {
      params: { inviteCode: code }
    })
  },
  logout: () => request.post('/auth/logout'),
  getUserInfo: () => request.get('/auth/user-info'),
  updateUserInfo: (data) => request.put('/auth/user-info', data),
  changePassword: (data) => request.post('/auth/change-password', data),
  uploadAvatar: (file) => {
    const formData = new FormData()
    formData.append('file', file)
    return request.post('/auth/avatar', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
  }
}

// 文件上传相关
export const fileAPI = {
  uploadImage: (file) => {
    const formData = new FormData()
    formData.append('file', file)
    return request.post('/file/upload/image', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
  }
}

// 星际空间相关
export const spaceAPI = {
  getGalaxy: () => request.get('/space/galaxy'),
  getPlanet: (id) => request.get(`/space/planet/${id}`),
  getPlanetMembers: (id) => request.get(`/space/planet/${id}/members`),
  getUserProfile: (id) => request.get(`/space/user/${id}`),
  // 用户语录
  getUserQuotes: (userId) =>
    request.get(`/space/user/${userId}/quotes`),
  addUserQuote: (userId, data) =>
    request.post(`/space/user/${userId}/quotes`, data),
  // 语录评论相关
  getQuoteComments: (quoteId) =>
    request.get(`/space/user/-/quotes/${quoteId}/comments`),
  getQuoteCommentCounts: (quoteIds) =>
    request.post('/space/quotes/comments/count', { quoteIds }),
  addQuoteComment: (userId, quoteId, data) =>
    request.post(`/space/user/${userId}/quotes/${quoteId}/comments`, data),
  deleteQuoteComment: (commentId, anonymousToken = null) =>
    request.delete(`/space/quotes/comments/${commentId}`, {
      headers: anonymousToken ? { 'X-Anonymous-Token': anonymousToken } : {}
    }),
  // 用户成长轨迹
  getUserTimeline: (userId) =>
    request.get(`/space/user/${userId}/timeline`),
  addUserTimeline: (userId, data) =>
    request.post(`/space/user/${userId}/timeline`, data),
  updateUserTimeline: (userId, timelineId, data) =>
    request.put(`/space/user/${userId}/timeline/${timelineId}`, data),
  deleteUserTimeline: (userId, timelineId) =>
    request.delete(`/space/user/${userId}/timeline/${timelineId}`)
}

// 文档相关
export const docAPI = {
  getDocuments: (params) => request.get('/doc/documents', { params }),
  getDocument: (id) => request.get(`/doc/documents/${id}`),
  createDocument: (data) => request.post('/doc/documents', data),
  updateDocument: (id, data) => request.put(`/doc/documents/${id}`, data),
  deleteDocument: (id) => request.delete(`/doc/documents/${id}`),
  searchDocuments: (params) => request.get('/doc/search', { params }),
  getUserDocuments: (userId, params) => request.get(`/doc/documents/user/${userId}`, { params }),
  // 文档版本相关
  getDocumentVersions: (id) => request.get(`/doc/documents/${id}/versions`),
  // 文档投票相关
  getUserVote: (documentId) => request.get(`/doc/documents/${documentId}/vote`),
  vote: (documentId, voteType) => request.post(`/doc/documents/${documentId}/vote`, null, { params: { voteType } }),
  cancelVote: (documentId) => request.delete(`/doc/documents/${documentId}/vote`),
  // 文档评论相关
  getDocComments: (documentId) => request.get(`/doc/documents/${documentId}/comments`),
  addDocComment: (documentId, data) => request.post(`/doc/documents/${documentId}/comments`, null, { params: data }),
  deleteDocComment: (documentId, commentId) => request.delete(`/doc/documents/${documentId}/comments/${commentId}`),
  getUserDocComments: (userId, params) => request.get(`/doc/comments/user/${userId}`, { params }),
  // 文档收藏相关
  addDocFavorite: (documentId) => request.post(`/doc/documents/${documentId}/favorite`),
  removeDocFavorite: (documentId) => request.delete(`/doc/documents/${documentId}/favorite`),
  checkDocFavorited: (documentId) => request.get(`/doc/documents/${documentId}/favorite/check`),
  getUserDocFavorites: (userId, params) => request.get(`/doc/favorites/user/${userId}`, { params })
}

// 动态相关
export const momentAPI = {
  getTimeline: (params) => request.get('/moment/timeline', { params }),
  getUserMoments: (userId, params) => request.get(`/moment/user/${userId}`, { params }),
  publishMoment: (data) => request.post('/moment', data),
  deleteMoment: (id, anonymousToken = null) => request.delete(`/moment/${id}`, {
    headers: anonymousToken ? { 'X-Anonymous-Token': anonymousToken } : {}
  }),
  // 评论相关
  getMomentComments: (momentId) => request.get(`/moment/${momentId}/comments`),
  getCommentCounts: (momentIds) => request.post('/moment/comments/count', { momentIds }),
  addComment: (momentId, data) => request.post(`/moment/${momentId}/comments`, data),
  deleteComment: (commentId, anonymousToken = null) => request.delete(`/moment/comments/${commentId}`, {
    headers: anonymousToken ? { 'X-Anonymous-Token': anonymousToken } : {}
  }),
  getUserComments: (userId, params) => request.get(`/moment/comments/user/${userId}`, { params }),
  // 收藏相关
  addFavorite: (momentId) => request.post(`/moment/${momentId}/favorite`),
  removeFavorite: (momentId) => request.delete(`/moment/${momentId}/favorite`),
  checkFavorited: (momentIds) => request.post('/moment/favorites/check', { momentIds }),
  getUserFavorites: (userId, params) => request.get(`/moment/favorites/user/${userId}`, { params }),
  // 表情反应相关
  getReactionStats: (momentId) => request.get(`/moment/${momentId}/reactions/stats`),
  getMyReaction: (momentId) => request.get(`/moment/${momentId}/reactions/my`),
  toggleReaction: (momentId, reactionType) => request.post(`/moment/${momentId}/reactions`, null, { params: { reactionType } })
}

// 匿名树洞相关
export const treeHoleAPI = {
  getPosts: (params) => request.get('/treehole/posts', { params }),
  getPost: (id) => request.get(`/treehole/posts/${id}`),
  publishPost: (data) => request.post('/treehole/posts', data),
  vote: (id, voteType) => request.post(`/treehole/posts/${id}/vote`, null, { params: { voteType } }),
  // 新投票接口（支持更改投票）
  voteWithRecord: (id, voteType, fingerprint) =>
    request.post(`/treehole/posts/${id}/vote2`, null, { params: { voteType, fingerprint } }),
  // 批量获取投票状态
  getVoteStatus: (postIds, fingerprint) =>
    request.post('/treehole/posts/vote-status', { postIds }, { params: { fingerprint } }),
  // 收藏相关
  addFavorite: (id) => request.post(`/treehole/posts/${id}/favorite`),
  removeFavorite: (id) => request.delete(`/treehole/posts/${id}/favorite`),
  checkFavorited: (postIds) => request.post('/treehole/favorites/check', { postIds }),
  getUserFavorites: (params) => request.get('/treehole/favorites/my', { params }),
  // 评论相关
  getComments: (postId) => request.get(`/treehole/posts/${postId}/comments`),
  addComment: (postId, data) => request.post(`/treehole/posts/${postId}/comments`, data),
  deleteComment: (commentId) => request.delete(`/treehole/comments/${commentId}`)
}

// 论文成果相关
export const publicationAPI = {
  getPublications: (params) => request.get('/publication/list', { params }),
  getPublication: (id) => request.get(`/publication/${id}`),
  addPublication: (data) => request.post('/publication', data),
  updatePublication: (id, data) => request.put(`/publication/${id}`, data),
  deletePublication: (id) => request.delete(`/publication/${id}`),
  getUserPublications: (userId, params) => request.get(`/publication/user/${userId}`, { params }),
  fetchByDoi: (data) => request.post('/publication/fetch-doi', data),
  // 认领相关
  claimPublication: (id, data) => request.post(`/publication/${id}/claim`, data),
  cancelClaim: (id, userId) => request.delete(`/publication/${id}/claim`, { params: { userId } }),
  getPublicationClaims: (id) => request.get(`/publication/${id}/claims`),
  checkClaimStatus: (id, userId) => request.get(`/publication/${id}/claim-status`, { params: { userId } }),
  // 团队成果
  getGroupPublications: (groupId) => request.get(`/publication/group/${groupId}`)
}

// 生日祝福相关
export const birthdayAPI = {
  getTodayBirthdays: () => request.get('/birthday/today'),
  getMyBirthday: () => request.get('/birthday/my'),
  updateMyBirthday: (data) => request.put('/birthday/my', data),
  getUserWishes: (userId, year) => request.get(`/birthday/user/${userId}/wishes`, { params: { year } }),
  sendWish: (userId, data) => request.post(`/birthday/user/${userId}/wishes`, data)
}

// 消息通知相关
export const notificationAPI = {
  getNotifications: () => request.get('/notification/list'),
  getUnreadCount: () => request.get('/notification/unread-count'),
  markAsRead: (id) => request.put(`/notification/${id}/read`),
  markAllAsRead: () => request.put('/notification/read-all')
}

// 名人堂相关 (校友去向)
export const alumniAPI = {
  // 校友相关
  getAlumniList: (params) => request.get('/alumni/list', { params }),
  getAlumniDetail: (id) => request.get(`/alumni/${id}`),
  getFeaturedAlumni: (limit = 6) => request.get('/alumni/featured', { params: { limit } }),
  getStatistics: () => request.get('/alumni/statistics'),
  getLocationStatistics: () => request.get('/alumni/location-stats'),
  getGraduationYears: () => request.get('/alumni/graduation-years'),
  getByGroup: (groupId) => request.get(`/alumni/group/${groupId}`),
  getByCompany: (companyId) => request.get(`/alumni/company/${companyId}`),
  createAlumni: (data, userId) => request.post('/alumni', data, { params: { userId } }),
  updateAlumni: (id, data) => request.put(`/alumni/${id}`, data),
  deleteAlumni: (id) => request.delete(`/alumni/${id}`),
  // 认领相关
  claimAlumni: (id, userId) => request.post(`/alumni/${id}/claim`, null, { params: { userId } }),
  cancelClaim: (id, userId) => request.delete(`/alumni/${id}/claim`, { params: { userId } }),
  checkClaimStatus: (id, userId) => request.get(`/alumni/${id}/claim-status`, { params: { userId } }),
  getMyClaim: (userId) => request.get('/alumni/my-claim', { params: { userId } }),
  getUnclaimedAlumni: (params) => request.get('/alumni/unclaimed', { params }),
  // 企业相关
  getCompanyList: () => request.get('/alumni/company/list'),
  getFamousCompanies: () => request.get('/alumni/company/famous'),
  getCompaniesWithAlumni: () => request.get('/alumni/company/with-alumni'),
  searchCompany: (keyword) => request.get('/alumni/company/search', { params: { keyword } }),
  getCompanyDetail: (id) => request.get(`/alumni/company/${id}`),
  createCompany: (data) => request.post('/alumni/company', data),
  updateCompany: (id, data) => request.put(`/alumni/company/${id}`, data)
}

// AI Agent 相关
export const aiAPI = {
  // 论文管理
  uploadPaper: (file) => {
    const formData = new FormData()
    formData.append('file', file)
    return request.post('/ai/papers/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },
  getPapers: (params) => request.get('/ai/papers', { params }),
  getPaper: (id) => request.get(`/ai/papers/${id}`),
  deletePaper: (id) => request.delete(`/ai/papers/${id}`),
  searchByModel: (modelType) => request.get('/ai/papers/search/by-model', { params: { modelType } }),

  // 论文代码管理
  uploadPaperCode: (paperId, file) => {
    const formData = new FormData()
    formData.append('file', file)
    return request.post(`/ai/papers/${paperId}/code/upload`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },
  getPaperCode: (paperId) => request.get(`/ai/papers/${paperId}/code`),
  deletePaperCode: (paperId) => request.delete(`/ai/papers/${paperId}/code`),

  // 代码分析
  analyzeCode: (data) => request.post('/ai/code/analyze', data),

  // 代码生成
  generateCode: (data) => request.post('/ai/code/generate', data),

  // 改进分析
  improveAnalyze: (data) => request.post('/ai/improve/analyze', data),

  // 代码改进（新版：基于论文代码库）
  improveCode: (data) => request.post('/ai/improve/run', data),

  // RAG 问答
  askQuestion: (question) => request.post('/ai/rag/ask', { question }),

  // 健康检查
  health: () => request.get('/ai/health')
}
