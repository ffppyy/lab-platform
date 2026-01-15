import { defineStore } from 'pinia'
import { ref } from 'vue'
import { authAPI } from '@/api'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const userInfo = ref(JSON.parse(localStorage.getItem('userInfo') || 'null'))

  /**
   * 登录
   */
  const login = async (loginData) => {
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
  const register = async (registerData) => {
    const res = await authAPI.register(registerData)
    if (res.code === 200) {
      return res.data
    }
    throw new Error(res.message)
  }

  /**
   * 登出
   */
  const logout = async () => {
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
  const getUserInfo = async () => {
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
    } catch (error) {
      // token失效，清除登录信息
      await logout()
    }
    return null
  }

  return {
    token,
    userInfo,
    login,
    register,
    logout,
    getUserInfo
  }
})
