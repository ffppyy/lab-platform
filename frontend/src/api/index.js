import request from '@/utils/request'

// 认证相关
export const authAPI = {
  login: (data) => request.post('/auth/login', data),
  register: (data) => request.post('/auth/register', data),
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

// 星际空间相关
export const spaceAPI = {
  getGalaxy: () => request.get('/space/galaxy'),
  getPlanet: (id) => request.get(`/space/planet/${id}`),
  getPlanetMembers: (id) => request.get(`/space/planet/${id}/members`),
  getUserProfile: (id) => request.get(`/space/user/${id}`),
  // 用户语录
  getUserQuotes: (userId, includeHidden = false) =>
    request.get(`/space/user/${userId}/quotes`, { params: { includeHidden } }),
  addUserQuote: (userId, data) =>
    request.post(`/space/user/${userId}/quotes`, data),
  hideUserQuote: (userId, quoteId) =>
    request.put(`/space/user/${userId}/quotes/${quoteId}/hide`),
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
  searchDocuments: (params) => request.get('/doc/search', { params })
}

// 动态相关
export const momentAPI = {
  getTimeline: (params) => request.get('/moment/timeline', { params }),
  getUserMoments: (userId, params) => request.get(`/moment/user/${userId}`, { params }),
  getTopicMoments: (topic, params) => request.get(`/moment/topic/${topic}`, { params }),
  getMoment: (id) => request.get(`/moment/${id}`),
  publishMoment: (data) => request.post('/moment', data),
  deleteMoment: (id) => request.delete(`/moment/${id}`),
  // 评论相关
  getMomentComments: (momentId) => request.get(`/moment/${momentId}/comments`),
  addComment: (momentId, data) => request.post(`/moment/${momentId}/comments`, data),
  deleteComment: (commentId) => request.delete(`/moment/comments/${commentId}`),
  // 收藏相关
  addFavorite: (momentId) => request.post(`/moment/${momentId}/favorite`),
  removeFavorite: (momentId) => request.delete(`/moment/${momentId}/favorite`),
  checkFavorited: (momentIds) => request.post('/moment/favorites/check', { momentIds })
}

// 匿名树洞相关
export const treeHoleAPI = {
  getPosts: (params) => request.get('/treehole/posts', { params }),
  getPost: (id) => request.get(`/treehole/posts/${id}`),
  publishPost: (data) => request.post('/treehole/posts', data),
  vote: (id, voteType) => request.post(`/treehole/posts/${id}/vote`, null, { params: { voteType } }),
  report: (id) => request.post(`/treehole/posts/${id}/report`)
}

// 论文成果相关
export const publicationAPI = {
  getPublications: (params) => request.get('/publication/list', { params }),
  getPublication: (id) => request.get(`/publication/${id}`),
  addPublication: (data) => request.post('/publication', data),
  updatePublication: (id, data) => request.put(`/publication/${id}`, data),
  deletePublication: (id) => request.delete(`/publication/${id}`),
  getUserPublications: (userId, params) => request.get(`/publication/user/${userId}`, { params })
}

// 生日祝福相关
export const birthdayAPI = {
  getTodayBirthdays: () => request.get('/birthday/today'),
  getMyBirthday: () => request.get('/birthday/my'),
  updateMyBirthday: (data) => request.put('/birthday/my', data),
  getUserWishes: (userId, year) => request.get(`/birthday/user/${userId}/wishes`, { params: { year } }),
  sendWish: (userId, data) => request.post(`/birthday/user/${userId}/wishes`, data)
}
