import { defineStore } from 'pinia'
import { notificationAPI } from '@/api'

export const useNotificationStore = defineStore('notification', {
  state: () => ({
    unreadCount: 0
  }),

  actions: {
    async fetchUnreadCount() {
      try {
        const res = await notificationAPI.getUnreadCount()
        if (res.code === 200) {
          this.unreadCount = res.data || 0
        }
      } catch (error) {
        console.error('获取未读消息数量失败', error)
      }
    },

    setUnreadCount(count) {
      this.unreadCount = count
    },

    decrementUnreadCount() {
      if (this.unreadCount > 0) {
        this.unreadCount--
      }
    },

    clearUnreadCount() {
      this.unreadCount = 0
    }
  }
})
