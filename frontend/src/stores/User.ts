import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { UserInfo, LoginData, RegisterData, LoginResponse } from '@/types/Auth'
import { authAPI } from '@/api/Auth'

export const useUserStore = defineStore('user', () => {
  const token = ref<string>(localStorage.getItem('token') || '')
  const userInfo = ref<UserInfo | null>(JSON.parse(localStorage.getItem('userInfo') || 'null'))

  /**
   * 登录
   */
  const login = async (loginData: LoginData): Promise<LoginResponse> => {
    const res = await authAPI.login(loginData)
    if (res.code === 200) {
      token.value = res.data.token
      userInfo.value = res.data.user

      localStorage.setItem('token', res.data.token)
      localStorage.setItem('userInfo', JSON.stringify(res.data.user))

      return res.data
    }
    throw new Error(res.message)
  }

  /**
   * 注册
   */
  const register = async (registerData: RegisterData, inviteCode?: string): Promise<UserInfo> => {
    const res = await authAPI.register(registerData, inviteCode)
    if (res.code === 200) {
      return res.data
    }
    throw new Error(res.message)
  }

  /**
   * 登出
   */
  const logout = async (): Promise<void> => {
    try {
      await authAPI.logout()
    } finally {
      token.value = ''
      userInfo.value = null
      localStorage.removeItem('token')
      localStorage.removeItem('userInfo')
    }
  }

  /**
   * 获取用户信息
   */
  const getUserInfo = async (): Promise<UserInfo | null> => {
    if (!token.value) {
      return null
    }

    try {
      const res = await authAPI.getUserInfo()
      if (res.code === 200) {
        userInfo.value = res.data
        localStorage.setItem('userInfo', JSON.stringify(res.data))
        return res.data
      }
    } catch {
      // token失效，清除登录信息
      await logout()
    }
    return null
  }

  /**
   * 更新用户信息
   */
  const updateUserInfo = async (data: Partial<UserInfo>): Promise<UserInfo> => {
    const res = await authAPI.updateUserInfo(data)
    if (res.code === 200) {
      userInfo.value = res.data
      localStorage.setItem('userInfo', JSON.stringify(res.data))
      return res.data
    }
    throw new Error(res.message)
  }

  /**
   * 判断是否已登录
   */
  const isLoggedIn = (): boolean => {
    return !!token.value && !!userInfo.value
  }

  return {
    token,
    userInfo,
    login,
    register,
    logout,
    getUserInfo,
    updateUserInfo,
    isLoggedIn
  }
})
