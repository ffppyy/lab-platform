import { defineStore } from 'pinia'
import { ref } from 'vue'
import { notificationAPI } from '@/api/Notification'

export const useNotificationStore = defineStore('notification', () => {
  const unreadCount = ref<number>(0)
  const loading = ref<boolean>(false)

  /**
   * 获取未读消息数量
   */
  const fetchUnreadCount = async (): Promise<void> => {
    if (loading.value) return

    loading.value = true
    try {
      const res = await notificationAPI.getUnreadCount()
      if (res.code === 200) {
        unreadCount.value = res.data || 0
      }
    } catch (error) {
      console.error('获取未读消息数量失败', error)
    } finally {
      loading.value = false
    }
  }

  /**
   * 标记消息为已读后减少未读数
   */
  const decrementUnread = (count: number = 1): void => {
    unreadCount.value = Math.max(0, unreadCount.value - count)
  }

  /**
   * 标记所有消息为已读
   */
  const markAllAsRead = async (): Promise<void> => {
    try {
      const res = await notificationAPI.markAllAsRead()
      if (res.code === 200) {
        unreadCount.value = 0
      }
    } catch (error) {
      console.error('标记所有消息为已读失败', error)
    }
  }

  /**
   * 重置未读数
   */
  const resetUnread = (): void => {
    unreadCount.value = 0
  }

  return {
    unreadCount,
    loading,
    fetchUnreadCount,
    decrementUnread,
    markAllAsRead,
    resetUnread
  }
})
