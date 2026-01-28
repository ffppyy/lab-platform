import Request from '@/utils/Request'
import type { http } from '@/types/Response'
import type { LoginData, RegisterData, LoginResponse, UserInfo, ChangePasswordData } from '@/types/Auth'

const request = Request.instance.request

export const authAPI = {
  /**
   * 用户登录
   */
  login: (data: LoginData): http<LoginResponse> =>
    request.post('/auth/login', data),

  /**
   * 用户注册
   */
  register: (userData: RegisterData, inviteCode?: string): http<UserInfo> => {
    const code = inviteCode || userData.inviteCode
    const { inviteCode: _, ...restUserData } = userData
    return request.post('/auth/register', restUserData, {
      params: code ? { inviteCode: code } : {}
    })
  },

  /**
   * 退出登录
   */
  logout: (): http<void> =>
    request.post('/auth/logout'),

  /**
   * 获取当前用户信息
   */
  getUserInfo: (): http<UserInfo> =>
    request.get('/auth/user-info'),

  /**
   * 更新用户信息
   */
  updateUserInfo: (data: Partial<UserInfo>): http<UserInfo> =>
    request.put('/auth/user-info', data),

  /**
   * 修改密码
   */
  changePassword: (data: ChangePasswordData): http<void> =>
    request.post('/auth/change-password', data),

  /**
   * 上传头像
   */
  uploadAvatar: (file: File): http<{ url: string }> => {
    const formData = new FormData()
    formData.append('file', file)
    return request.post('/auth/avatar', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
  }
}
